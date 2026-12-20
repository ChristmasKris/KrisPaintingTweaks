package kris.paintingtweaks.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import kris.paintingtweaks.client.PaintingLighting;
import net.minecraft.client.renderer.entity.PaintingRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin(value = PaintingRenderer.class, priority = 1100)
abstract class PaintingRendererMixin {
    @Unique
    private static final String VERTEX = "Lnet/minecraft/client/renderer/entity/PaintingRenderer;vertex("
            + "Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lcom/mojang/blaze3d/vertex/VertexConsumer;FFFFFIIII)V";

    // More Culling emits its own vertices before cancelling the vanilla draw.
    // Its generated method name varies, but its additional CallbackInfo is unique.
    @Unique
    private static final String CULLED = "(Lcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lcom/mojang/blaze3d/vertex/VertexConsumer;[III"
            + "Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;"
            + "Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;"
            + "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V";

    @ModifyArg(method = {"renderPainting", CULLED}, index = 10, at = @At(value = "INVOKE", target = VERTEX),
            slice = @Slice(to = @At(value = "INVOKE", target = VERTEX, ordinal = 3)), require = 4, allow = 8)
    private int krispaintingtweaks$frontLight(PoseStack.Pose pose, VertexConsumer buffer,
            float x, float y, float u, float v, float depth, int normalX, int normalY, int normalZ, int light,
            @Local(argsOnly = true, ordinal = 0) int width, @Local(argsOnly = true, ordinal = 1) int height,
            @Local(argsOnly = true) int[] tileLights) {
        return PaintingLighting.frontLight(x, y, width, height, tileLights, light);
    }
}
