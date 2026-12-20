package kris.paintingtweaks;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.PaintingVariantTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

@EventBusSubscriber(modid = PaintingTweaks.MOD_ID)
public final class PaintingServerTest {
    private static final Identifier ID = Identifier.fromNamespaceAndPath(PaintingTweaks.MOD_ID, "placement");

    @SubscribeEvent
    public static void registerFunction(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, ID, () -> PaintingServerTest::verify);
    }

    @SubscribeEvent
    public static void registerTest(RegisterGameTestsEvent event) {
        var data = new TestData<>(event.registerEnvironment(ID), Identifier.withDefaultNamespace("empty"), 20, 1, true);
        event.registerTest(ID, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, ID), data));
    }

    private static void verify(GameTestHelper test) {
        var level = test.getLevel();
        var first = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "PainterOne"));
        var second = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "PainterTwo"));
        var variants = level.registryAccess().lookupOrThrow(Registries.PAINTING_VARIANT);
        var eligible = new HashSet<String>();
        for (var variant : variants.getTagOrEmpty(PaintingVariantTags.PLACEABLE)) {
            if (variant.value().width() == 1 && variant.value().height() == 1) {
                eligible.add(variant.getRegisteredName());
            }
        }
        test.assertTrue(eligible.size() > 1, "Expected several 1x1 painting variants");

        // Hang each painting inside the 1x1x1 empty structure against its south wall.
        var wall = test.absolutePos(BlockPos.ZERO).south();
        var previous = level.getBlockState(wall);
        level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
        try {
            var firstCycle = new ArrayList<String>();
            firstCycle.add(place(test, first, wall));
            test.assertTrue(PaintingRotation.history(level.getServer(), second.getUUID()).isEmpty(),
                    "Second player inherited first player's history");
            String guest = place(test, second, wall);
            while (firstCycle.size() < eligible.size()) firstCycle.add(place(test, first, wall));
            test.assertTrue(eligible.equals(new HashSet<>(firstCycle)), "Repeated or missing designs in " + firstCycle);
            test.assertTrue(firstCycle.equals(PaintingRotation.history(level.getServer(), first.getUUID()).get("1x1")),
                    "Owner's history differed from the actual paintings");
            test.assertTrue(!place(test, first, wall).equals(firstCycle.getLast()), "Repeat at the cycle boundary");
            test.assertTrue(List.of(guest).equals(PaintingRotation.history(level.getServer(), second.getUUID()).get("1x1")),
                    "Guest's history advanced during the owner's placements");
        } finally {
            level.setBlockAndUpdate(wall, previous);
        }
        System.out.println("Verified independent NeoForge placement cycles for " + eligible.size() + " paintings");
        test.succeed();
    }

    private static String place(GameTestHelper test, ServerPlayer player, BlockPos wall) {
        var hit = new BlockHitResult(Vec3.atCenterOf(wall).relative(Direction.NORTH, 0.5), Direction.NORTH, wall, false);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.PAINTING));
        Items.PAINTING.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        var paintings = test.getLevel().getEntities(EntityTypes.PAINTING,
                p -> !p.isRemoved() && p.position().distanceToSqr(hit.getLocation()) < 1);
        test.assertTrue(paintings.size() == 1, "Expected exactly one hanging painting");
        var painting = paintings.getFirst();
        var variant = painting.getVariant();
        painting.discard();
        test.assertTrue(variant.value().width() == 1 && variant.value().height() == 1, "Wrong painting size");
        return variant.getRegisteredName();
    }
}
