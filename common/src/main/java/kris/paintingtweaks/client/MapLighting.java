package kris.paintingtweaks.client;

import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.decoration.GlowItemFrame;
import net.minecraft.world.entity.decoration.ItemFrame;

// Deferred drawing must not read the level or a reused render state.
public record MapLighting(int bottomLeft, int bottomRight, int topRight, int topLeft) {
    public interface Access {
        MapLighting krispaintingtweaks$getLighting();
        void krispaintingtweaks$setLighting(MapLighting lighting);
    }

    private static final ThreadLocal<MapLightCache> VIEW = new ThreadLocal<>();

    // The dispatcher prepares once per camera view, including paused frames.
    // The cache holds only coordinates and packed lights, never levels or entities.
    public static void beginFrame() {
        var cache = VIEW.get();
        if (cache == null) VIEW.set(new MapLightCache());
        else cache.clear();
    }

    public static MapLighting extract(ItemFrame frame, int packedLight, float partialTick) {
        if (!PaintingTweaksConfig.get().smoothMapLighting || frame instanceof GlowItemFrame) return null;
        var client = Minecraft.getInstance();
        if (!client.options.ambientOcclusion().get()) return null;

        var cache = VIEW.get();
        // Non-world renders and workers outside dispatcher preparation must not
        // share a view with the main world or retain stale samples.
        if (cache == null || frame.level() != client.level) cache = new MapLightCache();
        return cache.extract(frame, packedLight, partialTick);
    }

    static MapLighting fromGrid(int[] lights, int rotation) {
        int center = lights[4];
        int bl = corner(center, lights[3], lights[7], lights[6]);
        int br = corner(center, lights[5], lights[7], lights[8]);
        int tr = corner(center, lights[5], lights[1], lights[2]);
        int tl = corner(center, lights[3], lights[1], lights[0]);
        if (bl == center && br == center && tr == center && tl == center) return null;
        // The texture turns clockwise in 90 degree steps. Keep light anchored to the wall.
        return switch (rotation & 3) {
            case 1 -> new MapLighting(tl, bl, br, tr);
            case 2 -> new MapLighting(tr, tl, bl, br);
            case 3 -> new MapLighting(br, tr, tl, bl);
            default -> new MapLighting(bl, br, tr, tl);
        };
    }

    private static int corner(int center, int horizontal, int vertical, int diagonal) {
        if (horizontal < 0 && vertical < 0) return center;
        int sum = center & 0x00ff00ff;
        int count = 1;
        if (horizontal >= 0) { sum += horizontal & 0x00ff00ff; count++; }
        if (vertical >= 0) { sum += vertical & 0x00ff00ff; count++; }
        if (diagonal >= 0) { sum += diagonal & 0x00ff00ff; count++; }
        // Divide sky and block light separately, especially when only three maps touch.
        return ((sum >>> 16) / count << 16) | ((sum & 0xffff) / count);
    }

    public int light(int vertex) {
        return switch (vertex) {
            case 0 -> bottomLeft;
            case 1 -> bottomRight;
            case 2 -> topRight;
            case 3 -> topLeft;
            default -> throw new IndexOutOfBoundsException(vertex);
        };
    }
}
