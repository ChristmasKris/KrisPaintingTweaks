package kris.paintingtweaks.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import kris.paintingtweaks.client.FramedMapBuffers;
import kris.paintingtweaks.client.MapLighting;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.MapRenderer$MapInstance")
abstract class MapRendererMixin {
    @Unique private static final String LIGHT =
            "Lcom/mojang/blaze3d/vertex/VertexConsumer;setLight(I)Lcom/mojang/blaze3d/vertex/VertexConsumer;";
    @Unique private MapLighting krispaintingtweaks$lighting;
    @Unique private int krispaintingtweaks$vertex;

    // A single map can appear in multiple frames and in the player's hands on the same tick.
    @Inject(method = "draw", at = @At("HEAD"))
    private void krispaintingtweaks$beginMap(PoseStack pose, MultiBufferSource buffers, boolean framed,
            int light, CallbackInfo ci) {
        krispaintingtweaks$lighting = framed && buffers instanceof FramedMapBuffers map ? map.lighting() : null;
        krispaintingtweaks$vertex = 0;
    }

    // The first four vertices are the map surface. Markers follow in a separate pass.
    @ModifyArg(method = "draw", index = 0, at = @At(value = "INVOKE", target = LIGHT),
            slice = @Slice(to = @At(value = "INVOKE", target = LIGHT, ordinal = 3)), require = 4, allow = 4)
    private int krispaintingtweaks$mapLight(int original) {
        return krispaintingtweaks$lighting == null ? original : krispaintingtweaks$lighting.light(krispaintingtweaks$vertex++);
    }
}
