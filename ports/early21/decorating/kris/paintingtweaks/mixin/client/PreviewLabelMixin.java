package kris.paintingtweaks.mixin.client;

import kris.paintingtweaks.client.PlacementPreview;
import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
abstract class PreviewLabelMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void krispaintingtweaks$label(GuiGraphics gui, net.minecraft.client.DeltaTracker delta, CallbackInfo ci) {
        var mc = Minecraft.getInstance();
        String text = ((PlacementPreview.LabelSource) mc.levelRenderer).krispaintingtweaks$previewLabel();
        if (text.isEmpty() || mc.options.hideGui || mc.screen != null || mc.getOverlay() != null) return;
        var config = PaintingTweaksConfig.get();
        float scale = config.previewTextScale / 160.0f;
        int halfWidth = (mc.font.width(text) + 1) / 2;
        int y = Math.max((int)Math.ceil(7 * scale), gui.guiHeight() / 2 - config.previewLabelOffset);
        var poses = gui.pose();
        poses.pushPose();
        poses.translate(gui.guiWidth() / 2, y, 0);
        poses.scale(scale, scale, 1);
        gui.fill(-halfWidth - 3, -6, halfWidth + 3, 6, 0xB016181C);
        gui.drawCenteredString(mc.font, text, 0, -4, 0xFFFFFFFF);
        poses.popPose();
    }
}
