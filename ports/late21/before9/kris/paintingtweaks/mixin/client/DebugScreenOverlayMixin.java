package kris.paintingtweaks.mixin.client;

import kris.paintingtweaks.client.PaintingIdOverlay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(DebugScreenOverlay.class)
abstract class DebugScreenOverlayMixin {
    @Inject(method = "getSystemInformation", at = @At("RETURN"))
    private void krispaintingtweaks$addPaintingId(CallbackInfoReturnable<List<String>> result) {
        var lines = PaintingIdOverlay.currentLines(Minecraft.getInstance());
        if (!lines.isEmpty()) result.getReturnValue().addAll(lines);
    }
}
