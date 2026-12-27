package kris.paintingtweaks;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import kris.paintingtweaks.client.PaintingLighting;
import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.PaintingRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.util.LightCoordsUtil;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class PaintingLightingTest {
    private static final int LEFT = LightCoordsUtil.pack(2, 12);
    private static final int RIGHT = LightCoordsUtil.pack(14, 4);
    private static final int MIDDLE = LightCoordsUtil.pack(8, 8);

    static void verify(Minecraft client) {
        kris.paintingtweaks.client.MapLightingTest.verify();
        PaintingTweaksConfig config = PaintingTweaksConfig.get();
        var smoothLighting = client.options.ambientOcclusion();
        boolean previousLighting = smoothLighting.get();
        boolean previousMod = config.smoothLighting;
        try {
            config.smoothLighting = true;
            smoothLighting.set(true);
            verifyRenderers(client, true);
            verifyLightAverages();
            verifyStrips();
            int[] square = {0, 0, 0, LightCoordsUtil.pack(12, 4)};
            if (PaintingLighting.frontLight(0, 0, 2, 2, square, 0) != LightCoordsUtil.pack(3, 1)) {
                throw new AssertionError("The center should blend all four tiles");
            }
            if (PaintingLighting.frontLight(0.5f, 0.5f, 1, 1, new int[]{LEFT}, LEFT) != LEFT) {
                throw new AssertionError("Single-tile painting light changed");
            }

            config.smoothLighting = false;
            verifyRenderers(client, false);
            config.smoothLighting = true;
            smoothLighting.set(false);
            verifyRenderers(client, false);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Could not exercise the painting renderer", e);
        } finally {
            config.smoothLighting = previousMod;
            smoothLighting.set(previousLighting);
        }
    }

    private static void verifyStrips() {
        // Odd channel values and a spare array entry catch rounding and edge errors.
        int[] lights = {0x00EF0001, 0, 0x000300F0, 0x00FF00FF};
        for (int i = 0; i <= 3; i++) {
            int a = lights[Math.max(i - 1, 0)];
            int b = lights[Math.min(i, 2)];
            int expected = LightCoordsUtil.smoothWeightedBlend(a, a, b, b, 0.25f, 0.25f, 0.25f, 0.25f);
            for (float edge : new float[] {-0.5f, 0.5f}) {
                if (PaintingLighting.frontLight(i - 1.5f, edge, 3, 1, lights, 0) != expected
                        || PaintingLighting.frontLight(edge, i - 1.5f, 1, 3, lights, 0) != expected) {
                    throw new AssertionError("Incorrect lighting at strip corner " + i);
                }
            }
        }
    }

    private static void verifyLightAverages() {
        // All 16^4 combinations of vanilla light levels, with opposite block/sky values.
        int[] lights = new int[4];
        for (int code = 0; code < 65536; code++) {
            for (int i = 0; i < lights.length; i++) {
                int value = (code >>> (i * 4)) & 15;
                lights[i] = LightCoordsUtil.pack(value, 15 - value);
            }
            int expected = LightCoordsUtil.smoothWeightedBlend(lights[0], lights[1], lights[2], lights[3],
                    0.25f, 0.25f, 0.25f, 0.25f);
            if (PaintingLighting.frontLight(0, 0, 2, 2, lights, 0) != expected) {
                throw new AssertionError("Corner lighting changed for " + code);
            }
        }
    }

    private static void verifyRenderers(Minecraft client, boolean smooth) throws ReflectiveOperationException {
        // Record the light sent to each vertex by the actual, mixin-transformed renderers.
        List<Integer> lights = new ArrayList<>();
        VertexConsumer buffer = (VertexConsumer) Proxy.newProxyInstance(VertexConsumer.class.getClassLoader(),
                new Class<?>[]{VertexConsumer.class}, (proxy, method, args) -> {
                    if (method.getName().equals("setLight")) lights.add((int) args[0]);
                    return proxy;
                });
        PoseStack.Pose pose = new PoseStack().last();
        int[] tiles = {LEFT, RIGHT};
        TextureAtlasSprite sprite = client.getAtlasManager().getAtlasOrThrow(AtlasIds.PAINTINGS).missingSprite();
        Method render = PaintingRenderer.class.getDeclaredMethod("lambda$renderPainting$0",
                int.class, int.class, TextureAtlasSprite.class, int[].class, TextureAtlasSprite.class,
                PoseStack.Pose.class, VertexConsumer.class);
        render.setAccessible(true);
        render.invoke(null, 2, 1, sprite, tiles, sprite, pose, buffer);

        // Each tile has a front, a back and three exposed edges. Only the front seam changes.
        int leftSeam = smooth ? MIDDLE : LEFT;
        int rightSeam = smooth ? MIDDLE : RIGHT;
        List<Integer> leftFront = List.of(leftSeam, LEFT, LEFT, leftSeam);
        List<Integer> rightFront = List.of(RIGHT, rightSeam, rightSeam, RIGHT);
        List<Integer> expected = new ArrayList<>(leftFront);
        expected.addAll(Collections.nCopies(16, LEFT));
        expected.addAll(rightFront);
        expected.addAll(Collections.nCopies(16, RIGHT));
        if (!lights.equals(expected)) {
            throw new AssertionError("Unexpected vanilla painting lights: " + lights);
        }

        if (PaintingLightingTest.class.getClassLoader()
                .getResource("com/minecraftpaintingmanager/streaming/PaintingGeometry.class") != null) {
            lights.clear();
            Class<?> geometry = Class.forName("com.minecraftpaintingmanager.streaming.PaintingGeometry");
            geometry.getMethod("front", PoseStack.Pose.class, VertexConsumer.class, int.class, int.class, int[].class)
                    .invoke(null, pose, buffer, 2, 1, tiles);
            if (lights.size() != 8 || !lights.subList(0, 4).equals(leftFront)
                    || !lights.subList(4, 8).equals(rightFront)) {
                throw new AssertionError("Unexpected streamed painting lights: " + lights);
            }
        }
    }
}
