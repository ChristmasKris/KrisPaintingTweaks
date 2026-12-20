package kris.paintingtweaks.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import kris.paintingtweaks.client.PaintingIdOverlay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.minecraft.client.gui.components.debug.DebugGroups;
import net.minecraft.client.gui.components.debug.DebugScreenDisplayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DebugScreenOverlay.class)
abstract class DebugScreenOverlayMixin {
    // 26.4 collects typed groups and moves MISC to the end after collecting entries.
    @Inject(method = "extractRenderState", at = @At(value = "FIELD", ordinal = 0,
            target = "Lnet/minecraft/client/gui/components/debug/DebugGroups;MISC:Lnet/minecraft/client/gui/components/debug/DebugGroup;"))
    private void krispaintingtweaks$addPaintingId(CallbackInfo ci, @Local DebugScreenDisplayer displayer) {
        String line = PaintingIdOverlay.currentLine(Minecraft.getInstance());
        if (line != null) {
            displayer.addToGroup(DebugGroups.LOOKING_AT_ENTITY, line);
        }
    }
}
