package kris.paintingtweaks.mixin.client;

import kris.paintingtweaks.client.InteractionGuard;
import kris.paintingtweaks.client.TweakKeys;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
abstract class ActionInputMixin {
    @Shadow protected abstract boolean startAttack();
    @Shadow protected abstract void startUseItem();
    @Unique private boolean krispaintingtweaks$autoUse;

    // The first call drains genuine clicks. The second repeats while Use is held.
    @Inject(method = "handleKeybinds", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Minecraft;startUseItem()V", ordinal = 1))
    private void krispaintingtweaks$hold(CallbackInfo ci) {
        krispaintingtweaks$autoUse = true;
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void krispaintingtweaks$guardUse(CallbackInfo ci) {
        boolean repeat = krispaintingtweaks$autoUse;
        krispaintingtweaks$autoUse = false;
        if (InteractionGuard.prevent((Minecraft) (Object) this, true, repeat)) ci.cancel();
    }

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void krispaintingtweaks$guardAttack(CallbackInfoReturnable<Boolean> cir) {
        if (InteractionGuard.prevent((Minecraft) (Object) this, false, false)) cir.setReturnValue(false);
    }

    @Inject(method = "handleKeybinds", at = @At("HEAD"))
    private void krispaintingtweaks$keys(CallbackInfo ci) {
        krispaintingtweaks$autoUse = false;
        TweakKeys.input((Minecraft) (Object) this, this::startUseItem, this::startAttack);
    }
}
