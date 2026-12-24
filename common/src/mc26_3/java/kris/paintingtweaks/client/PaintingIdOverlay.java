package kris.paintingtweaks.client;

import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.item.MapItem;

import java.util.ArrayList;
import java.util.List;

public final class PaintingIdOverlay {
    private PaintingIdOverlay() {
    }

    public static String currentLine(Minecraft client) {
        var lines = currentLines(client);
        return lines.isEmpty() ? null : lines.getFirst();
    }

    public static List<String> currentLines(Minecraft client) {
        if (!client.debugEntries.isOverlayVisible() || client.gui.hud.isHidden()
                || client.level == null || client.player == null || client.showOnlyReducedInfo()) {
            return List.of();
        }

        var config = PaintingTweaksConfig.get();
        if (client.crosshairPickEntity instanceof Painting painting) {
            boolean dimensions = TweakKeys.dimensions();
            if (!config.showPaintingId && !dimensions) return List.of();
            var variant = painting.getVariant();
            var lines = new ArrayList<String>(2);
            if (config.showPaintingId) {
                lines.add("Painting ID: " + variant.unwrapKey()
                        .map(key -> key.identifier().toShortString()).orElse("[unregistered]"));
            }
            if (dimensions) {
                lines.add("Painting size: " + variant.value().width() + " x " + variant.value().height());
            }
            return lines;
        }

        if (!(client.crosshairPickEntity instanceof ItemFrame frame) || !TweakKeys.maps()) return List.of();
        var id = frame.getFramedMapId(frame.getItem());
        if (id == null) return List.of();

        var lines = new ArrayList<String>(4);
        if (config.mapInfoId) lines.add("Map ID: " + id.id());
        // Filled maps use four quarter turns even though item frames store eight positions.
        if (config.mapInfoRotation) lines.add("Map rotation: " + ((frame.getRotation() & 3) * 90) + "\u00b0");
        if (config.mapInfoScale || config.mapInfoLocked) {
            // Map data can arrive after the framed item. Its center is not synced to clients.
            var data = MapItem.getSavedData(id, client.level);
            if (data != null) {
                if (config.mapInfoScale) {
                    int scale = 1 << data.scale;
                    lines.add("Map scale: 1:" + scale + " (" + MapItem.IMAGE_WIDTH * scale
                            + " x " + MapItem.IMAGE_HEIGHT * scale + ")");
                }
                if (config.mapInfoLocked) lines.add("Map locked: " + (data.locked ? "yes" : "no"));
            }
        }
        return lines;
    }
}
