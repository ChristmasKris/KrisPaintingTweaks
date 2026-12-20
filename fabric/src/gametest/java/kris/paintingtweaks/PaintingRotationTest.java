package kris.paintingtweaks;

import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.PaintingVariantTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Reuse the same patch of wall in the disposable game-test world. */
final class PaintingRotationTest {
    private static final PaintingRotationTest CLIENT_TEST = new PaintingRotationTest(new BlockPos(0, 120, 0));

    private final BlockPos wall;
    private final BlockHitResult hit;
    private Map<String, List<String>> ownerHistory;
    private Map<String, List<String>> guestHistory;
    private UUID ownerId;
    private UUID guestId;

    PaintingRotationTest(BlockPos wall) {
        this.wall = wall;
        this.hit = new BlockHitResult(
                Vec3.atCenterOf(wall).relative(Direction.NORTH, 0.5), Direction.NORTH, wall, false);
    }

    static void verify(MinecraftServer server) {
        var owner = server.getPlayerList().getPlayers().getFirst();
        CLIENT_TEST.verifyPlayers(owner, FakePlayer.get(owner.level()));
    }

    void verifyPlayers(ServerPlayer owner, ServerPlayer guest) {
        var server = owner.level().getServer();
        ownerId = owner.getUUID();
        guestId = guest.getUUID();
        if (!history(owner).isEmpty() || !history(guest).isEmpty()) {
            throw new AssertionError("History leaked into a fresh world");
        }
        try {
            for (int width = 1; width <= 4; width++) {
                for (int height = 1; height <= 4; height++) {
                    checkCycle(owner, width, height);
                }
            }
            if (!history(owner).keySet().containsAll(List.of("1x2", "2x1", "2x2", "4x4"))) {
                throw new AssertionError("Painting sizes shared a cycle: " + history(owner));
            }
            checkReload(server);
            checkBypasses(owner);
            checkMultiplayer(server, owner, guest);
            ownerHistory = history(owner);
            guestHistory = history(guest);
        } finally {
            setWall(owner.level(), 0, 0);
        }
    }

    static void verifyReopened(MinecraftServer server) {
        var owner = server.getPlayerList().getPlayers().getFirst();
        CLIENT_TEST.checkSavedHistory(owner, FakePlayer.get(owner.level()));
    }

    static void verifyFreshWorld(MinecraftServer server) {
        if (!PaintingRotation.history(server, CLIENT_TEST.ownerId).isEmpty()
                || !PaintingRotation.history(server, CLIENT_TEST.guestId).isEmpty()) {
            throw new AssertionError("Previous players' painting histories leaked into the new save");
        }
    }

    private void checkSavedHistory(ServerPlayer owner, ServerPlayer guest) {
        if (!history(owner).equals(ownerHistory) || !history(guest).equals(guestHistory)) {
            throw new AssertionError("Player histories changed after reopening the world");
        }
        try {
            setWall(owner.level(), 1, 1);
            checkNext(guest);
            if (!history(owner).equals(ownerHistory)) throw new AssertionError("Guest advanced the owner's cycle");
        } finally {
            setWall(owner.level(), 0, 0);
        }
    }

    private static Map<String, List<String>> history(ServerPlayer player) {
        var snapshot = new HashMap<String, List<String>>();
        PaintingRotation.history(player.level().getServer(), player.getUUID())
                .forEach((size, ids) -> snapshot.put(size, List.copyOf(ids)));
        return snapshot;
    }

    private void checkCycle(ServerPlayer player, int width, int height) {
        var level = player.level();
        var expected = new HashSet<String>();
        var registry = level.registryAccess().lookupOrThrow(Registries.PAINTING_VARIANT);
        for (var variant : registry.getTagOrEmpty(PaintingVariantTags.PLACEABLE)) {
            if (variant.value().width() == width && variant.value().height() == height) {
                expected.add(variant.getRegisteredName());
            }
        }
        if (expected.isEmpty()) return;

        setWall(level, width, height);
        var placed = new ArrayList<String>();
        for (int i = 0; i < expected.size(); i++) {
            placed.add(place(player, new ItemStack(Items.PAINTING)));
        }
        if (!expected.equals(new HashSet<>(placed))) {
            throw new AssertionError("Unexpected cycle for " + width + "x" + height + ": " + placed);
        }
        String next = place(player, new ItemStack(Items.PAINTING));
        if (!expected.contains(next) || (expected.size() > 1 && next.equals(placed.getLast()))) {
            throw new AssertionError("Invalid first painting of the next cycle: " + next);
        }
        System.out.println("Verified " + placed.size() + " unique paintings of size " + width + "x" + height);
    }

    private static void checkReload(MinecraftServer server) {
        var cached = PaintingRotation.candidates(server, "4x4");
        if (cached.isEmpty() || cached != PaintingRotation.candidates(server, "4x4")) {
            throw new AssertionError("Expected a reused group of 4x4 paintings");
        }
        // Exercise the reload callback without triggering a full server reload.
        PaintingRotation.invalidateVariants(server);
        var rebuilt = PaintingRotation.candidates(server, "4x4");
        if (cached == rebuilt || !List.copyOf(cached.keySet()).equals(List.copyOf(rebuilt.keySet()))) {
            throw new AssertionError("Painting group did not rebuild in registry order");
        }
    }

    private void checkBypasses(ServerPlayer player) {
        var before = history(player);
        var rejected = Painting.create(player.level(), wall.north(), Direction.NORTH).orElseThrow();
        if (PaintingRotation.place(player.level(), player.getUUID(), rejected, () -> false)
                || !history(player).equals(before)) {
            throw new AssertionError("Rejected painting was counted");
        }
        var registry = player.level().registryAccess().lookupOrThrow(Registries.PAINTING_VARIANT);
        String last = before.get("4x4").getLast();
        var fixed = new ItemStack(Items.PAINTING);
        fixed.set(DataComponents.PAINTING_VARIANT, registry.get(Identifier.parse(last)).orElseThrow());
        if (!last.equals(place(player, fixed)) || !history(player).equals(before)) {
            throw new AssertionError("Placing a specific design changed the painting or its cycle");
        }
        var config = PaintingTweaksConfig.get();
        boolean enabled = config.nonRepeatingPlacement;
        try {
            config.nonRepeatingPlacement = false;
            place(player, new ItemStack(Items.PAINTING));
            if (!history(player).equals(before)) throw new AssertionError("Disabled rotation advanced the cycle");
        } finally {
            config.nonRepeatingPlacement = enabled;
        }
    }

    private void checkMultiplayer(MinecraftServer server, ServerPlayer owner, ServerPlayer guest) {
        setWall(owner.level(), 1, 1);
        if (!server.isSingleplayer()) {
            checkIsolation(owner, guest);
            return;
        }

        // Simulate Open to LAN without opening a network port or linking client classes on a server.
        try {
            var scope = server.getClass().getDeclaredField("multiplayerScope");
            scope.setAccessible(true);
            var previous = scope.get(server);
            try {
                scope.set(server, MinecraftServer.MultiplayerScope.LAN);
                checkIsolation(owner, guest);
            } finally {
                scope.set(server, previous);
            }
        } catch (ReflectiveOperationException failure) {
            throw new AssertionError("Could not simulate Open to LAN", failure);
        }
    }

    private void checkIsolation(ServerPlayer owner, ServerPlayer guest) {
        if (!history(guest).isEmpty()) throw new AssertionError("Guest inherited the owner's history");
        var before = history(owner);
        checkNext(guest);
        if (!history(owner).equals(before)) throw new AssertionError("Guest advanced the owner's cycle");
        var guestBefore = history(guest);
        checkNext(owner);
        if (!history(guest).equals(guestBefore)) throw new AssertionError("Owner advanced the guest's cycle");
    }

    private void checkNext(ServerPlayer player) {
        var cycle = new ArrayList<>(history(player).getOrDefault("1x1", List.of()));
        String next = place(player, new ItemStack(Items.PAINTING));
        if (cycle.contains(next)) throw new AssertionError("Repeated painting " + next + " in " + cycle);
        cycle.add(next);
        if (!cycle.equals(history(player).get("1x1"))) {
            throw new AssertionError("Expected " + cycle + " for " + player.getUUID() + ", got " + history(player));
        }
    }

    private void setWall(ServerLevel level, int width, int height) {
        for (int x = -2; x < 2; x++) {
            for (int y = -1; y <= 2; y++) {
                boolean solid = x >= -width / 2 && x < (width + 1) / 2
                        && y >= -(height - 1) / 2 && y <= height / 2;
                level.setBlockAndUpdate(wall.offset(x, y, 0), (solid ? Blocks.STONE : Blocks.AIR).defaultBlockState());
            }
        }
    }

    private String place(ServerPlayer player, ItemStack stack) {
        var previous = player.getMainHandItem();
        try {
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            Items.PAINTING.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
            var placed = player.level().getEntities(EntityTypes.PAINTING,
                    p -> !p.isRemoved() && p.position().distanceToSqr(hit.getLocation()) < 9);
            if (placed.size() != 1) throw new AssertionError("Expected one painting, got " + placed.size());
            var painting = placed.getFirst();
            String variant = painting.getVariant().getRegisteredName();
            painting.discard();
            return variant;
        } finally {
            player.setItemInHand(InteractionHand.MAIN_HAND, previous);
        }
    }
}
