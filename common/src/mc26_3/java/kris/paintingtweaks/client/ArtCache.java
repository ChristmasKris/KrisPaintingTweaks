package kris.paintingtweaks.client;

import java.io.IOException;
import java.lang.ref.WeakReference;
import java.util.LinkedHashMap;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

/** GUI thumbnails only. World rendering and the Painting Manager cache remain untouched. */
public final class ArtCache {
    private static final int MAX_ENTRIES = 384;
    private static final int MAX_PIXELS = 4096 * 1024;
    private static final LinkedHashMap<Key, Entry> CACHE = new LinkedHashMap<>(128, .75F, true);
    private static final ThreadPoolExecutor WORKER = new ThreadPoolExecutor(
            0, 1, 10, TimeUnit.SECONDS, new ArrayBlockingQueue<>(128), task -> {
                Thread thread = new Thread(task, "Painting preview decoder");
                thread.setDaemon(true);
                return thread;
            });
    private static WeakReference<Object> world = new WeakReference<>(null);
    private static int pixels;
    private static long sequence;

    private ArtCache() {}

    private record Key(Identifier asset, int cap) {}

    private static final class Entry {
        Identifier texture;
        int pixels;
        long lastDrawn;
    }

    /** Called by the client only. A miss keeps the vanilla item visible while decoding. */
    public static Identifier get(Identifier asset, int resolution) {
        var client = Minecraft.getInstance();
        if (client.level != world.get()) {
            clear();
            world = new WeakReference<>(client.level);
        }
        var key = new Key(asset, Math.max(1, Math.min(256, resolution)));
        Entry entry = CACHE.get(key);
        if (entry != null) {
            if (entry.texture != null) entry.lastDrawn = System.nanoTime();
            return entry.texture;
        }
        if (!reserve(1, 0)) return null;
        var pending = new Entry();
        CACHE.put(key, pending);
        try {
            Resource resource = locate(client.getResourceManager(), asset);
            if (resource != null) WORKER.execute(() -> {
                ArtPng result;
                try (var stream = resource.open()) {
                    result = ArtPng.read(stream, key.cap());
                } catch (IOException | RuntimeException failure) {
                    return; // Negative cache for corrupt resources until reload or eviction.
                }
                client.execute(() -> complete(key, pending, result));
            });
        } catch (RejectedExecutionException busy) {
            CACHE.remove(key);
        } catch (RuntimeException invalid) {
            // Ignore invalid resource paths supplied by third-party painting packs.
        }
        return null;
    }

    private static Resource locate(ResourceManager manager, Identifier asset) {
        if ("minecraftpaintingmanager".equals(asset.getNamespace())) {
            var streamed = manager.getResource(asset.withPath("textures/painting_streamed/" + asset.getPath() + ".png"));
            if (streamed.isPresent()) return streamed.get();
        }
        return manager.getResource(asset.withPath("textures/painting/" + asset.getPath() + ".png")).orElse(null);
    }

    private static void complete(Key key, Entry pending, ArtPng image) {
        if (CACHE.get(key) != pending) return; // Eviction or resource reload during decoding.
        int count = image.width() * image.height();
        if (!reserve(0, count)) {
            CACHE.remove(key);
            return;
        }
        var id = Identifier.fromNamespaceAndPath("krispaintingtweaks", "thumbnail/" + sequence++);
        try {
            ArtTextures.upload(id, image.width(), image.height(), image.argb());
            pending.texture = id;
            pending.pixels = count;
            pixels += count;
        } catch (RuntimeException failure) {
            // If a texture cannot be uploaded the original item remains available.
        }
    }

    // Recently queued GUI draws can still reference a texture after item submission.
    private static boolean reserve(int entries, int additionalPixels) {
        if (CACHE.size() + entries <= MAX_ENTRIES && pixels + additionalPixels <= MAX_PIXELS) return true;
        long before = System.nanoTime() - TimeUnit.MILLISECONDS.toNanos(250);
        var iter = CACHE.values().iterator();
        while (iter.hasNext()) {
            Entry victim = iter.next();
            if (victim.texture != null) {
                if (victim.lastDrawn >= before) continue;
                Minecraft.getInstance().getTextureManager().release(victim.texture);
                pixels -= victim.pixels;
            } else if (entries == 0) continue;
            iter.remove();
            if (CACHE.size() + entries <= MAX_ENTRIES && pixels + additionalPixels <= MAX_PIXELS) return true;
        }
        return false;
    }

    /** Invalidate pending uploads and release all registered textures on resource reload. */
    public static void clear() {
        WORKER.getQueue().clear();
        var textures = Minecraft.getInstance().getTextureManager();
        for (Entry entry : CACHE.values()) if (entry.texture != null) textures.release(entry.texture);
        CACHE.clear();
        pixels = 0;
    }
}
