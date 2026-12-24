package kris.paintingtweaks;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.UUID;

@EventBusSubscriber(modid = PaintingTweaks.MOD_ID)
public final class DecorationTest {
    private static final Identifier ID = Identifier.fromNamespaceAndPath(PaintingTweaks.MOD_ID, "actions");

    @SubscribeEvent
    public static void registerFunction(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, ID, () -> DecorationTest::verify);
    }

    @SubscribeEvent
    public static void registerTest(RegisterGameTestsEvent event) {
        var data = new TestData<>(event.registerEnvironment(ID), Identifier.withDefaultNamespace("empty"), 20, 1, true);
        event.registerTest(ID, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, ID), data));
    }

    private static void verify(GameTestHelper helper) {
        var level = helper.getLevel();
        var first = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "DecoratorOne"));
        var second = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "DecoratorTwo"));
        try {
            ActionTest.verify(first, second, helper.absolutePos(BlockPos.ZERO).south());
        } catch (AssertionError failure) {
            helper.fail(failure.getMessage());
            return;
        }
        helper.succeed();
    }
}
