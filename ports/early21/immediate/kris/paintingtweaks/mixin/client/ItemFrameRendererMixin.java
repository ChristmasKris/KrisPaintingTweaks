package kris.paintingtweaks.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import kris.paintingtweaks.client.FramedMapBuffers;
import kris.paintingtweaks.client.MapLighting;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.world.entity.decoration.ItemFrame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ItemFrameRenderer.class)
abstract class ItemFrameRendererMixin {
    @ModifyVariable(method = "render(Lnet/minecraft/world/entity/decoration/ItemFrame;FF"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"), argsOnly = true, index = 5)
    private MultiBufferSource krispaintingtweaks$mapBuffers(MultiBufferSource original, ItemFrame frame,
            float yaw, float delta, PoseStack pose, MultiBufferSource buffers, int light) {
        if (!frame.hasFramedMap()) return original;
        var lighting = MapLighting.extract(frame, light, delta);
        return lighting == null ? original : new FramedMapBuffers(original, lighting);
    }
}
