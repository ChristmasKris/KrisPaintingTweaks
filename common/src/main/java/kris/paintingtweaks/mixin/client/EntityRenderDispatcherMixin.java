package kris.paintingtweaks.mixin.client;

import kris.paintingtweaks.client.MapLighting;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderDispatcher.class)
abstract class EntityRenderDispatcherMixin {
    @Inject(method = "prepare", at = @At("HEAD"))
    private void krispaintingtweaks$beginView(CallbackInfo ci) {
        MapLighting.beginFrame();
    }
}
