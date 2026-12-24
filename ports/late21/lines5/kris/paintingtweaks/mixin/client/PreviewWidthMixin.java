package kris.paintingtweaks.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.systems.RenderSystem;
import kris.paintingtweaks.client.PreviewLines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Until 1.21.11 the line shader accepts one width per draw, not per vertex.
@Mixin(value = RenderSystem.class, remap = false)
abstract class PreviewWidthMixin {
    @ModifyReturnValue(method = "getShaderLineWidth", at = @At("RETURN"))
    private static float krispaintingtweaks$width(float original) {
        return PreviewLines.width(original);
    }
}
