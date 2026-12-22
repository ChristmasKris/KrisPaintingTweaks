package kris.paintingtweaks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.MapRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Objects;

public final class MapLightingTest {
    public static void verify() {
        if (!new PaintingTweaksConfig().smoothMapLighting) {
            throw new AssertionError("Smooth map lighting should be available and on by default");
        }
        verifyRenderer();
        verifyPlane(Direction.NORTH, Direction.WEST, Direction.UP);
        verifyPlane(Direction.SOUTH, Direction.EAST, Direction.UP);
        verifyPlane(Direction.WEST, Direction.SOUTH, Direction.UP);
        verifyPlane(Direction.EAST, Direction.NORTH, Direction.UP);
        verifyPlane(Direction.UP, Direction.EAST, Direction.NORTH);
        verifyPlane(Direction.DOWN, Direction.EAST, Direction.SOUTH);

        int above = LightCoordsUtil.pack(6, 12);
        int right = LightCoordsUtil.pack(12, 6);
        int diagonal = LightCoordsUtil.pack(14, 2);
        int[] grid = {-1, above, diagonal, -1, 0, right, -1, -1, -1};
        // Vanilla emits bottom left, bottom right, top right, top left in map space.
        int[] corners = {0, LightCoordsUtil.pack(6, 3), LightCoordsUtil.pack(8, 5), LightCoordsUtil.pack(3, 6)};
        for (int rotation = 0; rotation < 8; rotation++) {
            int i = -rotation & 3;
            expect(grid, rotation, new MapLighting(corners[i], corners[(i + 1) & 3],
                    corners[(i + 2) & 3], corners[(i + 3) & 3]));
        }

        // All three maps of an L must agree at their shared corner, even across a missing tile.
        grid[2] = -1;
        int shared = LightCoordsUtil.pack(6, 6);
        expect(grid, 0, new MapLighting(0, corners[1], shared, corners[3]));
        expect(new int[]{above, -1, -1, 0, right, -1, -1, -1, -1}, 0,
                new MapLighting(corners[1], right, right, shared));
        expect(new int[]{-1, -1, -1, -1, above, -1, -1, 0, right}, 0,
                new MapLighting(corners[3], shared, above, above));
        // A sky light remainder must not bleed into the block light channel.
        expect(new int[]{-1, LightCoordsUtil.pack(2, 3), -1, -1, 0, LightCoordsUtil.pack(1, 2), -1, -1, -1}, 0,
                new MapLighting(0, LightCoordsUtil.smoothPack(8, 16), LightCoordsUtil.smoothPack(16, 26),
                        LightCoordsUtil.smoothPack(16, 24)));
        expect(new int[]{-1, -1, -1, -1, right, -1, -1, -1, -1}, 0, null);
        expect(new int[]{0, -1, 0, -1, right, -1, 0, -1, 0}, 0, null);
        expect(new int[]{-1, -1, -1, right, right, right, -1, -1, -1}, 0, null);
    }

    private static void verifyRenderer() {
        var state = new MapRenderState();
        state.texture = Identifier.withDefaultNamespace("map/test");
        var access = (MapLighting.Access) state;
        var light = new MapLighting(16, 32, 48, 64);
        var submissions = new ArrayList<Object>();
        var collector = (SubmitNodeCollector) Proxy.newProxyInstance(SubmitNodeCollector.class.getClassLoader(),
                new Class<?>[]{SubmitNodeCollector.class}, (proxy, method, args) -> {
                    if (method.getName().equals("submitCustomGeometry")) submissions.add(args[2]);
                    return null;
                });
        var renderer = Minecraft.getInstance().getMapRenderer();
        var pose = new PoseStack();
        access.krispaintingtweaks$setLighting(light);
        var draw = Arrays.stream(renderer.getClass().getMethods())
                .filter(m -> m.getName().equals("render") || m.getName().equals("submit"))
                .filter(m -> m.getParameterCount() == 5 && m.getParameterTypes()[0] == MapRenderState.class)
                .findFirst().orElseThrow();
        try {
            draw.invoke(renderer, state, pose, collector, true, 80);
            draw.invoke(renderer, state, pose, collector, false, 80);
            access.krispaintingtweaks$setLighting(null);
            draw.invoke(renderer, state, pose, collector, true, 80);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Failed to submit map geometry", e);
        }
        if (submissions.size() != 3 || !new MapSurface(light).equals(submissions.get(0))
                || submissions.get(1) instanceof MapSurface || submissions.get(2) instanceof MapSurface) {
            throw new AssertionError("Expected only the first framed map to use corner lighting");
        }
    }

    private static void verifyPlane(Direction face, Direction right, Direction up) {
        // Include the boundaries between sections, the origin and negative coordinates.
        for (int x : new int[]{-9, -8, -1, 0, 7, 8}) {
            for (int y : new int[]{-8, -1, 0, 7, 8}) {
                var center = BlockPos.ZERO.relative(right, x).relative(up, y);
                var section = MapLightCache.Section.at(face, center, 0);
                int i = section.index(center);
                for (int u = -1; u <= 1; u++) {
                    for (int v = -1; v <= 1; v++) {
                        var pos = center.relative(right, u).relative(up, v);
                        int expected = i + u * section.right() - v * section.down();
                        if (section.index(pos) != expected || expected < 0 || expected >= 100) {
                            throw new AssertionError("Map section edge mismatch for " + face + " at " + pos);
                        }
                    }
                }
                if (section.equals(MapLightCache.Section.at(face, center.relative(face), 0))
                        || section.equals(MapLightCache.Section.at(face.getOpposite(), center, 0))
                        || section.equals(MapLightCache.Section.at(face, center, 1))) {
                    throw new AssertionError("Unrelated maps share a section");
                }
            }
        }
    }

    private static void expect(int[] grid, int rotation, MapLighting expected) {
        MapLighting actual = MapLighting.fromGrid(grid, rotation);
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError("Rotation " + rotation + " expected " + expected + ", got " + actual);
        }
    }
}
