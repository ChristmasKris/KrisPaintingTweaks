package kris.paintingtweaks;

import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;

import java.util.UUID;

public final class PaintingServerTest {
    @GameTest
    public void independentPaintingCycles(GameTestHelper helper) {
        var level = helper.getLevel();
        var owner = FakePlayer.get(level, new GameProfile(UUID.randomUUID(), "PainterOne"));
        var guest = FakePlayer.get(level, new GameProfile(UUID.randomUUID(), "PainterTwo"));
        var wall = helper.absolutePos(new BlockPos(4, 3, 4));
        try {
            new PaintingRotationTest(wall).verifyPlayers(owner, guest);
            ActionTest.verify(FakePlayer.get(level, new GameProfile(UUID.randomUUID(), "ActionsOne")),
                    FakePlayer.get(level, new GameProfile(UUID.randomUUID(), "ActionsTwo")), wall);
        } catch (AssertionError failure) {
            helper.fail(Component.literal(failure.getMessage()));
            return;
        }
        helper.succeed();
    }
}
