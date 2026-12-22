package kris.paintingtweaks.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import kris.paintingtweaks.client.MapLighting;
import net.minecraft.client.renderer.MapRenderer;
import net.minecraft.client.renderer.state.MapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin(MapRenderer.class)
abstract class MapRendererMixin {
    @Unique
    private static final String LIGHT = "Lcom/mojang/blaze3d/vertex/VertexConsumer;"
            + "setLight(I)Lcom/mojang/blaze3d/vertex/VertexConsumer;";

    // The first four vertices form the map. Decorations keep their original light.
    @ModifyArg(method = "render", index = 0, at = @At(value = "INVOKE", target = LIGHT),
            slice = @Slice(to = @At(value = "INVOKE", target = LIGHT, ordinal = 3)), require = 4, allow = 4)
    private int krispaintingtweaks$corner(int original, @Local(argsOnly = true) MapRenderState state,
            @Local(argsOnly = true) boolean inFrame, @Share("vertex") LocalIntRef vertex) {
        if (!inFrame) return original;
        var lighting = ((MapLighting.Access) state).krispaintingtweaks$getLighting();
        if (lighting == null) return original;
        int index = vertex.get();
        vertex.set(index + 1);
        return lighting.light(index);
    }
}
