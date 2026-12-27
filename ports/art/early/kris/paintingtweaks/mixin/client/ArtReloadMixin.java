package kris.paintingtweaks.mixin.client;

import java.util.concurrent.CompletableFuture;
import kris.paintingtweaks.client.ArtCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TextureManager.class)
abstract class ArtReloadMixin {
    @Inject(method = "reload", at = @At("RETURN"))
    private void krispaintingtweaks$reloadArtwork(CallbackInfoReturnable<CompletableFuture<Void>> result) {
        result.getReturnValue().thenRun(() -> Minecraft.getInstance().execute(ArtCache::clear));
    }
}
