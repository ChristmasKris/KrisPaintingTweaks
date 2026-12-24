package kris.paintingtweaks.mixin.client;

import kris.paintingtweaks.client.TweakKeys;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class ActionInputMixin {
    @Shadow protected abstract boolean startAttack();
    @Shadow protected abstract void startUseItem();

    @Inject(method = "handleKeybinds", at = @At("HEAD"))
    private void krispaintingtweaks$keys(CallbackInfo ci) {
        TweakKeys.input((Minecraft) (Object) this, this::startUseItem, this::startAttack);
    }
}
