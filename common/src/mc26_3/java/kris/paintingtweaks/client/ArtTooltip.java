package kris.paintingtweaks.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.tooltip.TooltipComponent;

public record ArtTooltip(ArtMetadata art, Identifier icon, int width, int height)
        implements TooltipComponent, ClientTooltipComponent {
    @Override public int getWidth(Font font) { return width; }
    @Override public int getHeight(Font font) { return height + 4; }

    @Override
    public void extractImage(Font font, int x, int y, int w, int h, GuiGraphicsExtractor gui) {
        int left = x + Math.max(0, w - width) / 2;
        gui.blit(icon, left, y + 1, left + width, y + 1 + height, 0, 1, 0, 1);
    }
}
