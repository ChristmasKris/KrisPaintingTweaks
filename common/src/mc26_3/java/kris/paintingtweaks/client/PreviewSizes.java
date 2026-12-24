package kris.paintingtweaks.client;

import kris.paintingtweaks.mixin.client.NamedTagAccessor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.tags.PaintingVariantTags;
import net.minecraft.world.entity.decoration.painting.PaintingVariant;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;

// Owned by one level's placement preview. Only the registry index survives
// between checks. Wall support and collisions can change every tick.
final class PreviewSizes {
    private record Size(int width, int height) {}

    private Registry<PaintingVariant> registry;
    private List<?> contents;
    private final List<Holder<PaintingVariant>> choices = new ArrayList<>();
    private int widest;
    private int[] widthAtHeight = new int[0];

    List<Holder<PaintingVariant>> prepare(Registry<PaintingVariant> registry, ClientLevel level,
                                         BlockPos wall, Direction face) {
        var tag = registry.get(PaintingVariantTags.PLACEABLE).orElse(null);
        if (tag == null || !tag.isBound()) return List.of();
        var current = ((NamedTagAccessor) tag).krispaintingtweaks$contents();
        if (this.registry != registry || contents != current) {
            this.registry = registry;
            contents = current;
            choices.clear();
            var sizes = new HashSet<Size>();
            widest = 0;
            int tallest = 0;
            for (var holder : tag) {
                var variant = holder.value();
                if (!sizes.add(new Size(variant.width(), variant.height()))) continue;
                choices.add(holder);
                widest = Math.max(widest, variant.width());
                tallest = Math.max(tallest, variant.height());
            }
            // Stable sorting preserves the registry order of equal-area alternatives.
            choices.sort(Comparator.comparingInt((Holder<PaintingVariant> h) -> h.value().area()).reversed());
            widthAtHeight = new int[tallest];
        }
        if (choices.size() > 1) checkSupport(level, wall, face.getCounterClockWise());
        return choices;
    }

    boolean canFit(PaintingVariant variant) {
        return choices.size() == 1 || variant.width() <= widthAtHeight[variant.height() - 1];
    }

    // A larger painting contains every backing block of the smaller rectangle
    // with the same anchor. Once a row hits a gap, all taller sizes share its cap.
    private void checkSupport(ClientLevel level, BlockPos wall, Direction across) {
        int width = widest;
        var pos = new BlockPos.MutableBlockPos();
        for (int row = 0; row < widthAtHeight.length; row++) {
            int y = wall.getY() + offset(row);
            for (int col = 0; col < width; col++) {
                int x = offset(col);
                pos.set(wall.getX() + x * across.getStepX(), y, wall.getZ() + x * across.getStepZ());
                var block = level.getBlockState(pos).getBlock();
                // NeoForge accepts extra support types. Only reject missing blocks
                // here and let the actual painting decide on all other surfaces.
                if (block == Blocks.AIR || block == Blocks.CAVE_AIR || block == Blocks.VOID_AIR) {
                    width = col;
                    break;
                }
            }
            widthAtHeight[row] = width;
        }
    }

    // Vanilla grows from the anchor in the order 0, +1, -1, +2, -2, ...
    private static int offset(int index) {
        return (index & 1) == 0 ? -(index / 2) : index / 2 + 1;
    }
}
