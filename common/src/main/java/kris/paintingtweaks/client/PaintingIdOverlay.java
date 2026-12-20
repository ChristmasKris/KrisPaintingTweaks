package kris.paintingtweaks.client;

import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.decoration.painting.Painting;

public final class PaintingIdOverlay {
    private PaintingIdOverlay() {
    }

    public static String currentLine(Minecraft client) {
        if (!client.debugEntries.isOverlayVisible() || client.gui.hud.isHidden()
                || client.level == null || client.player == null || client.showOnlyReducedInfo()
                || !PaintingTweaksConfig.get().showPaintingId
                || !(client.crosshairPickEntity instanceof Painting painting)) {
            return null;
        }

        return "Painting ID: " + painting.getVariant().unwrapKey()
                .map(key -> key.identifier().toShortString()).orElse("[unregistered]");
    }
}
