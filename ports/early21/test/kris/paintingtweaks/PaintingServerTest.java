package kris.paintingtweaks;

import com.mojang.authlib.GameProfile;
import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.PaintingVariantTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

@GameTestHolder(PaintingTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PaintingServerTest {
    @GameTest(template = "empty")
    public static void verify(GameTestHelper test) {
        try {
            verifyPlacement(test);
        } catch (RuntimeException | Error e) {
            e.printStackTrace();
            throw e;
        }
    }

    private static void verifyPlacement(GameTestHelper test) {
        var level = test.getLevel();
        var server = level.getServer();
        var first = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "PainterOne"));
        var second = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "PainterTwo"));
        var variants = level.registryAccess().lookupOrThrow(Registries.PAINTING_VARIANT);
        var eligible = new HashSet<String>();
        for (var holder : variants.getTagOrEmpty(PaintingVariantTags.PLACEABLE)) {
            var variant = holder.value();
            if (variant.width() == 1 && variant.height() == 1) {
                eligible.add(holder.unwrapKey().orElseThrow().location().toString());
            }
        }
        require(eligible.size() > 1, "Expected several 1x1 painting variants");
        var wall = test.absolutePos(new BlockPos(2, 2, 3));
        level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
        var config = PaintingTweaksConfig.get();
        boolean enabled = config.nonRepeatingPlacement;
        try {
            var cycle = new ArrayList<String>();
            cycle.add(place(test, first, wall));
            require(PaintingRotation.history(server, second.getUUID()).isEmpty(), "Leaked history");
            String guest = place(test, second, wall);
            while (cycle.size() < eligible.size()) cycle.add(place(test, first, wall));
            require(eligible.equals(new HashSet<>(cycle)), "Repeated or missing designs: " + cycle);
            require(cycle.equals(PaintingRotation.history(server, first.getUUID()).get("1x1")), "Wrong owner history");
            require(!place(test, first, wall).equals(cycle.get(cycle.size() - 1)), "Cycle boundary repeat");
            require(List.of(guest).equals(PaintingRotation.history(server, second.getUUID()).get("1x1")), "Guest advanced");
            config.nonRepeatingPlacement = false;
            var before = PaintingRotation.history(server, first.getUUID());
            place(test, first, wall);
            require(before.equals(PaintingRotation.history(server, first.getUUID())), "Disabled shuffle advanced");
            var codec = PaintingRotation.CODEC;
            var nbt = codec.encodeStart(NbtOps.INSTANCE, RotationStorage.get(server)).result().orElseThrow();
            var reading = codec.parse(NbtOps.INSTANCE, nbt).result().orElseThrow();
            require(nbt.equals(codec.encodeStart(NbtOps.INSTANCE, reading).result().orElseThrow()), "Save format changed");
        } finally {
            config.nonRepeatingPlacement = enabled;
            level.setBlockAndUpdate(wall, Blocks.AIR.defaultBlockState());
        }
        System.out.println("Verified independent cycles and NBT for " + eligible.size() + " paintings");
        test.succeed();
    }

    private static String place(GameTestHelper test, ServerPlayer player, BlockPos wall) {
        var hit = new BlockHitResult(Vec3.atCenterOf(wall).relative(Direction.NORTH, 0.5), Direction.NORTH, wall, false);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.PAINTING));
        Items.PAINTING.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        var paintings = test.getLevel().getEntities(EntityType.PAINTING,
                p -> !p.isRemoved() && p.position().distanceToSqr(hit.getLocation()) < 1);
        require(paintings.size() == 1, "Expected exactly one painting");
        var painting = paintings.get(0);
        painting.discard();
        return painting.getVariant().unwrapKey().orElseThrow().location().toString();
    }

    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }
}
