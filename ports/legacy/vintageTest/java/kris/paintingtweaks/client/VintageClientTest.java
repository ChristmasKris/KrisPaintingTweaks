package kris.paintingtweaks.client;

import kris.paintingtweaks.ActionPacket;
import kris.paintingtweaks.PaintingItems;
import kris.paintingtweaks.PaintingRotation;
import kris.paintingtweaks.PlayerActions;
import kris.paintingtweaks.VintageRotationTest;
import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.DataPackConfig;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldGenSettings;
import net.minecraft.world.phys.EntityHitResult;

import java.util.Properties;
import java.util.concurrent.CompletableFuture;

public final class VintageClientTest implements ClientModInitializer {
    private enum Stage { MENU, WORLD, TOOLTIP, INVENTORY }
    private Stage stage = Stage.MENU;
    private CompletableFuture<ItemStack> preserved;
    private int ticks;

    @Override public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private static void check(boolean condition, String reason) {
        if (!condition) throw new AssertionError(reason);
    }

    private void tick(Minecraft client) {
        switch (stage) {
            case MENU -> {
                if (client.getOverlay() != null || client.screen == null) return;
                if (++ticks > 400) throw new AssertionError("Timed out loading painting assets");
                if (ticks == 1) {
                    client.options.pauseOnLostFocus = false;
                    check("minecraft:feather".equals(PaintingTweaksConfig.get().brushItem), "Default feather");
                    if (!Boolean.getBoolean("kpt.noMenu")) {
                        var settings = new ModMenuIntegration().getModConfigScreenFactory().create(client.screen);
                        check(settings != null, "Mod Menu did not find Cloth Config");
                        client.setScreen(settings);
                    }
                    checkLighting();
                }
                var asset = new ResourceLocation("minecraft", "pointer");
                var a = ArtCache.get(asset, 16);
                var b = ArtCache.get(asset, 128);
                if (a == null || b == null || ticks < 15) return;
                check(!a.equals(b), "Distinct thumbnail resolutions");
                ArtCache.clear();
                stage = Stage.WORLD;
                var registries = RegistryAccess.builtin();
                var props = new Properties();
                props.setProperty("level-type", "flat");
                props.setProperty("generator-settings", "{\"structures\":{},\"layers\":[{\"block\":\"minecraft:stone\",\"height\":4}],\"biome\":\"minecraft:plains\"}");
                var settings = new LevelSettings("Painting test", GameType.CREATIVE, false,
                        Difficulty.PEACEFUL, true, new GameRules(), DataPackConfig.DEFAULT);
                client.createLevel("KPT-" + System.currentTimeMillis(), settings, registries,
                        WorldGenSettings.create(registries, props));
            }
            case WORLD -> {
                if (client.player == null || client.level == null || client.screen != null) return;
                if (!client.level.hasChunkAt(client.player.blockPosition())) return;
                checkClient(client);
                VintageRenderTest.verify(client);
                var server = client.getSingleplayerServer();
                preserved = CompletableFuture.supplyAsync(() -> exercise(server), server);
                stage = Stage.TOOLTIP;
            }
            case TOOLTIP -> {
                if (!preserved.isDone()) return;
                var item = preserved.join();
                check(ArtMetadata.from(item) != null, "Preserved painting metadata");
                var config = PaintingTweaksConfig.get();
                config.inventoryArt = true;
                config.tooltipArt = true;
                if (ArtMetadata.tooltip(item) == null) return;
                client.setScreen(new InventoryScreen(client.player));
                stage = Stage.INVENTORY;
                ticks = 0;
            }
            case INVENTORY -> {
                if (++ticks < 25) return;
                org.apache.logging.log4j.LogManager.getLogger("krispaintingtweaks").info("Integrated painting checks passed");
                client.stop();
            }
        }
    }

    private static void checkLighting() {
        var config = PaintingTweaksConfig.get();
        int[] lights = {0, 0xF00000, 0xF0, 0xF000F0};
        check(PaintingLighting.frontLight(0, 0, 2, 2, lights, 0) == 0x780078, "Painting center");
        check(PaintingLighting.frontLight(0, 0, 1, 2, lights, 0) == 0x780000, "Painting strip");
        config.smoothLighting = false;
        check(PaintingLighting.frontLight(0, 0, 2, 2, lights, 77) == 77, "Vanilla lighting");
        config.smoothLighting = true;

        int[] wall = {-1, -1, -1, -1, 0, -1, -1, -1, -1};
        check(MapLighting.fromGrid(wall, 0) == null, "Isolated map");
        wall[5] = 0xF000F0;
        var pair = MapLighting.fromGrid(wall, 0);
        check(pair.bottomLeft() == 0 && pair.topRight() == 0x780078, "Map edge");
        var rotated = MapLighting.fromGrid(wall, 1);
        check(rotated.bottomRight() == 0 && rotated.topRight() == 0x780078, "Rotated map");
    }

    private static void checkClient(Minecraft client) {
        var config = PaintingTweaksConfig.get();
        var anchor = client.player.blockPosition().above(6);
        var wall = anchor.south();
        client.level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
        var sizes = new PreviewSizes();
        var shapes = sizes.prepare(net.minecraft.core.Registry.MOTIVE, client.level, wall, Direction.NORTH);
        check(shapes.size() > 1 && shapes.stream().filter(s -> sizes.canFit(s.value())).count() == 1,
                "Preview on a single block");
        var painting = new Painting(client.level, anchor, Direction.NORTH);
        var previous = client.hitResult;
        client.hitResult = new EntityHitResult(painting);
        check(PaintingIdOverlay.currentLines(client).isEmpty(), "Painting details off by default");
        config.showPaintingId = config.showPaintingDimensions = true;
        var text = PaintingIdOverlay.currentLines(client);
        check(text.size() == 2 && text.get(1).endsWith("1 x 1"), "Painting F3");
        config.paintingProtection = 1;
        check(InteractionGuard.prevent(client, false, false), "Block the first hit");
        check(!InteractionGuard.prevent(client, false, false), "Allow the second hit");
        var frame = new ItemFrame(client.level, anchor, Direction.NORTH);
        var map = new ItemStack(Items.FILLED_MAP);
        map.getOrCreateTag().putInt("map", 42);
        frame.setItem(map);
        frame.setRotation(1);
        client.hitResult = new EntityHitResult(frame);
        config.showFramedMapInfo = true;
        text = PaintingIdOverlay.currentLines(client);
        check(text.contains("Map ID: 42") && text.contains("Map rotation: 90\u00b0"), "Map F3");
        config.mapRotationProtection = 1;
        check(InteractionGuard.prevent(client, true, false), "Block first rotation");
        check(InteractionGuard.prevent(client, true, true), "Held use does not confirm");
        check(!InteractionGuard.prevent(client, true, false), "Second click confirms");
        config.paintingProtection = config.mapRotationProtection = 0;
        config.showFramedMapInfo = config.showPaintingId = config.showPaintingDimensions = false;
        client.hitResult = previous;
    }

    private static ItemStack exercise(MinecraftServer server) {
        var player = server.getPlayerList().getPlayers().get(0);
        var level = server.overworld();
        var anchor = player.blockPosition().above(6);
        level.setBlockAndUpdate(anchor.south(), Blocks.STONE.defaultBlockState());
        var painting = new Painting(level, anchor, Direction.NORTH);
        VintageRotationTest.verify(level, anchor);
        check(painting.survives(), "Painting anchor");
        check(PaintingRotation.onPlacement(player, painting, () -> level.addFreshEntity(painting)), "Placement");
        var config = PaintingTweaksConfig.get();
        config.brushCycling = true;
        config.brushParticles = true;
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FEATHER));
        PlayerActions.receive(player, new ActionPacket(ActionPacket.BRUSH));
        var before = painting.motive;
        check(PaintingRotation.cycle(player, painting), "Feather interaction");
        check(before != painting.motive, "New design");
        var item = PaintingItems.preserved(painting);
        check(PaintingItems.explicit(item) && PaintingItems.tag(item).contains("Motive"), "Preserved motive");
        player.setItemInHand(InteractionHand.MAIN_HAND, item);
        return item;
    }
}
