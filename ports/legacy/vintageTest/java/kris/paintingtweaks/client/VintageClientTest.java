package kris.paintingtweaks.client;

import kris.paintingtweaks.ActionPacket;
import kris.paintingtweaks.PaintingItems;
import kris.paintingtweaks.PaintingRotation;
import kris.paintingtweaks.PlayerActions;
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
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.DataPackConfig;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldGenSettings;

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
                    check("minecraft:feather".equals(PaintingTweaksConfig.get().brushItem), "Default feather");
                    client.setScreen(SettingsScreen.create(client.screen));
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

    private static ItemStack exercise(MinecraftServer server) {
        var player = server.getPlayerList().getPlayers().get(0);
        var level = server.overworld();
        var anchor = player.blockPosition().above(6);
        level.setBlockAndUpdate(anchor.south(), Blocks.STONE.defaultBlockState());
        var painting = new Painting(level, anchor, Direction.NORTH);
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
