package kris.paintingtweaks.client;

import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ArtGraphics {
    public static boolean inHotbar;

    private ArtGraphics() {}

    public static boolean render(GuiGraphics gui, ItemStack stack, int x, int y, int offset) {
        if (!stack.is(Items.PAINTING)) return false;
        var config = PaintingTweaksConfig.get();
        if (!config.inventoryArt) return false;
        var client = Minecraft.getInstance();
        if (inHotbar) {
            if (!config.artHotbar) return false;
        } else if (!(client.screen instanceof InventoryScreen || client.screen instanceof CreativeModeInventoryScreen
                || (config.artContainers && client.screen instanceof AbstractContainerScreen<?>))) return false;

        var art = ArtMetadata.from(stack);
        if (art == null) return false;
        int edge = config.artFrame ? 14 : 16;
        int cap = config.artResolution > 0 ? config.artResolution : (int) Math.ceil(edge * client.getWindow().getGuiScale());
        var icon = ArtCache.get(art.asset(), cap);
        if (icon == null) return false;
        float scale = (float) edge / Math.max(art.width(), art.height());
        int width = config.artAspect ? Math.max(1, Math.round(scale * art.width())) : edge;
        int height = config.artAspect ? Math.max(1, Math.round(scale * art.height())) : edge;
        int left = x + (16 - width) / 2, top = y + (16 - height) / 2;
        gui.pose().pushPose();
        gui.pose().translate(0, 0, 150 + offset);
        if (config.artFrame) {
            gui.fill(left - 1, top - 1, left + width + 1, top + height + 1, 0xff583319);
            gui.fill(left - 1, top - 1, left + width + 1, top, 0xffe0b96e);
            gui.fill(left - 1, top, left, top + height, 0xffb58248);
        }
        draw(gui, icon, left, top, width, height);
        gui.pose().popPose();
        return true;
    }

    static void draw(GuiGraphics gui, Identifier icon, int x, int y, int width, int height) {
        gui.blit(icon, x, y, width, height, 0f, 0f, width, height, width, height);
    }
}
