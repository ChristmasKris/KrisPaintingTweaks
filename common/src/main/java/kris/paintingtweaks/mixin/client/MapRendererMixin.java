package kris.paintingtweaks.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import kris.paintingtweaks.client.MapLighting;
import kris.paintingtweaks.client.MapSurface;
import net.minecraft.client.renderer.MapRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector.CustomGeometryRenderer;
import net.minecraft.client.renderer.state.MapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(MapRenderer.class)
abstract class MapRendererMixin {
    // Only the first submission draws the map surface. Leave markers and labels alone.
    // Minecraft 26.4 renamed render to submit.
    @ModifyArg(method = {"render", "submit"}, index = 2, require = 1, allow = 1, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitCustomGeometry("
                    + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;"
                    + "Lnet/minecraft/client/renderer/SubmitNodeCollector$CustomGeometryRenderer;)V"))
    private CustomGeometryRenderer krispaintingtweaks$surface(CustomGeometryRenderer original,
            @Local(argsOnly = true) MapRenderState state, @Local(argsOnly = true) boolean inFrame) {
        if (!inFrame) return original;
        var lighting = ((MapLighting.Access) state).krispaintingtweaks$getLighting();
        return lighting == null ? original : new MapSurface(lighting);
    }
}
