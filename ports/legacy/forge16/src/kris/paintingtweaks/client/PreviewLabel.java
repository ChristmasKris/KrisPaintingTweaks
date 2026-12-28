package kris.paintingtweaks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiComponent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;

// ForgeIngameGui replaces Gui.render on this release.
final class PreviewLabel {
    private PreviewLabel() {}

    static void render(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.options.hideGui || client.screen != null || client.getOverlay() != null) return;
        String text = ((PlacementPreview.LabelSource) client.levelRenderer).krispaintingtweaks$previewLabel();
        if (text.isEmpty()) return;
        PaintingTweaksConfig config = PaintingTweaksConfig.get();
        float scale = config.previewTextScale / 160.0f;
        int halfWidth = (client.font.width(text) + 1) / 2;
        int y = Math.max((int) Math.ceil(7 * scale),
                client.getWindow().getGuiScaledHeight() / 2 - config.previewLabelOffset);
        PoseStack gui = event.getMatrixStack();
        gui.pushPose();
        gui.translate(client.getWindow().getGuiScaledWidth() / 2, y, 0);
        gui.scale(scale, scale, 1);
        GuiComponent.fill(gui, -halfWidth - 3, -6, halfWidth + 3, 6, 0xB016181C);
        GuiComponent.drawCenteredString(gui, client.font, text, 0, -4, 0xFFFFFFFF);
        gui.popPose();
    }
}
