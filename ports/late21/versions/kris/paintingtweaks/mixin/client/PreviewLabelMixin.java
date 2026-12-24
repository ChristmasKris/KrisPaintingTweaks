package kris.paintingtweaks.mixin.client;

import kris.paintingtweaks.client.PlacementPreview;
import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
abstract class PreviewLabelMixin {
    @Inject(method = "renderCrosshair", at = @At("TAIL"))
    private void krispaintingtweaks$dimensions(GuiGraphics gui, DeltaTracker delta, CallbackInfo ci) {
        var minecraft = Minecraft.getInstance();
        String label = ((PlacementPreview.LabelSource) minecraft.levelRenderer).krispaintingtweaks$previewLabel();
        if (label.isEmpty()) return;
        var config = PaintingTweaksConfig.get();
        var font = minecraft.font;
        float scale = Math.clamp(config.previewTextScale, 75, 300) / 160.0f;
        int halfWidth = (font.width(label) + 1) / 2;
        int y = Math.max((int) Math.ceil(7 * scale), gui.guiHeight() / 2 - config.previewLabelOffset);
        gui.pose().pushMatrix();
        gui.pose().translate(gui.guiWidth() / 2, y).scale(scale);
        gui.fill(-halfWidth - 3, -6, halfWidth + 3, 6, 0xB016181C);
        gui.drawCenteredString(font, label, 0, -4, 0xFFFFFFFF);
        gui.pose().popMatrix();
    }
}
