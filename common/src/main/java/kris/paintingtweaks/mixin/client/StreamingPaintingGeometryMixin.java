package kris.paintingtweaks.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import kris.paintingtweaks.client.PaintingLighting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

// Minecraft Painting Manager submits streamed paintings through its own geometry builder.
@Pseudo
@Mixin(targets = "com.minecraftpaintingmanager.streaming.PaintingGeometry", remap = false)
abstract class StreamingPaintingGeometryMixin {
    @ModifyArg(method = "front(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lcom/mojang/blaze3d/vertex/VertexConsumer;II[I)V",
            at = @At(value = "INVOKE", target = "Lcom/minecraftpaintingmanager/streaming/PaintingGeometry;vertex("
                    + "Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lcom/mojang/blaze3d/vertex/VertexConsumer;FFFFFFFFI)V"),
            index = 10, require = 0, expect = 4)
    private static int krispaintingtweaks$frontLight(PoseStack.Pose pose, VertexConsumer buffer,
            float x, float y, float z, float u, float v, float normalX, float normalY, float normalZ, int light,
            @Local(argsOnly = true, ordinal = 0) int width, @Local(argsOnly = true, ordinal = 1) int height,
            @Local(argsOnly = true) int[] tileLights) {
        return PaintingLighting.frontLight(x, y, width, height, tileLights, light);
    }
}
