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
    // Add the line just before vanilla lays out the groups. The default F3 profile
    // omits the targeted-entity entry, but players who enable it get one shared group.
    @Inject(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Ljava/util/Map;values()Ljava/util/Collection;"))
    private void krispaintingtweaks$addPaintingId(CallbackInfo ci, @Local DebugScreenDisplayer displayer) {
        String line = PaintingIdOverlay.currentLine(Minecraft.getInstance());
        if (line != null) {
            displayer.addToGroup(DebugEntryLookingAtEntity.GROUP, line);
        }
    }
}
