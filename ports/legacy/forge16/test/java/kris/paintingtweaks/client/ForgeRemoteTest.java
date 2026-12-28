package kris.paintingtweaks.client;

import kris.paintingtweaks.ActionPacket;
import kris.paintingtweaks.MotiveAccess;
import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.apache.logging.log4j.LogManager;

import java.util.LinkedHashSet;
import java.util.Set;

// Opt-in companion for the disposable loopback server. Exercise placement, break,
// respawn and the brush over the network using the regular game interactions.
@Mod.EventBusSubscriber(modid = "krispaintingtweaks_test", value = Dist.CLIENT)
public final class ForgeRemoteTest {
    private static final int goal = Integer.getInteger("kpt.remoteCount", 0);
    private static final BlockPos wall = new BlockPos(0, 66, 3);
    private static final Set<String> seen = new LinkedHashSet<>();
    private static int ticks;
    private static String brushTarget;
    private static Stage stage = Stage.CONNECT;
    private enum Stage { CONNECT, INIT, PERMISSIONS, PLACE, CHECK, BRUSH, REMOVE }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (goal <= 0 || event.phase != TickEvent.Phase.END) return;
        var client = Minecraft.getInstance();
        if (++ticks > 1500) throw new AssertionError("Remote painting timeout: " + stage);
        if (stage == Stage.CONNECT && client.getOverlay() == null && client.screen != null) {
            int port = Integer.getInteger("kpt.loopbackPort", 0);
            if (port <= 0) throw new AssertionError("Missing local server port");
            client.options.pauseOnLostFocus = false;
            client.setScreen(new net.minecraft.client.gui.screens.ConnectScreen(
                    client.screen, client, "127.0.0.1", port));
            stage = Stage.INIT;
            return;
        }
        if (client.player == null || client.level == null || client.screen != null || ticks % 5 != 0) return;
        var address = client.getConnection().getConnection().getRemoteAddress();
        if (!(address instanceof java.net.InetSocketAddress remote) || !remote.getAddress().isLoopbackAddress()) {
            throw new AssertionError("Requires the isolated loopback server");
        }
        var player = client.player;
        var found = client.level.getEntitiesOfClass(Painting.class, new AABB(wall).inflate(2), e -> true);
        if (found.size() > 1) throw new AssertionError("Unexpected duplicate paintings");
        var game = client.gameMode;
        switch (stage) {
            case INIT -> {
                if (player.inventory.getItem(0).getItem() != Items.PAINTING
                        || player.inventory.getItem(1).getItem() != Items.FEATHER
                        || client.level.getBlockState(wall).getBlock() != Blocks.STONE) return;
                if (!ActionClient.available()) throw new AssertionError("Forge channel missing");
                PaintingTweaksConfig.get().brushCycling = true;
                player.inventory.selected = 1;
                ActionClient.send(new ActionPacket(ActionPacket.QUERY));
                stage = Stage.PERMISSIONS;
            }
            case PERMISSIONS -> {
                if (TweakKeys.brushEnabled(player)) stage = Stage.PLACE;
            }
            case PLACE -> {
                if (!found.isEmpty()) return;
                player.inventory.selected = 0;
                var hit = new BlockHitResult(new Vec3(0.5, 66.5, 3), Direction.NORTH, wall, false);
                game.useItemOn(player, client.level, InteractionHand.MAIN_HAND, hit);
                stage = Stage.CHECK;
            }
            case CHECK -> {
                if (found.isEmpty()) return;
                var painting = found.get(0);
                String design = MotiveAccess.current(painting).unwrapKey().get().location().toString();
                if (design.equals(brushTarget)) return;
                brushTarget = null;
                if (!seen.add(design)) throw new AssertionError("Repeated design " + design);
                LogManager.getLogger("krispaintingtweaks").info("Remote painting design {}", design);
                if (seen.size() == 1 && goal > 1) {
                    brushTarget = design;
                    player.inventory.selected = 1;
                    stage = Stage.BRUSH;
                } else {
                    game.attack(player, painting);
                    stage = Stage.REMOVE;
                }
            }
            case BRUSH -> {
                TweakKeys.before(player, ActionPacket.CYCLE);
                game.interact(player, found.get(0), InteractionHand.MAIN_HAND);
                stage = Stage.CHECK;
            }
            case REMOVE -> {
                if (!found.isEmpty()) return;
                if (seen.size() == goal) {
                    LogManager.getLogger("krispaintingtweaks").info("Remote painting checks passed");
                    client.stop();
                } else stage = Stage.PLACE;
            }
        }
    }
}
