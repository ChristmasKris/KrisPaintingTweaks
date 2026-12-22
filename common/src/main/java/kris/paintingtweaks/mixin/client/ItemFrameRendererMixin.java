package kris.paintingtweaks.mixin.client;

import kris.paintingtweaks.client.MapLighting;
import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.client.renderer.entity.state.ItemFrameRenderState;
import net.minecraft.world.entity.decoration.ItemFrame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemFrameRenderer.class)
abstract class ItemFrameRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/decoration/ItemFrame;"
            + "Lnet/minecraft/client/renderer/entity/state/ItemFrameRenderState;F)V", at = @At("TAIL"))
    private void krispaintingtweaks$extractLight(ItemFrame frame, ItemFrameRenderState state, float partialTick,
            CallbackInfo ci) {
        // Clear the old value too when the renderer reuses a state for a different item.
        ((MapLighting.Access) state.mapRenderState).krispaintingtweaks$setLighting(
                state.mapId == null ? null : MapLighting.extract(frame, state.lightCoords, partialTick));
    }
}
