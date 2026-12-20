package kris.paintingtweaks.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import kris.paintingtweaks.client.PaintingLighting;
import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.entity.PaintingRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.decoration.Painting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PaintingRenderer.class, priority = 1100)
abstract class PaintingRendererMixin {
    @Unique private int[] krispaintingtweaks$lights = new int[0];
    @Unique private int krispaintingtweaks$width;
    @Unique private int krispaintingtweaks$height;

    // Vanilla emits each tile immediately on these versions. Sample the same tile
    // centers before the first vertex, reusing the renderer's scratch buffer.
    @Inject(method = "render(Lnet/minecraft/world/entity/decoration/Painting;FF"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"))
    private void krispaintingtweaks$sample(Painting painting, float yaw, float delta, PoseStack pose,
            MultiBufferSource buffers, int light, CallbackInfo ci) {
        var variant = painting.getVariant().value();
        int width = variant.width();
        int height = variant.height();
        krispaintingtweaks$width = 0;
        if ((width == 1 && height == 1) || !PaintingTweaksConfig.get().smoothLighting
                || !Minecraft.getInstance().options.ambientOcclusion().get()) return;
        krispaintingtweaks$width = width;
        krispaintingtweaks$height = height;
        if (krispaintingtweaks$lights.length < width * height) {
            krispaintingtweaks$lights = new int[width * height];
        }
        var direction = painting.getDirection();
        var pos = new BlockPos.MutableBlockPos();
        for (int col = 0; col < width; col++) {
            double offset = col + 0.5 - width * 0.5;
            int x = Mth.floor(painting.getX() - direction.getStepZ() * offset);
            int z = Mth.floor(painting.getZ() + direction.getStepX() * offset);
            for (int row = 0; row < height; row++) {
                int y = Mth.floor(painting.getY() + row + 0.5 - height * 0.5);
                krispaintingtweaks$lights[row * width + col] =
                        LevelRenderer.getLightColor(painting.level(), pos.set(x, y, z));
            }
        }
    }

    @Unique
    private static final String VERTEX = "Lnet/minecraft/client/renderer/entity/PaintingRenderer;vertex("
            + "Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lcom/mojang/blaze3d/vertex/VertexConsumer;FFFFFIIII)V";

    // More Culling emits its own vertices before cancelling the vanilla draw.
    // Its generated method name varies, but its additional CallbackInfo is unique.
    @Unique
    private static final String CULLED = "(Lcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/world/entity/decoration/Painting;II"
            + "Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;"
            + "Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;"
            + "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V";

    @ModifyArg(method = {"renderPainting", CULLED}, index = 10, at = @At(value = "INVOKE", target = VERTEX),
            slice = @Slice(to = @At(value = "INVOKE", target = VERTEX, ordinal = 3)), require = 4, allow = 8)
    private int krispaintingtweaks$frontLight(PoseStack.Pose pose, VertexConsumer buffer,
            float x, float y, float u, float v, float depth, int normalX, int normalY, int normalZ, int light) {
        return krispaintingtweaks$width == 0 ? light : PaintingLighting.frontLight(x, y,
                krispaintingtweaks$width, krispaintingtweaks$height, krispaintingtweaks$lights, light);
    }
}
