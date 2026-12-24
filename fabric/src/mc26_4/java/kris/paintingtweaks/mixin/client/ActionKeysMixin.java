package kris.paintingtweaks.mixin.client;

import kris.paintingtweaks.client.TweakKeys;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.Arrays;

@Mixin(Options.class)
abstract class ActionKeysMixin {
    @Shadow @Final @Mutable public KeyMapping[] keyMappings;

    @Inject(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Options;load()V"))
    private void krispaintingtweaks$registerKeys(CallbackInfo ci) {
        var keys = new ArrayList<>(Arrays.asList(keyMappings));
        TweakKeys.register(KeyMapping.Category.register(TweakKeys.GROUP), keys::add);
        keyMappings = keys.toArray(KeyMapping[]::new);
    }
}
