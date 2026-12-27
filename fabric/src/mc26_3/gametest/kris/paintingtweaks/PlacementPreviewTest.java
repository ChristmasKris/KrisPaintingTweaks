package kris.paintingtweaks;

import kris.paintingtweaks.client.ArtMetadata;
import kris.paintingtweaks.client.PlacementPreview;
import kris.paintingtweaks.client.PreviewShapeTest;
import kris.paintingtweaks.client.PreviewSizesTest;
import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.entity.decoration.painting.PaintingVariants;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

import java.util.List;

@SuppressWarnings("UnstableApiUsage")
public final class PlacementPreviewTest implements FabricClientGameTest {
    private static final BlockPos WALL = new BlockPos(8, 201, 8);

    @Override
    public void runTest(ClientGameTestContext context) {
        context.waitForScreen(TitleScreen.class);
        try (var world = context.worldBuilder().create()) {
            context.waitFor(client -> client.level != null && client.player != null);
            world.getServer().runCommand("tp @a 8.5 200 3.5 0 0");
            context.waitFor(client -> Math.abs(client.player.getX() - 8.5) < 0.01 && client.level.hasChunk(0, 0));
            // Keep every fixture local to this disposable world and this client tick.
            context.runOnClient(client -> {
                verify(client.level);
                PreviewShapeTest.verifyBlocked(client);
                PreviewSizesTest.verifyReload(client.level);
            });
        }
    }

    private static void verify(ClientLevel level) {
        int before = level.getEntityCount();
        var preview = new PlacementPreview();
        var plain = new ItemStack(Items.PAINTING);
        var pointer = level.registryAccess().lookupOrThrow(Registries.PAINTING_VARIANT)
                .getOrThrow(PaintingVariants.POINTER);
        var pinned = plain.copy();
        pinned.set(DataComponents.PAINTING_VARIANT, pointer);
        verifySourceFooter(pinned);
        var legacy = plain.copy();
        var tag = new CompoundTag();
        tag.putString("variant", "minecraft:pointer");
        legacy.set(DataComponents.ENTITY_DATA, TypedEntityData.of(EntityTypes.PAINTING, tag));

        for (Direction face : Direction.Plane.HORIZONTAL) {
            for (int width = 1; width <= 5; width++) {
                for (int height = 1; height <= 5; height++) {
                    wall(level, face, width, height);
                    var fits = preview.candidates(level, WALL, face, plain);
                    var vanilla = Painting.create(level, WALL.relative(face), face).orElseThrow();
                    check(fits.contains(vanilla.getBoundingBox()), "Mismatched " + face + " wall " + width + "x" + height);
                }
            }

            wall(level, face, 4, 4);
            var full = preview.candidates(level, WALL, face, pinned);
            check(full.size() == 1 && full.getFirst().getYsize() == 4, "Missing 4x4");
            check(full.equals(preview.candidates(level, WALL, face, legacy)), "Legacy variant");
            check(full.equals(preview.candidates(level, WALL, face, plain)), "Generic 4x4");
            check(preview.candidates(level, WALL, face, ItemStack.EMPTY).isEmpty(), "Empty hand");

            BlockPos corner = WALL.relative(face.getCounterClockWise(), 2).above(2);
            place(level, corner, Blocks.AIR);
            check(preview.candidates(level, WALL, face, pinned).isEmpty(), "Missing support");
            check(preview.candidates(level, WALL, face, legacy).isEmpty(), "Legacy variant without support");
            place(level, corner, Blocks.STONE);
            BlockPos rim = corner.relative(face);
            place(level, rim, Blocks.STONE);
            check(preview.candidates(level, WALL, face, pinned).isEmpty(), "Blocked painting");
            place(level, rim, Blocks.AIR);

            var frame = new ItemFrame(level, rim, face);
            frame.setId(500000 + face.ordinal());
            level.addEntity(frame);
            check(preview.candidates(level, WALL, face, pinned).isEmpty(), "Frame overlap");
            frame.discard();
            check(full.equals(preview.candidates(level, WALL, face, pinned)), "Stale frame");
            var painting = new Painting(level, WALL.relative(face), face, pointer);
            painting.setId(600000 + face.ordinal());
            level.addEntity(painting);
            check(preview.candidates(level, WALL, face, plain).isEmpty(), "Painting overlap");
            painting.discard();
            check(full.equals(preview.candidates(level, WALL, face, pinned)), "Stale painting");

            // An L-shaped support admits both 1x2 and 2x1, with no larger rectangle.
            wall(level, face, 1, 1);
            place(level, WALL.above(), Blocks.STONE);
            place(level, WALL.relative(face.getCounterClockWise()), Blocks.STONE);
            List<AABB> tied = preview.candidates(level, WALL, face, plain);
            check(tied.size() == 2 && tied.stream().map(AABB::getYsize).distinct().count() == 2, "Equal-area tie");
            PreviewShapeTest.verify(face, full, tied);
            wall(level, face, 0, 0);
        }
        check(preview.candidates(level, WALL, Direction.UP, plain).isEmpty(), "Upward placement");
        check(preview.candidates(level, WALL, Direction.DOWN, pinned).isEmpty(), "Downward placement");
        check(level.getEntityCount() == before, "Preview spawned an entity");
        check(plain.getCount() == 1 && pinned.getCount() == 1
                && pinned.get(DataComponents.PAINTING_VARIANT) == pointer, "Preview changed the held item");
    }

    private static void verifySourceFooter(ItemStack pinned) {
        var config = PaintingTweaksConfig.get();
        boolean art = config.tooltipArt, source = config.tooltipMod, hold = config.tooltipHold;
        try {
            config.tooltipArt = true;
            config.tooltipMod = true;
            config.tooltipHold = false;
            Component name = pinned.getHoverName();
            var baseline = ArtMetadata.lines(pinned, List.of(name));
            check(baseline.size() > 1, "Missing painting details");
            var footer = baseline.getLast().copy();
            var combined = ArtMetadata.lines(pinned, List.of(name, footer));
            check(combined.equals(baseline) && combined.getLast() == footer, "Duplicate or replaced source footer");

            var lore = Component.literal(footer.getString());
            var withLore = ArtMetadata.lines(pinned, List.of(name, lore));
            check(withLore.size() == baseline.size() + 1 && withLore.getLast() == lore
                    && withLore.subList(0, baseline.size()).equals(baseline), "Plain lore hid the source");

            config.tooltipMod = false;
            check(ArtMetadata.lines(pinned, List.of(name, footer)).equals(baseline), "Other mod's source removed");
        } finally {
            config.tooltipArt = art;
            config.tooltipMod = source;
            config.tooltipHold = hold;
        }
    }

    private static void wall(ClientLevel level, Direction face, int width, int height) {
        for (int u = -2; u <= 2; u++) {
            for (int v = -2; v <= 2; v++) {
                boolean inside = u > width / 2 - width && u <= width / 2
                        && v > height / 2 - height && v <= height / 2;
                place(level, WALL.relative(face.getCounterClockWise(), u).above(v), inside ? Blocks.STONE : Blocks.AIR);
            }
        }
    }

    private static void place(ClientLevel level, BlockPos pos, Block block) {
        level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
