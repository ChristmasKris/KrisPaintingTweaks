package kris.paintingtweaks.client;

import com.mojang.blaze3d.platform.InputConstants;
import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.entity.decoration.painting.PaintingVariants;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.util.List;

// Use the real keybindings, client/server packets and vanilla interactions.
public final class DecorationClientTest implements FabricClientGameTest {
    private static final BlockPos WALL = new BlockPos(8, 201, 4);
    private static final int CYCLE = InputConstants.KEY_F16;
    private static final int KEEP = InputConstants.KEY_F17;
    private static final int REPEAT = InputConstants.KEY_F18;

    @Override
    public void runTest(ClientGameTestContext context) {
        context.waitForScreen(TitleScreen.class);
        context.runOnClient(c -> {
            c.options.hideGui = false;
            c.options.fov().set(68);
        });
        try (var world = context.worldBuilder().create()) {
            context.waitFor(c -> c.player != null && c.level != null);
            var server = world.getServer();
            server.runCommand("gamemode survival @a");
            server.runCommand("fill 2 199 -5 14 199 7 minecraft:smooth_stone");
            server.runCommand("setblock 8 201 4 minecraft:stone");
            server.runCommand("tp @a 8.5 200 1.5 0 0");
            context.waitFor(c -> c.player.getY() == 200 && c.hitResult instanceof BlockHitResult h
                    && h.getBlockPos().equals(WALL));
            context.runOnClient(c -> {
                var cfg = PaintingTweaksConfig.get();
                cfg.cyclePaintings = cfg.preservePainting = cfg.repeatPainting = true;
                cfg.showPaintingDimensions = cfg.showFramedMapInfo = true;
                TweakKeys.saved();
            });
            context.waitTicks(15);
            givePainting(world, false);
            context.waitFor(c -> c.player.getMainHandItem().is(Items.PAINTING));
            preview(context, world);
            context.getInput().pressKey(o -> o.keyUse);
            context.waitFor(c -> c.crosshairPickEntity instanceof Painting);
            cycle(context, world, true);
            bind(context, false);
            cycle(context, world, false);
            bind(context, true);
            brush(context, world);
            information(context, world);
            protectMap(context, world);
        }
    }

    private static void givePainting(TestSingleplayerContext world, boolean fixed) {
        world.getServer().runOnServer(s -> {
            var stack = new ItemStack(Items.PAINTING);
            if (fixed) stack.set(DataComponents.PAINTING_VARIANT,
                    s.overworld().registryAccess().lookupOrThrow(Registries.PAINTING_VARIANT)
                            .getOrThrow(PaintingVariants.POINTER));
            s.getPlayerList().getPlayers().getFirst().setItemInHand(InteractionHand.MAIN_HAND, stack);
        });
    }

    private static void preview(ClientGameTestContext context, TestSingleplayerContext world) {
        context.runOnClient(c -> {
            var cfg = PaintingTweaksConfig.get();
            cfg.placementPreview = true;
            cfg.previewLineWidth = 6;
            cfg.previewColor = 0x00FF35;
            cfg.previewInvalidColor = 0xFF0011;
            cfg.previewOpacity = 100;
            cfg.previewFill = 20;
        });
        int green = count(context, "1x1", true);
        context.runOnClient(c -> check("1\u00d71".equals(((PlacementPreview.LabelSource) c.levelRenderer)
                .krispaintingtweaks$previewLabel()), "Missing size label"));
        givePainting(world, true);
        context.waitFor(c -> c.player.getMainHandItem().has(DataComponents.PAINTING_VARIANT));
        int red = count(context, "blocked", false);
        context.runOnClient(c -> PaintingTweaksConfig.get().preview3D = false);
        int flat = count(context, "blocked-flat", false);
        context.runOnClient(c -> PaintingTweaksConfig.get().placementPreview = false);
        int off = count(context, "disabled", false);
        check(green > 2500 && red > off + 2500 && flat > off + 2500, "Missing green or red outline");
        check(red != flat, "Missing preview depth");
        givePainting(world, false);
        context.waitFor(c -> !c.player.getMainHandItem().has(DataComponents.PAINTING_VARIANT));
    }

    private static int count(ClientGameTestContext context, String name, boolean green) {
        context.waitTicks(6);
        var path = context.takeScreenshot(TestScreenshotOptions.of("preview-" + name).withSize(1152, 768));
        try {
            var image = ImageIO.read(path.toFile());
            int count = 0;
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int rgb = image.getRGB(x, y);
                    int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
                    if (green ? g > Math.max(r, b) + 80 : r > Math.max(g, b) + 80) count++;
                }
            }
            System.out.println("Preview " + name + " pixels: " + count);
            return count;
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    private static void bind(ClientGameTestContext context, boolean reset) {
        context.runOnClient(c -> {
            int found = 0;
            for (var key : c.options.keyMappings) {
                if (key.getName().startsWith("key.krispaintingtweaks.")) found++;
            }
            check(found == TweakKeys.Binding.values().length, "Missing keybindings");
            var actions = List.of(TweakKeys.Binding.CYCLE_PAINTING, TweakKeys.Binding.KEEP_PAINTING,
                    TweakKeys.Binding.REPEAT_PAINTING);
            for (int i = 0; i < actions.size(); i++) {
                actions.get(i).rebind(reset ? InputConstants.UNKNOWN : InputConstants.Type.KEYSYM.getOrCreate(CYCLE + i));
            }
            TweakKeys.saved();
        });
        context.waitTicks(9);
    }

    private static void trigger(ClientGameTestContext context, boolean sneak, int key) {
        var input = context.getInput();
        if (sneak) input.holdKey(o -> o.keyShift);
        else input.holdKey(key);
        context.waitTicks(5);
        if (key == KEEP) input.pressKey(o -> o.keyAttack);
        else input.pressKey(o -> o.keyUse);
        context.waitTicks(4);
        if (sneak) input.releaseKey(o -> o.keyShift);
        else input.releaseKey(key);
        context.waitTicks(6);
    }

    private static String variant(Minecraft client) {
        return ((Painting) client.crosshairPickEntity).getVariant().getRegisteredName();
    }

    private static void cycle(ClientGameTestContext context, TestSingleplayerContext world, boolean sneak) {
        context.waitFor(c -> c.player.getMainHandItem().isEmpty() && c.crosshairPickEntity instanceof Painting);
        var before = context.computeOnClient(DecorationClientTest::variant);
        int id = context.computeOnClient(c -> c.crosshairPickEntity.getId());
        trigger(context, sneak, CYCLE);
        context.waitFor(c -> c.crosshairPickEntity instanceof Painting && !before.equals(variant(c)), 60);
        String after = context.computeOnClient(DecorationClientTest::variant);
        check(id == context.computeOnClient(c -> c.crosshairPickEntity.getId()), "Replaced entity");
        trigger(context, sneak, KEEP);
        context.waitFor(c -> c.crosshairPickEntity == null);
        world.getServer().runOnServer(s -> {
            var drops = s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(4, 199, -2, 13, 205, 7));
            check(drops.size() == 1, "Unexpected drop count");
            var drop = drops.getFirst();
            var variant = drop.getItem().get(DataComponents.PAINTING_VARIANT);
            check(variant != null && after.equals(variant.getRegisteredName()), "Lost painting variant");
            drop.discard();
        });
        givePainting(world, false);
        context.waitFor(c -> c.player.getMainHandItem().is(Items.PAINTING));
        trigger(context, sneak, REPEAT);
        context.waitFor(c -> c.crosshairPickEntity instanceof Painting);
        check(after.equals(context.computeOnClient(DecorationClientTest::variant)), "Wrong repeated painting");
        System.out.println("Verified cycle, preserve and repeat with " + (sneak ? "sneak" : "custom keys"));
    }

    private static void brush(ClientGameTestContext context, TestSingleplayerContext world) {
        context.runOnClient(c -> {
            var cfg = PaintingTweaksConfig.get();
            cfg.cyclePaintings = false;
            cfg.brushCycling = cfg.brushDurability = cfg.brushParticles = true;
            cfg.brushItem = "minecraft:brush";
            cfg.paintingProtection = 1;
            cfg.confirmMillis = 5000;
            TweakKeys.saved();
        });
        world.getServer().runOnServer(s -> s.getPlayerList().getPlayers().getFirst()
                .setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BRUSH)));
        context.waitFor(c -> TweakKeys.brushEnabled(c.player), 100);
        String before = context.computeOnClient(DecorationClientTest::variant);
        var input = context.getInput();
        input.holdKey(o -> o.keyUse);
        context.waitTicks(16);
        input.releaseKey(o -> o.keyUse);
        context.waitTicks(6);
        context.runOnClient(c -> {
            check(!before.equals(variant(c)), "Brush failed to cycle independently");
            check(c.player.getMainHandItem().getDamageValue() == 1, "Holding brush fired more than once");
        });
        input.pressKey(o -> o.keyAttack);
        context.waitTicks(6);
        context.runOnClient(c -> {
            check(c.crosshairPickEntity instanceof Painting, "Unconfirmed attack broke painting");
        });
        int id = context.computeOnClient(c -> c.crosshairPickEntity.getId());
        String selected = context.computeOnClient(DecorationClientTest::variant);
        world.getServer().runOnServer(s -> {
            var level = s.overworld();
            var painting = (Painting) level.getEntity(id);
            var key = painting.getVariant().is(PaintingVariants.KEBAB) ? PaintingVariants.AZTEC : PaintingVariants.KEBAB;
            painting.setComponent(DataComponents.PAINTING_VARIANT,
                    level.registryAccess().lookupOrThrow(Registries.PAINTING_VARIANT).getOrThrow(key));
        });
        context.waitFor(c -> c.crosshairPickEntity instanceof Painting p && p.getId() == id && !selected.equals(variant(c)), 60);
        input.pressKey(o -> o.keyAttack);
        context.waitTicks(6);
        context.runOnClient(c -> {
            check(c.crosshairPickEntity instanceof Painting, "Changed artwork inherited attack confirmation");
            var cfg = PaintingTweaksConfig.get();
            cfg.paintingProtection = 0;
            cfg.brushCycling = cfg.brushDurability = cfg.brushParticles = false;
            TweakKeys.saved();
        });
        world.getServer().runOnServer(s -> s.getPlayerList().getPlayers().getFirst()
                .setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));
        context.waitFor(c -> c.player.getMainHandItem().isEmpty());
        System.out.println("Verified brush cycling, held use, durability and painting protection");
    }

    private static void replaceMap(ClientGameTestContext context, TestSingleplayerContext world) {
        int id = context.computeOnClient(c -> c.crosshairPickEntity.getId());
        var previous = context.computeOnClient(c -> ((ItemFrame) c.crosshairPickEntity).getItem().get(DataComponents.MAP_ID));
        check(previous != null, "Expected a filled map");
        world.getServer().runOnServer(s -> {
            var level = s.overworld();
            var frame = (ItemFrame) level.getEntity(id);
            frame.setItem(MapItem.create(level, 0, 0, (byte) 2, false, false), false);
        });
        context.waitFor(c -> c.crosshairPickEntity instanceof ItemFrame f && f.getId() == id
                && f.getItem().is(Items.FILLED_MAP) && !previous.equals(f.getItem().get(DataComponents.MAP_ID)), 60);
    }

    private static void protectMap(ClientGameTestContext context, TestSingleplayerContext world) {
        context.runOnClient(c -> {
            var cfg = PaintingTweaksConfig.get();
            cfg.mapRemovalProtection = cfg.mapRotationProtection = 1;
            cfg.confirmMillis = 5000;
        });
        var input = context.getInput();
        input.holdKey(o -> o.keyUse);
        context.waitTicks(16);
        input.releaseKey(o -> o.keyUse);
        input.pressKey(o -> o.keyAttack);
        context.waitTicks(5);
        input.pressKey(o -> o.keyUse);
        context.waitTicks(5);
        context.runOnClient(c -> check(c.crosshairPickEntity instanceof ItemFrame f
                && f.getRotation() == 5 && f.getItem().is(Items.FILLED_MAP), "Use and attack shared confirmation"));
        replaceMap(context, world);
        input.pressKey(o -> o.keyUse);
        context.waitTicks(5);
        context.runOnClient(c -> check(c.crosshairPickEntity instanceof ItemFrame f
                && f.getRotation() == 5, "Changed map inherited rotation confirmation"));
        input.holdKey(o -> o.keyUse);
        context.waitTicks(16);
        input.releaseKey(o -> o.keyUse);
        context.runOnClient(c -> check(c.crosshairPickEntity instanceof ItemFrame f
                && f.getRotation() == 6, "Confirmed held use should rotate once"));
        input.pressKey(o -> o.keyAttack);
        context.waitTicks(5);
        replaceMap(context, world);
        input.pressKey(o -> o.keyAttack);
        context.waitTicks(5);
        context.runOnClient(c -> check(c.crosshairPickEntity instanceof ItemFrame f
                && f.getItem().is(Items.FILLED_MAP), "Changed map inherited removal confirmation"));
        input.pressKey(o -> o.keyAttack);
        context.waitFor(c -> c.crosshairPickEntity instanceof ItemFrame f && f.getItem().isEmpty(), 60);
        System.out.println("Verified map protection and distinct clicks for rotation and removal");
    }

    private static void information(ClientGameTestContext context, TestSingleplayerContext world) {
        context.getInput().pressKey(options -> options.keyDebugOverlay);
        context.waitFor(c -> c.debugEntries.isOverlayVisible());
        context.runOnClient(c -> {
            check(PaintingIdOverlay.currentLines(c).equals(List.of("Painting size: 1 x 1")), "Painting dimensions");
            c.player.setReducedDebugInfo(true);
            check(PaintingIdOverlay.currentLines(c).isEmpty(), "Reduced F3 exposed dimensions");
            c.player.setReducedDebugInfo(false);
        });
        world.getServer().runOnServer(s -> {
            var level = s.overworld();
            level.getEntitiesOfClass(Painting.class, new AABB(4, 199, -2, 13, 205, 7)).forEach(Painting::discard);
            var frame = new ItemFrame(level, WALL.north(), Direction.NORTH);
            frame.setItem(MapItem.create(level, 0, 0, (byte) 2, false, false), false);
            frame.setRotation(5);
            check(level.addFreshEntity(frame), "Map frame spawn");
        });
        context.waitFor(c -> c.crosshairPickEntity instanceof ItemFrame f && f.getRotation() == 5
                && MapItem.getSavedData(f.getItem(), c.level) != null, 180);
        context.runOnClient(c -> {
            var lines = PaintingIdOverlay.currentLines(c);
            check(lines.size() == 4 && lines.getFirst().startsWith("Map ID: ") &&
                    lines.subList(1, 4).equals(List.of("Map rotation: 90\u00b0",
                            "Map scale: 1:4 (512 x 512)", "Map locked: no")), "Missing map information " + lines);
            c.player.setReducedDebugInfo(true);
            check(PaintingIdOverlay.currentLines(c).isEmpty(), "Reduced F3 exposed map information");
            c.player.setReducedDebugInfo(false);
        });
        context.getInput().pressKey(options -> options.keyDebugOverlay);
        System.out.println("Verified painting dimensions and framed map information");
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
