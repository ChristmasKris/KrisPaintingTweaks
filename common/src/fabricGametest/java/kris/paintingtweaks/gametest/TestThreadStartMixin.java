package kris.paintingtweaks.gametest;

import net.fabricmc.fabric.impl.client.gametest.threading.ThreadingImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;

// The Fabric client test harness can advance the render thread to its first
// wait before the test thread has registered. Both threads then wait forever.
// This barrier is only included in the isolated test mod.
@Mixin(value = ThreadingImpl.class, remap = false)
abstract class TestThreadStartMixin {
    @Inject(method = "runTestThread", at = @At("RETURN"))
    private static void waitForRegistration(CallbackInfo ci) {
        long start = System.nanoTime();
        while (ThreadingImpl.PHASER.getRegisteredParties() < 2) {
            if (System.nanoTime() - start > TimeUnit.SECONDS.toNanos(10)) {
                throw new AssertionError("Fabric client test worker failed to register");
            }
            LockSupport.parkNanos(100_000);
        }
    }
}
