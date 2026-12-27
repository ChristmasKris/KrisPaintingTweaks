package kris.paintingtweaks.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.tooltip.TooltipComponent;

public record ArtTooltip(ArtMetadata art, Identifier icon, int width, int height)
        implements TooltipComponent, ClientTooltipComponent {
    @Override public int getWidth(Font font) { return width; }
    @Override public int getHeight(Font font) { return height + 4; }

    @Override
    public void renderImage(Font font, int x, int y, int w, int h, GuiGraphics gui) {
        int left = x + Math.max(0, w - width) / 2;
        ArtGraphics.draw(gui, icon, left, y + 1, width, height);
    }
}
