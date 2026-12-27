package kris.paintingtweaks.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import kris.paintingtweaks.client.PaintingIdOverlay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.minecraft.client.gui.components.debug.DebugEntryLookingAtEntity;
import net.minecraft.client.gui.components.debug.DebugScreenDisplayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DebugScreenOverlay.class)
abstract class DebugScreenOverlayMixin {
    // Add painting and map details before layout, sharing the vanilla target group if the player enabled it.
    @Inject(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Ljava/util/Map;values()Ljava/util/Collection;"))
    private void krispaintingtweaks$addTargetDetails(CallbackInfo ci, @Local DebugScreenDisplayer displayer) {
        var lines = PaintingIdOverlay.currentLines(Minecraft.getInstance());
        if (!lines.isEmpty()) displayer.addToGroup(DebugEntryLookingAtEntity.GROUP, lines);
    }
}
