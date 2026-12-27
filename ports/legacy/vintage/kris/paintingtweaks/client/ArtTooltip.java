package kris.paintingtweaks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Reserve rows in the vanilla text tooltip for the painting. */
public record ArtTooltip(ArtMetadata art, ResourceLocation icon, int width, int height) {
    public boolean draw(Screen screen, PoseStack gui, ItemStack stack, int mouseX, int mouseY) {
        var font = Minecraft.getInstance().font;
        var lines = new ArrayList<Component>(screen.getTooltipFromItem(stack));
        if (lines.isEmpty()) return false;
        int rows = (height + 13) / 10;
        int space = Math.max(1, font.width(" "));
        var row = new TextComponent(" ".repeat((width + space - 1) / space));
        for (int i = 0; i < rows; i++) lines.add(1, row);

        // These offsets match Screen.renderTooltip's positioning in 1.16.5.
        int boxWidth = 0;
        for (var line : lines) boxWidth = Math.max(boxWidth, font.width(line.getVisualOrderText()));
        int boxHeight = 10 * lines.size();
        int left = mouseX + 12;
        if (left + boxWidth > screen.width) left -= boxWidth + 28;
        int top = Math.min(mouseY - 12, screen.height - boxHeight - 6);
        screen.renderComponentTooltip(gui, lines, mouseX, mouseY);
        gui.pushPose();
        gui.translate(0, 0, 401);
        ArtGraphics.draw(gui, icon, left + (boxWidth - width) / 2,
                top + 11 + (rows * 10 - height) / 2, width, height);
        gui.popPose();
        return true;
    }
}
