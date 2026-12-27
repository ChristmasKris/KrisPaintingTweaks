package kris.paintingtweaks.mixin.client;

import kris.paintingtweaks.client.ArtCache;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class ArtReloadMixin {
    @Inject(method = "onResourceLoadFinished", at = @At("RETURN"))
    private void krispaintingtweaks$reloadArtwork(CallbackInfo ci) {
        ArtCache.clear();
    }
}
