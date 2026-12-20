package kris.paintingtweaks;

import kris.paintingtweaks.client.ModMenuIntegration;
import kris.paintingtweaks.client.PaintingIdOverlay;
import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.entity.decoration.painting.PaintingVariants;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.nio.file.Path;

@SuppressWarnings("UnstableApiUsage")
public class PaintingGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        context.waitForScreen(TitleScreen.class);
        context.waitTicks(5);
        context.runOnClient(c -> verifySavedSettings());
        context.runOnClient(PaintingLightingTest::verify);
        if (FabricLoader.getInstance().isModLoaded("modmenu")) verifyMenu(context);

        TestWorldSave save;
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            save = world.getWorldSave();
            context.waitFor(c -> c.level != null && c.player != null);
            world.getServer().runOnServer(PaintingRotationTest::verify);
            verifyGallery(context, world);
        }
        try (TestSingleplayerContext world = save.open()) {
            context.waitFor(c -> c.level != null && c.player != null);
            world.getServer().runOnServer(PaintingRotationTest::verifyReopened);
        }
        try (TestSingleplayerContext fresh = context.worldBuilder().create()) {
            context.waitFor(c -> c.level != null && c.player != null);
            fresh.getServer().runOnServer(PaintingRotationTest::verifyFreshWorld);
        }
    }

    private static void verifySavedSettings() {
        var initial = PaintingTweaksConfig.get();
        if (!initial.smoothLighting || !initial.nonRepeatingPlacement || initial.showPaintingId) {
            throw new AssertionError("Unexpected defaults in the isolated config");
        }
        var changed = new PaintingTweaksConfig();
        changed.smoothLighting = false;
        changed.nonRepeatingPlacement = false;
        changed.showPaintingId = true;
        changed.save();
        PaintingTweaksConfig.load(FabricLoader.getInstance().getConfigDir());
        var loaded = PaintingTweaksConfig.get();
        if (loaded.smoothLighting || loaded.nonRepeatingPlacement || !loaded.showPaintingId) {
            throw new AssertionError("Config toggles did not survive saving");
        }
        initial.save();
        PaintingTweaksConfig.load(FabricLoader.getInstance().getConfigDir());
    }

    private static void verifyMenu(ClientGameTestContext context) {
        var parent = context.computeOnClient(c -> new TitleScreen());
        var screen = context.computeOnClient(c -> new ModMenuIntegration().getModConfigScreenFactory().create(parent));
        if ((screen != null) != FabricLoader.getInstance().isModLoaded("cloth-config")) {
            throw new AssertionError("Config screen availability does not match Cloth Config");
        }
        if (screen != null) {
            context.setScreen(() -> screen);
            context.getInput().setCursorPos(4, 4);
            context.waitTicks(5);
            context.takeScreenshot("settings");
            context.setScreen(() -> parent);
        }
    }

    private static void verifyGallery(ClientGameTestContext context, TestSingleplayerContext world) {
        var server = world.getServer();
        server.runCommand("fill -8 199 -6 7 206 5 minecraft:dark_oak_planks hollow");
        server.runCommand("fill -7 200 5 6 205 5 minecraft:spruce_planks");
        server.runCommand("fill -3 200 5 -3 205 5 minecraft:stripped_dark_oak_log");
        server.runCommand("fill 2 200 5 2 205 5 minecraft:stripped_dark_oak_log");
        server.runCommand("fill -7 205 5 6 205 5 minecraft:dark_oak_log[axis=x]");
        server.runCommand("fill -2 200 -2 1 200 2 minecraft:dark_oak_slab");
        server.runCommand("setblock 2 200 4 minecraft:polished_deepslate");
        server.runCommand("setblock 2 201 4 minecraft:lantern");
        server.runCommand("tp @a 0.0 200.5 0.0 0 0");
        server.runOnServer(s -> {
            var level = s.overworld();
            var registry = level.registryAccess().lookupOrThrow(Registries.PAINTING_VARIANT);
            var painting = new Painting(level, new BlockPos(0, 201, 4), Direction.NORTH,
                    registry.getOrThrow(PaintingVariants.POINTER));
            if (!level.addFreshEntity(painting)) throw new AssertionError("Could not hang the gallery painting");
        });
        context.runOnClient(c -> {
            c.options.ambientOcclusion().set(true);
            c.options.fov().set(55);
            PaintingTweaksConfig.get().smoothLighting = false;
        });
        context.getInput().pressKey(options -> options.keyToggleGui);
        context.waitFor(c -> c.gui.hud.isHidden() && c.player.getY() > 199);
        world.getConnection().waitForChunksRender();
        context.waitTicks(24);
        Path before = context.takeScreenshot(TestScreenshotOptions.of("lighting-before").withSize(1920, 1080));
        context.runOnClient(c -> PaintingTweaksConfig.get().smoothLighting = true);
        context.waitTicks(5);
        Path after = context.takeScreenshot(TestScreenshotOptions.of("lighting-after").withSize(1920, 1080));
        verifyRenderedLight(before, after);
        context.getInput().pressKey(options -> options.keyToggleGui);

        server.runCommand("tp @a 0.0 200.5 2.5 0 0");
        context.waitFor(c -> c.crosshairPickEntity instanceof Painting, 100);
        context.getInput().pressKey(options -> options.keyDebugOverlay);
        context.waitFor(c -> c.debugEntries.isOverlayVisible());
        context.runOnClient(c -> {
            if (PaintingIdOverlay.currentLine(c) != null) throw new AssertionError("Painting ID should default to off");
            PaintingTweaksConfig.get().showPaintingId = true;
            if (!"Painting ID: pointer".equals(PaintingIdOverlay.currentLine(c))) {
                throw new AssertionError("Wrong F3 painting ID");
            }
        });
        context.waitTicks(4);
        context.takeScreenshot("painting-id");
        context.getInput().pressKey(options -> options.keyDebugOverlay);
        context.waitFor(c -> PaintingIdOverlay.currentLine(c) == null);
        context.runOnClient(c -> PaintingTweaksConfig.get().showPaintingId = false);
    }

    // Verify the active rendering path, including mods that bypass the vanilla mesh builder.
    private static void verifyRenderedLight(Path before, Path after) {
        try {
            var original = ImageIO.read(before.toFile());
            var smoothed = ImageIO.read(after.toFile());
            int changed = 0;
            for (int x = 570; x < 1350; x += 4) {
                for (int y = 170; y < 950; y += 4) {
                    int a = (original.getRGB(x, y) >> 8) & 255;
                    int b = (smoothed.getRGB(x, y) >> 8) & 255;
                    if (Math.abs(a - b) >= 3) changed++;
                }
            }
            System.out.println("Changed painting light samples: " + changed);
            if (changed < 1500) throw new AssertionError("No visible painting lighting improvement");
        } catch (IOException e) {
            throw new AssertionError("Unable to compare gallery screenshots", e);
        }
    }
}
