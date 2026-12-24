package kris.paintingtweaks.mixin.client;

import kris.paintingtweaks.client.PlacementPreview;
import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
abstract class PreviewLabelMixin {
    @Shadow @Final private Minecraft minecraft;

    @Inject(method = "extractCrosshair", at = @At("TAIL"))
    private void krispaintingtweaks$dimensions(GuiGraphicsExtractor gui, DeltaTracker delta, CallbackInfo ci) {
        String label = ((PlacementPreview.LabelSource) minecraft.levelExtractor).krispaintingtweaks$previewLabel();
        if (label.isEmpty()) return;

        var config = PaintingTweaksConfig.get();
        var font = minecraft.font;
        float scale = Math.clamp(config.previewTextScale, 75, 300) / 160.0f;
        int halfWidth = (font.width(label) + 1) / 2;
        int offset = Math.clamp(config.previewLabelOffset, 8, 90);
        int y = Math.max((int) Math.ceil(7 * scale), gui.guiHeight() / 2 - offset);

        // Render the label with native GUI metrics to keep it crisp even
        // at grazing angles, where a wall-aligned caption would clip.
        gui.pose().pushMatrix();
        gui.pose().translate(gui.guiWidth() / 2, y).scale(scale);
        gui.fill(-halfWidth - 3, -6, halfWidth + 3, 6, 0xB016181C);
        gui.centeredText(font, label, 0, -4, 0xFFFFFFFF);
        gui.pose().popMatrix();
    }
}
