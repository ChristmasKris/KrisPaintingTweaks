package kris.paintingtweaks.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.decoration.GlowItemFrame;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.phys.AABB;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

// Sample each 8 by 8 section of a wall on first use in a view. A one-block border
// gives both sides of every section boundary the same four corner samples.
final class MapLightCache {
    private static final int SIZE = 8;
    private static final int STRIDE = SIZE + 2;
    private static final int[] EMPTY = new int[0];

    private final Map<Section, int[]> sections = new HashMap<>();
    private final int[] grid = new int[9];

    void clear() {
        sections.clear();
    }

    MapLighting extract(ItemFrame frame, int packedLight, float partialTick) {
        var pos = frame.getPos();
        var section = Section.at(frame.getDirection(), pos, partialTick);
        int[] samples = sections.get(section);
        if (samples == null) {
            samples = section.sample(frame);
            sections.put(section, samples);
        }
        if (samples == EMPTY) return null;
        int i = section.index(pos);
        int right = section.right();
        int down = section.down();
        // Keep the existing interpolation and rotation in map-local coordinates.
        grid[0] = samples[i - down - right];
        grid[1] = samples[i - down];
        grid[2] = samples[i - down + right];
        grid[3] = samples[i - right];
        grid[4] = packedLight >= 0 ? packedLight : samples[i];
        grid[5] = samples[i + right];
        grid[6] = samples[i + down - right];
        grid[7] = samples[i + down];
        grid[8] = samples[i + down + right];
        return grid[4] < 0 ? null : MapLighting.fromGrid(grid, frame.getRotation());
    }

    // The coordinate on the normal axis is exact. Only the two in-plane axes
    // are rounded down, including at negative world coordinates.
    record Section(Direction face, int x, int y, int z, float partialTick) {
        static Section at(Direction face, BlockPos pos, float partialTick) {
            var axis = face.getAxis();
            return new Section(face,
                    axis == Direction.Axis.X ? pos.getX() : pos.getX() & -SIZE,
                    axis == Direction.Axis.Y ? pos.getY() : pos.getY() & -SIZE,
                    axis == Direction.Axis.Z ? pos.getZ() : pos.getZ() & -SIZE, partialTick);
        }

        int index(BlockPos pos) {
            var axis = face.getAxis();
            int col = axis == Direction.Axis.X ? pos.getZ() - z : pos.getX() - x;
            int row = axis == Direction.Axis.Y ? pos.getZ() - z : pos.getY() - y;
            return (row + 1) * STRIDE + col + 1;
        }

        int right() {
            return face == Direction.NORTH || face == Direction.EAST ? -1 : 1;
        }

        int down() {
            return face == Direction.UP ? STRIDE : -STRIDE;
        }

        private boolean contains(ItemFrame frame) {
            if (frame instanceof GlowItemFrame || frame.getDirection() != face || !frame.hasFramedMap()) return false;
            var p = frame.getPos();
            int dx = p.getX() - x, dy = p.getY() - y, dz = p.getZ() - z;
            return face.getAxis().choose(dx, dy, dz) == 0
                    && dx >= -1 && dx <= SIZE && dy >= -1 && dy <= SIZE && dz >= -1 && dz <= SIZE;
        }

        private int[] sample(ItemFrame frame) {
            var axis = face.getAxis();
            var bounds = new AABB(x - 1, y - 1, z - 1,
                    x + (axis == Direction.Axis.X ? 2 : SIZE + 1),
                    y + (axis == Direction.Axis.Y ? 2 : SIZE + 1),
                    z + (axis == Direction.Axis.Z ? 2 : SIZE + 1));
            var maps = frame.level().getEntitiesOfClass(ItemFrame.class, bounds, this::contains);
            if (maps.size() < 2) return EMPTY;
            int[] samples = new int[STRIDE * STRIDE];
            Arrays.fill(samples, -1);
            var dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
            for (var other : maps) {
                samples[index(other.getPos())] = dispatcher.getPackedLightCoords(other, partialTick);
            }
            return samples;
        }
    }
}
