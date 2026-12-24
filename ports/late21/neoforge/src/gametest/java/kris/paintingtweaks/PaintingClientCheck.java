package kris.paintingtweaks;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import kris.paintingtweaks.client.MapLighting;
import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.PaintingRenderer;
import net.minecraft.client.renderer.entity.state.PaintingRenderState;
import net.minecraft.client.renderer.state.MapRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.world.entity.EntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import org.slf4j.LoggerFactory;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@EventBusSubscriber(modid = PaintingTweaks.MOD_ID, value = Dist.CLIENT)
public final class PaintingClientCheck {
    private static boolean pending = true;

    @SubscribeEvent
    public static void verify(ClientTickEvent.Post event) {
        var client = Minecraft.getInstance();
        if (!pending || client.getOverlay() != null || client.screen == null) return;
        pending = false;
        try {
            long mappings = Arrays.stream(client.options.keyMappings)
                    .filter(key -> key.getName().startsWith("key.krispaintingtweaks.")).count();
            if (mappings != 6) throw new AssertionError("Expected 6 decoration bindings, got " + mappings);
            LoggerFactory.getLogger("krispaintingtweaks-tests").info("Verified all 6 decoration bindings");
            for (var flow : PacketFlow.values()) {
                if (NetworkRegistry.getCodec(ActionPacket.TYPE.id(), ConnectionProtocol.PLAY, flow) == null) {
                    throw new AssertionError("Missing decoration protocol for " + flow);
                }
            }
            LoggerFactory.getLogger("krispaintingtweaks-tests").info("Verified bidirectional action codec");
            var renderers = EntityRenderDispatcher.class.getDeclaredField("renderers");
            renderers.setAccessible(true);
            var renderer = (PaintingRenderer) ((Map<?, ?>) renderers.get(client.getEntityRenderDispatcher()))
                    .get(EntityType.PAINTING);
            client.options.ambientOcclusion().set(true);
            PaintingTweaksConfig.get().smoothLighting = true;
            check(renderer, client, true);
            PaintingTweaksConfig.get().smoothLighting = false;
            check(renderer, client, false);
            LoggerFactory.getLogger("krispaintingtweaks-tests").info("Verified all 48 painting vertex lights");
            checkMaps(client);
            LoggerFactory.getLogger("krispaintingtweaks-tests").info("Verified framed and held map lighting");
            if (Boolean.getBoolean("krispaintingtweaks.compat")) {
                for (String mod : List.of("sodium", "iris", "moreculling", "cloth_config")) {
                    if (!ModList.get().isLoaded(mod)) throw new AssertionError("Missing test mod " + mod);
                }
                LoggerFactory.getLogger("krispaintingtweaks-tests").info("Verified More Culling with Iris, Sodium and Cloth Config");
            }
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Cannot access the Minecraft painting renderer", e);
        } finally {
            client.stop();
        }
    }

    private static void checkMaps(Minecraft client) throws ReflectiveOperationException {
        var renderer = client.getMapRenderer();
        var state = new MapRenderState();
        state.texture = TextureAtlas.LOCATION_BLOCKS;
        var access = (MapLighting.Access) state;
        var pose = new PoseStack();
        var lights = new ArrayList<Integer>();
        var buffer = (VertexConsumer) Proxy.newProxyInstance(VertexConsumer.class.getClassLoader(),
                new Class<?>[]{VertexConsumer.class}, (proxy, method, args) -> {
                    if (method.getName().equals("setLight")) lights.add((Integer) args[0]);
                    return proxy;
                });

        // The third argument changed from a buffer source to a geometry collector in 1.21.9.
        var render = Arrays.stream(renderer.getClass().getMethods())
                .filter(m -> m.getName().equals("render") && m.getParameterCount() == 5
                        && m.getParameterTypes()[0] == MapRenderState.class).findFirst().orElseThrow();
        var type = render.getParameterTypes()[2];
        var target = Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> {
            if (method.getName().equals("getBuffer")) return buffer;
            if (method.getName().equals("submitCustomGeometry")) {
                method.getParameterTypes()[2].getMethod("render", PoseStack.Pose.class, VertexConsumer.class)
                        .invoke(args[2], pose.last(), buffer);
            }
            return null;
        });

        access.krispaintingtweaks$setLighting(new MapLighting(16, 32, 48, 64));
        render.invoke(renderer, state, pose, target, true, 80);
        render.invoke(renderer, state, pose, target, false, 80);
        access.krispaintingtweaks$setLighting(null);
        render.invoke(renderer, state, pose, target, true, 96);
        if (!lights.equals(List.of(16, 32, 48, 64, 80, 80, 80, 80, 96, 96, 96, 96))) {
            throw new AssertionError("Unexpected map lights " + lights);
        }
    }

    private static void check(PaintingRenderer renderer, Minecraft client, boolean smooth)
            throws ReflectiveOperationException {
        int left = 0x00C00020, right = 0x004000E0, middle = 0x00800080;
        int[] tiles = {left, right};
        var lights = new ArrayList<Integer>();
        var buffer = (VertexConsumer) Proxy.newProxyInstance(VertexConsumer.class.getClassLoader(),
                new Class<?>[]{VertexConsumer.class}, (proxy, method, args) -> {
                    if (method.getName().equals("setLight")) lights.add((Integer) args[0]);
                    return proxy;
                });
        var pose = new PoseStack();
        var spriteType = TextureAtlasSprite.class;
        try {
            // 1.21.9 moves the vertex loop into a deferred render submission.
            var method = PaintingRenderer.class.getDeclaredMethod("lambda$renderPainting$0",
                    int.class, int.class, spriteType, int[].class, spriteType, PoseStack.Pose.class, VertexConsumer.class);
            var atlasField = PaintingRenderer.class.getDeclaredField("paintingsAtlas");
            atlasField.setAccessible(true);
            var atlas = atlasField.get(renderer);
            var sprite = atlas.getClass().getMethod("missingSprite").invoke(atlas);
            method.setAccessible(true);
            method.invoke(renderer, 2, 1, sprite, tiles, sprite, pose.last(), buffer);
            if (Boolean.getBoolean("krispaintingtweaks.compat")) {
                checkCulledMesh(renderer, sprite, tiles, smooth ? middle : left);
            }
        } catch (NoSuchMethodException before9) {
            var method = PaintingRenderer.class.getDeclaredMethod("renderPainting", PoseStack.class,
                    VertexConsumer.class, int[].class, int.class, int.class, spriteType, spriteType);
            var textures = Minecraft.class.getMethod("getPaintingTextures").invoke(client);
            var sprite = textures.getClass().getMethod("getBackSprite").invoke(textures);
            method.setAccessible(true);
            method.invoke(renderer, pose, buffer, tiles, 2, 1, sprite, sprite);
        }
        // Both front faces blend their shared seam. All back and edge vertices keep their tile's light.
        int a = smooth ? middle : left, b = smooth ? middle : right;
        var expected = new ArrayList<>(List.of(a, left, left, a));
        for (int i = 0; i < 20; i++) expected.add(left);
        expected.addAll(List.of(right, b, b, right));
        for (int i = 0; i < 20; i++) expected.add(right);
        if (!lights.equals(expected)) throw new AssertionError("Unexpected painting lights " + lights);
    }

    private static void checkCulledMesh(PaintingRenderer renderer, Object sprite, int[] tiles, int seam)
            throws ReflectiveOperationException {
        // More Culling queries a loaded world to decide which back faces to skip.
        // At the title screen, stop after recording all four front vertices.
        var front = new ArrayList<Integer>();
        var done = new RuntimeException("Front face recorded");
        var buffer = Proxy.newProxyInstance(VertexConsumer.class.getClassLoader(),
                new Class<?>[]{VertexConsumer.class}, (proxy, method, args) -> {
                    if (method.getName().equals("setLight")) {
                        front.add((Integer) args[0]);
                        if (front.size() == 4) throw done;
                    }
                    return proxy;
                });
        var signature = new Class<?>[]{int.class, int.class, TextureAtlasSprite.class, PaintingRenderState.class,
                int[].class, TextureAtlasSprite.class, PoseStack.Pose.class, VertexConsumer.class};
        var mesh = Arrays.stream(PaintingRenderer.class.getDeclaredMethods())
                .filter(m -> Arrays.equals(m.getParameterTypes(), signature)).findFirst().orElseThrow();
        mesh.setAccessible(true);
        try {
            mesh.invoke(renderer, 2, 1, sprite, new PaintingRenderState(), tiles, sprite, new PoseStack().last(), buffer);
        } catch (InvocationTargetException e) {
            if (e.getCause() != done) throw e;
        }
        if (!front.equals(List.of(seam, tiles[0], tiles[0], seam))) throw new AssertionError("Culled mesh " + front);
    }
}
