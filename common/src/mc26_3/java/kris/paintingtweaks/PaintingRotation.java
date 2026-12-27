package kris.paintingtweaks;

import com.mojang.serialization.Codec;
import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.PaintingVariantTags;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.entity.decoration.painting.PaintingVariant;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
    // The existing size lists still represent only the normal, non-repeating cycle.
    // A separate key is needed only if repeat is enabled while rotation is paused.
    private static final String PAUSED = "last/";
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
        var cycles = new HashMap<>(RotationStorage.get(server).players.getOrDefault(playerId, Map.of()));
        cycles.keySet().removeIf(key -> key.startsWith(PAUSED));
        return Map.copyOf(cycles);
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

    public static boolean onPlacement(ServerPlayer player, Painting painting, BooleanSupplier spawn) {
        boolean rotate = PaintingTweaksConfig.get().nonRepeatingPlacement;
        boolean remember = PlayerActions.repeatEnabled(player);
        if (!remember) return !rotate ? spawn.getAsBoolean() : place(player.level(), player.getUUID(), painting, spawn);

        // Vanilla selected the size and checked the wall first. Never force a different size.
        var server = player.level().getServer();
        var state = RotationStorage.get(server);
        var uuid = player.getUUID();
        String key = sizeKey(painting.getVariant().value());
        var cycles = state.players.getOrDefault(uuid, Map.of());
        if (PlayerActions.repeat(player)) {
            var last = cycles.getOrDefault(PAUSED + key, cycles.getOrDefault(key, List.of()));
            if (!last.isEmpty()) {
                var previous = candidates(server, key).get(last.getLast());
                if (previous != null) {
                    painting.setComponent(DataComponents.PAINTING_VARIANT, previous);
                    return spawn.getAsBoolean();
                }
            }
        }
        // A missing or retired design is a normal first placement.
        if (rotate) return place(player.level(), uuid, painting, spawn);
        if (!spawn.getAsBoolean()) return false;
        var updated = new HashMap<>(cycles);
        updated.put(PAUSED + key, List.of(painting.getVariant().getRegisteredName()));
        state.store(uuid, updated);
        return true;
    }

    public static boolean isBrush(ItemStack held) {
        var config = PaintingTweaksConfig.get();
        if (!config.brushCycling || held.isEmpty()) return false;
        var id = config.brushItem.trim();
        if (!id.contains(":")) id = "minecraft:" + id;
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(held.getItem()).toString().equals(id);
    }

    public static boolean cycle(ServerPlayer player, Painting painting) {
        var config = PaintingTweaksConfig.get();
        var held = player.getMainHandItem();
        boolean brush = isBrush(held) && PlayerActions.brush(player);
        if (!brush) {
            if (!held.isEmpty() && (config.cycleEmptyHand || !held.is(Items.PAINTING))) return false;
            if (!PlayerActions.cycle(player)) return false;
        }
        if (!player.mayBuild() || player.isSpectator()
                || painting.isRemoved() || painting.isInvulnerable() || painting.level() != player.level()) {
            return false;
        }
        // Check the whole footprint, including the backing blocks on a protected boundary.
        var behind = painting.getDirection().getOpposite();
        for (var pos : BlockPos.betweenClosed(painting.getBoundingBox().deflate(1.0e-5))) {
            if (!player.mayInteract(player.level(), pos) || !player.mayInteract(player.level(), pos.relative(behind))) {
                return false;
            }
        }
        if (!advance(player.level().getServer(), player.getUUID(), painting, null)) return false;
        if (brush) {
            if (config.brushDurability && !player.getAbilities().instabuild && held.isDamageableItem()) {
                held.hurtAndBreak(1, player, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
            }
            if (config.brushParticles) {
                var center = painting.getBoundingBox().getCenter().relative(painting.getDirection(), 0.08);
                player.level().sendParticles(net.minecraft.core.particles.ParticleTypes.WAX_OFF,
                        center.x, center.y, center.z, 6, 0.15, 0.15, 0.15, 0.02);
            }
        }
        if (config.cycleSound) painting.playPlacementSound();
        if (config.cycleFeedback) {
            player.sendOverlayMessage(Component.literal(painting.getVariant().getRegisteredName()));
        }
        return true;
    }

    public static boolean place(ServerLevel level, UUID playerId, Painting painting, BooleanSupplier spawn) {
        return advance(level.getServer(), playerId, painting, spawn);
    }

    private static boolean advance(MinecraftServer server, UUID playerId, Painting painting, BooleanSupplier spawn) {
        // In-place changes have no entity spawn. They always pick another design.
        boolean inPlace = spawn == null;
        var rolled = painting.getVariant();
        String key = sizeKey(rolled.value());
        String rolledId = rolled.getRegisteredName();
        var candidates = candidates(server, key);
        if (candidates.size() < 2 || !candidates.containsKey(rolledId)) {
            return !inPlace && spawn.getAsBoolean();
        }

        var state = RotationStorage.get(server);
        var cycles = state.players.getOrDefault(playerId, Map.of());
        var seen = new LinkedHashSet<>(cycles.getOrDefault(key, List.of()));
        seen.retainAll(candidates.keySet());
        // Never count someone else's painting as one of this player's selections.
        // Skip the visible design for this click only. If it was the sole option left,
        // start a new cycle so an in-place click always produces a visible change.
        Set<String> excluded = seen;
        if (inPlace && !seen.contains(rolledId)) {
            excluded = new LinkedHashSet<>(seen);
            excluded.add(rolledId);
        }
        boolean newCycle = excluded.size() == candidates.size();
        if (newCycle) {
            excluded = new LinkedHashSet<>();
            if (inPlace) excluded.add(rolledId);
            if (!inPlace || candidates.size() > 2) excluded.add(seen.getLast());
        }
        if (excluded.contains(rolledId)) {
            int pick = painting.getRandom().nextInt(candidates.size() - excluded.size());
            for (var entry : candidates.entrySet()) {
                if (!excluded.contains(entry.getKey()) && pick-- == 0) {
                    painting.setComponent(DataComponents.PAINTING_VARIANT, entry.getValue());
                    break;
                }
            }
        }
        if (!inPlace && !spawn.getAsBoolean()) return false;

        if (newCycle) seen.clear();
        seen.add(painting.getVariant().getRegisteredName());
        var updated = new HashMap<>(cycles);
        updated.put(key, List.copyOf(seen));
        updated.remove(PAUSED + key);
        state.store(playerId, updated);
        return true;
    }

    private void store(UUID playerId, Map<String, List<String>> updated) {
        players.put(playerId, Map.copyOf(updated));
        setDirty();
    }
}
