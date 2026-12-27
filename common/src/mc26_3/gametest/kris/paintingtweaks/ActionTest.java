package kris.paintingtweaks;

import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;

/** Run synchronously with fresh fake players in a disposable test world. */
public final class ActionTest {
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;
    private final ServerPlayer first;
    private final ServerPlayer second;
    private final BlockPos wall;
    private final BlockHitResult hit;
    private final PaintingTweaksConfig config = PaintingTweaksConfig.get();

    private ActionTest(ServerPlayer first, ServerPlayer second, BlockPos wall) {
        this.first = first;
        this.second = second;
        this.wall = wall;
        hit = new BlockHitResult(Vec3.atCenterOf(wall).relative(Direction.NORTH, 0.5), Direction.NORTH, wall, false);
    }

    public static void verify(ServerPlayer first, ServerPlayer second, BlockPos wall) {
        new ActionTest(first, second, wall).verify();
    }

    private void verify() {
        var level = first.level();
        var original = level.getBlockState(wall);
        var rules = level.getGameRules();
        boolean drops = rules.get(GameRules.ENTITY_DROPS);
        boolean oldRotate = config.nonRepeatingPlacement;
        boolean oldCycle = config.cyclePaintings;
        boolean oldPreserve = config.preservePainting;
        boolean oldRepeat = config.repeatPainting;
        boolean oldEmpty = config.cycleEmptyHand;
        var abilities = first.getAbilities();
        boolean build = abilities.mayBuild;
        boolean infinite = abilities.instabuild;
        try {
            level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
            rules.set(GameRules.ENTITY_DROPS, true, level.getServer());
            first.setPos(Vec3.atCenterOf(wall.north(2)).subtract(0, 1, 0));
            config.nonRepeatingPlacement = true;
            config.cyclePaintings = config.preservePainting = config.repeatPainting = false;
            config.cycleEmptyHand = true;
            abilities.mayBuild = true;
            abilities.instabuild = false;
            verifyDisabled();
            config.cyclePaintings = config.preservePainting = config.repeatPainting = true;
            verifyCycle();
            verifyDrops();
            verifyPauseAndKeys();
            verifyBrush();
            System.out.println("Verified painting actions, permissions, one-shot keys, drops and per-player history");
        } finally {
            config.nonRepeatingPlacement = oldRotate;
            config.cyclePaintings = oldCycle;
            config.preservePainting = oldPreserve;
            config.repeatPainting = oldRepeat;
            config.cycleEmptyHand = oldEmpty;
            abilities.mayBuild = build;
            abilities.instabuild = infinite;
            first.setShiftKeyDown(false);
            second.setShiftKeyDown(false);
            first.setItemInHand(HAND, ItemStack.EMPTY);
            second.setItemInHand(HAND, ItemStack.EMPTY);
            rules.set(GameRules.ENTITY_DROPS, drops, level.getServer());
            level.setBlockAndUpdate(wall, original);
        }
    }

    private void verifyDisabled() {
        first.setShiftKeyDown(true);
        var painting = place(first);
        var original = painting.getVariant();
        first.interactOn(painting, HAND, Vec3.ZERO);
        check(original.equals(painting.getVariant()), "Cycled while disabled");
        check(!drop(painting).has(DataComponents.PAINTING_VARIANT), "Preserved while disabled");
        painting = place(first);
        check(!original.equals(painting.getVariant()), "Repeated while disabled");
        painting.discard();
    }

    private void verifyCycle() {
        var level = first.level();
        var before = PaintingRotation.history(level.getServer(), first.getUUID());
        var painting = place(first);
        check(before.get("1x1").getLast().equals(painting.getVariant().getRegisteredName()), "Repeat picked wrong design");
        check(before.equals(PaintingRotation.history(level.getServer(), first.getUUID())), "Repeat moved normal cycle");
        var name = Component.literal("Keep my name");
        painting.setCustomName(name);
        var box = painting.getBoundingBox();
        var initial = painting.getVariant();
        first.setShiftKeyDown(false);
        first.interactOn(painting, HAND, Vec3.ZERO);
        first.setShiftKeyDown(true);
        first.interactOn(painting, InteractionHand.OFF_HAND, Vec3.ZERO);
        first.getAbilities().mayBuild = false;
        first.interactOn(painting, HAND, Vec3.ZERO);
        first.getAbilities().mayBuild = true;
        painting.setPermanentlyInvulnerable(true);
        first.interactOn(painting, HAND, Vec3.ZERO);
        painting.setPermanentlyInvulnerable(false);
        first.setItemInHand(HAND, new ItemStack(Items.PAINTING));
        first.interactOn(painting, HAND, Vec3.ZERO);
        check(initial.equals(painting.getVariant()), "Missing key, permissions, invulnerability or held item ignored");
        var seen = new HashSet<>(before.get("1x1"));
        var possible = PaintingRotation.candidates(level.getServer(), "1x1").keySet();
        config.cycleEmptyHand = false;
        while (seen.size() < possible.size()) {
            int count = first.getMainHandItem().getCount();
            check(first.interactOn(painting, HAND, Vec3.ZERO).consumesAction(), "Cycle action failed");
            check(seen.add(painting.getVariant().getRegisteredName()), "In-place cycle repeated early");
            check(!painting.isRemoved() && box.equals(painting.getBoundingBox()) && name.equals(painting.getCustomName()),
                    "In-place cycle changed the entity, size or name");
            check(first.getMainHandItem().getCount() == count, "In-place cycle consumed a painting");
            config.cycleEmptyHand = true;
            first.setItemInHand(HAND, ItemStack.EMPTY);
        }
        check(possible.equals(seen), "Not every variant was reachable");
        var last = painting.getVariant();
        first.interactOn(painting, HAND, Vec3.ZERO);
        check(!last.equals(painting.getVariant()), "Repeat at cycle boundary");
        var current = painting.getVariant();
        check(PaintingRotation.history(level.getServer(), second.getUUID()).isEmpty(), "Cycle leaked to second player");
        second.setShiftKeyDown(true);
        boolean guestBuild = second.getAbilities().mayBuild;
        try {
            second.getAbilities().mayBuild = true;
            second.setPos(first.position());
            check(second.interactOn(painting, HAND, Vec3.ZERO).consumesAction(), "Guest cycle failed");
        } finally {
            second.getAbilities().mayBuild = guestBuild;
        }
        var guest = PaintingRotation.history(level.getServer(), second.getUUID());
        check(!current.equals(painting.getVariant()), "Guest did not change artwork");
        check(List.of(painting.getVariant().getRegisteredName()).equals(guest.get("1x1")), "Guest counted owner's choice");
        painting.discard();
        var matching = place(first);
        check(current.equals(matching.getVariant()), "Repeat ignored the most recent cycle action");
        check(guest.equals(PaintingRotation.history(level.getServer(), second.getUUID())), "Repeat changed guest history");
        matching.discard();
    }

    private void verifyDrops() {
        first.setShiftKeyDown(false);
        check(!drop(place(first)).has(DataComponents.PAINTING_VARIANT), "Preserved without modifier");
        var painting = place(first);
        var original = painting.getVariant();
        var name = Component.literal("Retained");
        painting.setCustomName(name);
        first.setShiftKeyDown(true);
        var stack = drop(painting);
        check(original.equals(stack.get(DataComponents.PAINTING_VARIANT)), "Drop lost its design");
        check(name.equals(stack.get(DataComponents.CUSTOM_NAME)), "Drop lost its custom name");
        first.setShiftKeyDown(false);
        place(first).discard();
        var server = first.level().getServer();
        var before = PaintingRotation.history(server, first.getUUID());
        first.setShiftKeyDown(true);
        var fixed = place(first, stack);
        check(original.equals(fixed.getVariant()), "Repeat overrode preserved design");
        check(before.equals(PaintingRotation.history(server, first.getUUID())), "Fixed design advanced cycle");
        first.getAbilities().instabuild = true;
        breakPainting(fixed);
        check(items().isEmpty(), "Creative broke drop rules");
        first.getAbilities().instabuild = false;
        var rules = first.level().getGameRules();
        rules.set(GameRules.ENTITY_DROPS, false, server);
        breakPainting(place(first));
        check(items().isEmpty(), "Preserve ignored entity drops game rule");
        rules.set(GameRules.ENTITY_DROPS, true, server);
        var indirect = place(first);
        check(indirect.hurtServer(first.level(), first.damageSources().thrown(second, first), 1), "Indirect break failed");
        var dropped = items();
        check(dropped.size() == 1 && !dropped.getFirst().getItem().has(DataComponents.PAINTING_VARIANT),
                "Indirect damage preserved a painting");
        dropped.getFirst().discard();
    }

    private void verifyPauseAndKeys() {
        var server = first.level().getServer();
        var before = PaintingRotation.history(server, first.getUUID());
        config.nonRepeatingPlacement = false;
        first.setShiftKeyDown(false);
        var regular = place(first);
        var original = regular.getVariant();
        regular.discard();
        PlayerActions.receive(first, new ActionPacket(ActionPacket.REPEAT));
        var painting = place(first);
        check(original.equals(painting.getVariant()), "Repeat failed while placement rotation was off");
        check(before.equals(PaintingRotation.history(server, first.getUUID())), "Repeat advanced paused history");
        PlayerActions.receive(first, new ActionPacket(ActionPacket.CYCLE));
        first.interactOn(painting, HAND, Vec3.ZERO);
        var next = painting.getVariant();
        check(!original.equals(next), "Custom key did not cycle");
        first.interactOn(painting, HAND, Vec3.ZERO);
        check(next.equals(painting.getVariant()), "Custom key fired twice");
        PlayerActions.receive(first, new ActionPacket(ActionPacket.PRESERVE));
        check(next.equals(drop(painting).get(DataComponents.PAINTING_VARIANT)), "Custom preserve key failed");
        check(!drop(place(first)).has(DataComponents.PAINTING_VARIANT), "Custom preserve key fired twice");
    }

    private void verifyBrush() {
        boolean enabled = config.brushCycling;
        boolean wear = config.brushDurability;
        boolean particles = config.brushParticles;
        String brushItem = config.brushItem;
        config.nonRepeatingPlacement = true;
        config.cyclePaintings = config.repeatPainting = false;
        var painting = place(first);
        boolean guestBuild = second.getAbilities().mayBuild;
        try {
            var original = painting.getVariant();
            var brush = new ItemStack(Items.BRUSH);
            first.setItemInHand(HAND, brush);
            first.setShiftKeyDown(false);
            config.brushItem = " brush ";
            config.brushCycling = false;
            config.brushDurability = true;
            config.brushParticles = true;
            PlayerActions.receive(first, new ActionPacket(ActionPacket.BRUSH));
            first.interactOn(painting, HAND, Vec3.ZERO);
            check(original.equals(painting.getVariant()), "Disabled brush changed painting");
            config.brushCycling = true;
            PlayerActions.receive(first, new ActionPacket(ActionPacket.BRUSH));
            first.interactOn(painting, InteractionHand.OFF_HAND, Vec3.ZERO);
            first.getAbilities().mayBuild = false;
            first.interactOn(painting, HAND, Vec3.ZERO);
            first.getAbilities().mayBuild = true;
            PlayerActions.receive(first, new ActionPacket(ActionPacket.BRUSH));
            painting.setPermanentlyInvulnerable(true);
            first.interactOn(painting, HAND, Vec3.ZERO);
            painting.setPermanentlyInvulnerable(false);
            check(original.equals(painting.getVariant()) && brush.getDamageValue() == 0, "Failed brush action cost durability or changed artwork");
            PlayerActions.receive(first, new ActionPacket(ActionPacket.BRUSH));
            first.interactOn(painting, HAND, Vec3.ZERO);
            var next = painting.getVariant();
            check(!original.equals(next) && brush.getDamageValue() == 1, "Brush requires normal cycling or did not use durability");
            first.interactOn(painting, HAND, Vec3.ZERO);
            check(next.equals(painting.getVariant()) && brush.getDamageValue() == 1, "Brush intent fired twice");
            config.brushDurability = false;
            PlayerActions.receive(first, new ActionPacket(ActionPacket.BRUSH));
            first.interactOn(painting, HAND, Vec3.ZERO);
            check(!next.equals(painting.getVariant()) && brush.getDamageValue() == 1, "Durability-free brush action failed");
            var current = painting.getVariant();
            second.getAbilities().mayBuild = true;
            second.setShiftKeyDown(false);
            second.setItemInHand(HAND, new ItemStack(Items.FEATHER));
            second.interactOn(painting, HAND, Vec3.ZERO);
            check(current.equals(painting.getVariant()), "Brush accepted wrong item");
            config.brushItem = "minecraft:feather";
            second.interactOn(painting, HAND, Vec3.ZERO);
            check(!current.equals(painting.getVariant()) && second.getMainHandItem().getCount() == 1, "Vanilla custom brush action failed");
        } finally {
            config.brushCycling = enabled;
            config.brushDurability = wear;
            config.brushParticles = particles;
            config.brushItem = brushItem;
            second.getAbilities().mayBuild = guestBuild;
            painting.discard();
        }
    }

    private Painting place(ServerPlayer player) {
        return place(player, new ItemStack(Items.PAINTING));
    }

    private Painting place(ServerPlayer player, ItemStack stack) {
        player.setItemInHand(HAND, stack);
        Items.PAINTING.useOn(new UseOnContext(player, HAND, hit));
        player.setItemInHand(HAND, ItemStack.EMPTY);
        var paintings = player.level().getEntities(EntityTypes.PAINTING, p -> !p.isRemoved() && wall.north().equals(p.getPos()));
        check(paintings.size() == 1, "Expected a single painting");
        var result = paintings.getFirst();
        check(result.getVariant().value().width() == 1 && result.getVariant().value().height() == 1, "Expected 1x1");
        return result;
    }

    private void breakPainting(Painting painting) {
        check(painting.hurtServer(first.level(), first.damageSources().playerAttack(first), 1) && painting.isRemoved(),
                "Could not break painting");
    }

    private List<? extends ItemEntity> items() {
        return first.level().getEntities(EntityTypes.ITEM,
                item -> !item.isRemoved() && item.position().distanceToSqr(hit.getLocation()) < 2);
    }

    private ItemStack drop(Painting painting) {
        breakPainting(painting);
        var items = items();
        check(items.size() == 1 && items.getFirst().getItem().is(Items.PAINTING)
                && items.getFirst().getItem().getCount() == 1, "Expected one vanilla painting drop");
        var item = items.getFirst();
        var stack = item.getItem().copy();
        item.discard();
        return stack;
    }

    private static void check(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
    }
}
