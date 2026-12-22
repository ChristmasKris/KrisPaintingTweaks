package kris.paintingtweaks;

import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.decoration.GlowItemFrame;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.entity.decoration.painting.PaintingVariants;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.material.MapColor;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;

@SuppressWarnings("UnstableApiUsage")
public final class MapLightingGameTest implements FabricClientGameTest {
    // At 1920x1080 and 60 degrees FOV, the top left map is centered here.
    private static final int FIRST_X = 201, FIRST_Y = 254, TILE = 190;

    @Override
    public void runTest(ClientGameTestContext context) {
        context.waitForScreen(TitleScreen.class);
        context.runOnClient(c -> verifySavedSetting());
        record Settings(boolean smooth, boolean ao, int fov, double gamma, boolean hidden) {}
        try (var world = context.worldBuilder().create()) {
            context.waitFor(c -> c.level != null && c.player != null);
            var old = context.computeOnClient(c -> new Settings(PaintingTweaksConfig.get().smoothMapLighting,
                    c.options.ambientOcclusion().get(), c.options.fov().get(), c.options.gamma().get(), c.gui.hud.isHidden()));
            try {
                context.runOnClient(c -> {
                    c.options.ambientOcclusion().set(true);
                    c.options.fov().set(60);
                    c.options.gamma().set(0.5);
                    PaintingTweaksConfig.get().smoothMapLighting = false;
                });
                if (!old.hidden()) context.getInput().pressKey(o -> o.keyToggleGui);
                verifyMaps(context, world);
            } finally {
                context.runOnClient(c -> {
                    PaintingTweaksConfig.get().smoothMapLighting = old.smooth();
                    c.options.ambientOcclusion().set(old.ao());
                    c.options.fov().set(old.fov());
                    c.options.gamma().set(old.gamma());
                });
                if (!old.hidden()) context.getInput().pressKey(o -> o.keyToggleGui);
            }
        }
    }

    private static void verifySavedSetting() {
        var dir = FabricLoader.getInstance().getConfigDir();
        var initial = PaintingTweaksConfig.get();
        try {
            var changed = new PaintingTweaksConfig();
            changed.smoothMapLighting = false;
            changed.save();
            PaintingTweaksConfig.load(dir);
            var saved = PaintingTweaksConfig.get();
            if (saved.smoothMapLighting || !saved.smoothLighting) {
                throw new AssertionError("Map and painting lighting must save independently");
            }
        } finally {
            initial.save();
            PaintingTweaksConfig.load(dir);
        }
    }

    private static void verifyMaps(ClientGameTestContext context, TestSingleplayerContext world) {
        var server = world.getServer();
        // Straddle x=0 and y=200 so the wall crosses four light sections and a chunk boundary.
        server.runCommand("fill -10 195 -6 6 203 5 minecraft:dark_oak_planks hollow");
        server.runCommand("fill -9 196 5 5 202 5 minecraft:spruce_planks");
        server.runCommand("fill -2 196 5 -2 202 5 minecraft:stripped_dark_oak_log");
        server.runCommand("fill -9 201 4 5 201 5 minecraft:dark_oak_log[axis=x]");
        server.runCommand("fill -9 196 4 5 196 5 minecraft:dark_oak_log[axis=x]");
        server.runCommand("setblock -2 200 4 minecraft:lantern[hanging=true]");
        // The detector's height keeps the camera centered on the four rows.
        server.runCommand("fill -4 196 -1 0 196 1 minecraft:dark_oak_planks");
        server.runCommand("fill -3 197 -1 -1 197 1 minecraft:daylight_detector");
        server.runCommand("tp @a -1.5 197.375 0.0 0 0");
        context.waitFor(c -> c.gui.hud.isHidden() && Math.abs(c.player.getY() - 197.375) < 0.01);
        world.getConnection().waitForChunksRender();
        var neighbors = new ArrayList<ItemFrame>();
        server.runOnServer(s -> {
            var level = s.overworld();
            var registry = level.registryAccess().lookupOrThrow(Registries.PAINTING_VARIANT);
            level.addFreshEntity(new Painting(level, new BlockPos(-4, 198, 4), Direction.NORTH,
                    registry.getOrThrow(PaintingVariants.UNPACKED)));
            for (int x = -1; x <= 2; x++) {
                for (int y = 197; y <= 200; y++) {
                    var frame = hangMap(level, x, y, false);
                    if (x != -1 || y != 197) neighbors.add(frame);
                }
            }
        });
        context.waitTicks(55);
        var before = capture(context, "maps-before");
        context.runOnClient(c -> PaintingTweaksConfig.get().smoothMapLighting = true);
        context.waitTicks(8);
        var after = capture(context, "maps-after");
        verifyWall(before, false);
        verifyWall(after, true);

        // With the room dark, no corner may retain the previous view's lantern light.
        server.runCommand("setblock -2 200 4 minecraft:air");
        context.waitTicks(20);
        var dark = capture(context, "maps-dark");
        int shade = green(dark, FIRST_X, FIRST_Y);
        if (green(after, FIRST_X + 3 * TILE, FIRST_Y) - shade < 40) {
            throw new AssertionError("Map lighting did not respond to lantern removal");
        }
        for (int col = 0; col < 4; col++) {
            for (int row = 0; row < 4; row++) {
                assertFlat(dark, FIRST_X + col * TILE, FIRST_Y + row * TILE, shade);
            }
        }
        server.runCommand("setblock -2 200 4 minecraft:lantern[hanging=true]");
        context.waitTicks(20);
        verifyWall(capture(context, "maps-relit"), true);
        context.runOnClient(c -> c.options.ambientOcclusion().set(false));
        world.getConnection().waitForChunksRender();
        context.waitTicks(8);
        verifyWall(capture(context, "maps-no-ao"), false);

        // The remaining bottom-right map must stop borrowing light from removed neighbors.
        context.runOnClient(c -> c.options.ambientOcclusion().set(true));
        server.runOnServer(s -> {
            neighbors.forEach(ItemFrame::discard);
            for (int x = 1; x <= 2; x++) {
                for (int y = 199; y <= 200; y++) hangMap(s.overworld(), x, y, true);
            }
        });
        world.getConnection().waitForChunksRender();
        context.waitTicks(55);
        var controls = capture(context, "maps-controls");
        int isolated = green(controls, FIRST_X + 3 * TILE, FIRST_Y + 3 * TILE);
        if (isolated < 70 || isolated > 190) throw new AssertionError("Isolated map missing or fullbright");
        assertFlat(controls, FIRST_X + 3 * TILE, FIRST_Y + 3 * TILE, isolated);
        int glow = green(controls, FIRST_X, FIRST_Y);
        if (glow < 200) throw new AssertionError("Glow map lost its brightness");
        for (int x = 0; x < 2; x++) {
            for (int y = 0; y < 2; y++) assertFlat(controls, FIRST_X + x * TILE, FIRST_Y + y * TILE, glow);
        }
    }

    private static ItemFrame hangMap(ServerLevel level, int x, int y, boolean glow) {
        var pos = new BlockPos(x, y, 4);
        ItemFrame frame = glow ? new GlowItemFrame(level, pos, Direction.NORTH) : new ItemFrame(level, pos, Direction.NORTH);
        var stack = MapItem.create(level, 128 * x, 128 * y, (byte) 0, false, false);
        var map = MapItem.getSavedData(stack, level);
        byte color = MapColor.QUARTZ.getPackedId(MapColor.Brightness.NORMAL);
        for (int u = 0; u < 128; u++) {
            for (int v = 0; v < 128; v++) map.setColor(u, v, color);
        }
        frame.setItem(stack, false);
        frame.setRotation((x + 2 * y) % 4);
        if (!level.addFreshEntity(frame)) throw new AssertionError("Could not place map at " + pos);
        return frame;
    }

    private static BufferedImage capture(ClientGameTestContext context, String name) {
        var path = context.takeScreenshot(TestScreenshotOptions.of(name).withSize(1920, 1080));
        try {
            return ImageIO.read(path.toFile());
        } catch (IOException e) {
            throw new AssertionError("Cannot read " + path, e);
        }
    }

    // Lantern brightness varies between ticks. Compare positions within each shot.
    private static void verifyWall(BufferedImage image, boolean smooth) {
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 4; col++) {
                int x = FIRST_X + col * TILE, y = FIRST_Y + row * TILE;
                if (smooth) {
                    if (green(image, x + 65, y - 65) - green(image, x - 65, y + 65) < 4) {
                        throw new AssertionError("Map gradient missing or rotated at " + col + ", " + row);
                    }
                } else {
                    assertFlat(image, x, y, green(image, x, y));
                }
                if (col < 3) checkSeam(image, x + TILE / 2, y, 6, 0, smooth);
                if (row < 3) checkSeam(image, x, y + TILE / 2, 0, 6, smooth);
            }
        }
    }

    private static void checkSeam(BufferedImage image, int x, int y, int dx, int dy, boolean smooth) {
        int step = Math.abs(green(image, x + dx, y + dy) - green(image, x - dx, y - dy));
        if (smooth ? step > 5 : step < 7) {
            throw new AssertionError("Unexpected light step " + step + " at " + x + ", " + y);
        }
    }

    private static void assertFlat(BufferedImage image, int x, int y, int expected) {
        for (int dx = -65; dx <= 65; dx += 65) {
            for (int dy = -65; dy <= 65; dy += 65) {
                if (Math.abs(green(image, x + dx, y + dy) - expected) > 2) {
                    throw new AssertionError("Expected a uniformly lit map at " + x + ", " + y);
                }
            }
        }
    }

    private static int green(BufferedImage image, int x, int y) {
        return (image.getRGB(x, y) >>> 8) & 255;
    }
}
