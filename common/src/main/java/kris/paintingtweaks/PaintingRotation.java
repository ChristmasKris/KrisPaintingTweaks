package kris.paintingtweaks;

import com.mojang.serialization.Codec;
import net.minecraft.core.Holder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.PaintingVariantTags;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.entity.decoration.painting.PaintingVariant;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;

public final class PaintingRotation extends SavedData {
    // Keep the original Fabric save format. Only variant IDs are persistent.
    static final Codec<PaintingRotation> CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC,
            Codec.unboundedMap(Codec.STRING, Codec.STRING.listOf()))
            .xmap(PaintingRotation::new, data -> data.players);
    private final Map<UUID, Map<String, List<String>>> players;
    private Map<String, Map<String, Holder<PaintingVariant>>> variantsBySize;

    PaintingRotation() {
        players = new HashMap<>();
    }

    private PaintingRotation(Map<UUID, Map<String, List<String>>> saved) {
        players = new HashMap<>(saved);
    }

    static Map<String, List<String>> history(MinecraftServer server, UUID playerId) {
        return RotationStorage.get(server).players.getOrDefault(playerId, Map.of());
    }

    public static void invalidateVariants(MinecraftServer server) {
        RotationStorage.get(server).variantsBySize = null;
    }

    private static String sizeKey(PaintingVariant variant) {
        return variant.width() + "x" + variant.height();
    }

    static Map<String, Holder<PaintingVariant>> candidates(MinecraftServer server, String key) {
        var state = RotationStorage.get(server);
        if (state.variantsBySize == null) {
            var bySize = new HashMap<String, Map<String, Holder<PaintingVariant>>>();
            var variants = server.registryAccess().lookupOrThrow(Registries.PAINTING_VARIANT);
            for (var variant : variants.getTagOrEmpty(PaintingVariantTags.PLACEABLE)) {
                bySize.computeIfAbsent(sizeKey(variant.value()), ignored -> new LinkedHashMap<>())
                        .put(variant.getRegisteredName(), variant);
            }
            state.variantsBySize = bySize;
        }
        return state.variantsBySize.getOrDefault(key, Map.of());
    }

    public static boolean place(ServerLevel level, UUID playerId, Painting painting, BooleanSupplier spawn) {
        // Vanilla has already selected a fitting painting. Keep the exact width
        // and height, including when two different shapes have the same area.
        var rolled = painting.getVariant();
        String key = sizeKey(rolled.value());
        String rolledId = rolled.getRegisteredName();
        var server = level.getServer();
        var candidates = candidates(server, key);
        if (candidates.size() < 2 || !candidates.containsKey(rolledId)) {
            return spawn.getAsBoolean();
        }

        var cycles = history(server, playerId);
        var seen = new LinkedHashSet<>(cycles.getOrDefault(key, List.of()));
        seen.retainAll(candidates.keySet());
        // At the start of a new cycle only the very last pick is off limits.
        boolean newCycle = seen.size() == candidates.size();
        Set<String> excluded = newCycle ? Set.of(seen.getLast()) : seen;
        if (excluded.contains(rolledId)) {
            // Preserve registry order and draw once, without copying the group.
            int pick = painting.getRandom().nextInt(candidates.size() - excluded.size());
            for (var entry : candidates.entrySet()) {
                if (!excluded.contains(entry.getKey()) && pick-- == 0) {
                    painting.setComponent(DataComponents.PAINTING_VARIANT, entry.getValue());
                    break;
                }
            }
        }
        if (!spawn.getAsBoolean()) {
            return false;
        }

        if (newCycle) seen.clear();
        seen.add(painting.getVariant().getRegisteredName());
        var updated = new HashMap<>(cycles);
        updated.put(key, List.copyOf(seen));
        var state = RotationStorage.get(server);
        state.players.put(playerId, Map.copyOf(updated));
        state.setDirty();
        return true;
    }
}
