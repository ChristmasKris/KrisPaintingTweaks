package kris.paintingtweaks.client;

import com.mojang.serialization.Lifecycle;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.PaintingVariantTags;
import net.minecraft.tags.TagLoader;
import net.minecraft.world.entity.decoration.painting.PaintingVariant;
import net.minecraft.world.entity.decoration.painting.PaintingVariants;

import java.util.List;
import java.util.Map;

public final class PreviewSizesTest {
    public static void verifyReload(ClientLevel level) {
        // Use a private registry so the test never rebinds the world's tags.
        var source = level.registryAccess().lookupOrThrow(Registries.PAINTING_VARIANT);
        var registry = new MappedRegistry<>(Registries.PAINTING_VARIANT, Lifecycle.stable());
        for (var key : List.of(PaintingVariants.POINTER, PaintingVariants.POOL, PaintingVariants.WANDERER,
                PaintingVariants.KEBAB, PaintingVariants.AZTEC)) {
            registry.register(key, source.getOrThrow(key).value(), RegistrationInfo.BUILT_IN);
        }
        var pointer = registry.getOrThrow(PaintingVariants.POINTER);
        var pool = registry.getOrThrow(PaintingVariants.POOL);
        var tall = registry.getOrThrow(PaintingVariants.WANDERER);
        var first = registry.getOrThrow(PaintingVariants.KEBAB);
        var second = registry.getOrThrow(PaintingVariants.AZTEC);
        var tag = PaintingVariantTags.PLACEABLE;
        registry.bindTags(Map.of(tag, List.of(first, second, pool, tall)));
        registry.freeze();

        var sizes = new PreviewSizes();
        var wall = new BlockPos(8, 201, 8);
        if (!sizes.prepare(registry, level, wall, Direction.NORTH).equals(List.of(pool, tall, first))) {
            throw new AssertionError("Expected stable size ordering and one representative per size");
        }
        // The new tag has the same number of entries and reverses an equal-area pair.
        List<Holder<PaintingVariant>> changed = List.of(tall, second, pointer, pool);
        registry.prepareTagReload(new TagLoader.LoadResult<>(Registries.PAINTING_VARIANT, Map.of(tag, changed))).apply();
        if (!sizes.prepare(registry, level, wall, Direction.NORTH).equals(List.of(pointer, tall, pool, second))) {
            throw new AssertionError("Stale sizes after a tag reload");
        }
        registry.prepareTagReload(new TagLoader.LoadResult<>(Registries.PAINTING_VARIANT, Map.of())).apply();
        if (!sizes.prepare(registry, level, wall, Direction.NORTH).isEmpty()) {
            throw new AssertionError("Removed tag still provides painting sizes");
        }
    }
}
