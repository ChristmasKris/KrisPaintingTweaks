package kris.paintingtweaks;

import com.mojang.authlib.GameProfile;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import org.slf4j.LoggerFactory;

import java.util.UUID;

public final class PaintingServerTest implements DedicatedServerModInitializer {
    @Override
    public void onInitializeServer() {
        if (!Boolean.getBoolean("krispaintingtweaks.dedicatedTest")) return;
        var wall = new BlockPos(8, 120, 8);
        // A dedicated server with no connected clients starts with zero ticking chunks.
        ServerLifecycleEvents.SERVER_STARTED.register(server -> server.overworld().setChunkForced(0, 0, true));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            var level = server.overworld();
            if (!level.isPositionEntityTicking(wall) && server.getTickCount() < 200) return;
            try {
                if (!server.isDedicatedServer()) throw new AssertionError("Expected a dedicated server");
                if (!level.isPositionEntityTicking(wall)) throw new AssertionError("Gallery chunk timed out");
                var first = FakePlayer.get(level, new GameProfile(UUID.randomUUID(), "PainterOne"));
                var second = FakePlayer.get(level, new GameProfile(UUID.randomUUID(), "PainterTwo"));
                new PaintingRotationTest(wall).verifyPlayers(first, second);
                LoggerFactory.getLogger("krispaintingtweaks-test").info("Dedicated server painting tests passed");
            } finally {
                level.setChunkForced(0, 0, false);
                server.halt(false);
            }
        });
    }

    @GameTest
    public void independentPaintingCycles(GameTestHelper helper) {
        var level = helper.getLevel();
        var first = FakePlayer.get(level, new GameProfile(UUID.randomUUID(), "PainterOne"));
        var second = FakePlayer.get(level, new GameProfile(UUID.randomUUID(), "PainterTwo"));
        // Keep the 4x4 wall and its hanging paintings inside Fabric's empty 8x8x8 structure.
        var wall = helper.absolutePos(new BlockPos(4, 3, 4));
        try {
            new PaintingRotationTest(wall).verifyPlayers(first, second);
        } catch (AssertionError failure) {
            helper.fail(failure.getMessage());
            return;
        }
        helper.succeed();
    }
}
