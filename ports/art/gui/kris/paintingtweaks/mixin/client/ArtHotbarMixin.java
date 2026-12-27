package kris.paintingtweaks.mixin.client;

import kris.paintingtweaks.client.ArtGraphics;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
abstract class ArtHotbarMixin {
    @Inject(method = "renderSlot", at = @At("HEAD"))
    private void krispaintingtweaks$begin(CallbackInfo ci) {
        ArtGraphics.inHotbar = true;
    }

    @Inject(method = "renderSlot", at = @At("RETURN"))
    private void krispaintingtweaks$end(CallbackInfo ci) {
        ArtGraphics.inHotbar = false;
    }
}
