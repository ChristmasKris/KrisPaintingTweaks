package kris.paintingtweaks;

import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;

import java.util.UUID;

public final class DecorationTest {
    @GameTest
    public void decorationActions(GameTestHelper helper) {
        var level = helper.getLevel();
        var first = FakePlayer.get(level, new GameProfile(UUID.randomUUID(), "DecoratorOne"));
        var second = FakePlayer.get(level, new GameProfile(UUID.randomUUID(), "DecoratorTwo"));
        try {
            ActionTest.verify(first, second, helper.absolutePos(new BlockPos(4, 3, 4)));
        } catch (AssertionError failure) {
            helper.fail(failure.getMessage());
            return;
        }
        helper.succeed();
    }
}
