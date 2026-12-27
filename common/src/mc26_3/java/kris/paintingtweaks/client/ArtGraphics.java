package kris.paintingtweaks.client;

import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ArtGraphics {
    private ArtGraphics() {}

    // Replace only the 16px item layer. Vanilla still draws stack counts, selection and cooldowns.
    public static boolean draw(GuiGraphicsExtractor gui, ItemStack stack, int x, int y, boolean hotbar) {
        var config = PaintingTweaksConfig.get();
        if (!config.inventoryArt || !stack.is(Items.PAINTING)) return false;
        Minecraft client = Minecraft.getInstance();
        if (hotbar) {
            if (!config.artHotbar) return false;
        } else {
            var screen = client.gui.screen();
            if (!(screen instanceof AbstractContainerScreen<?>)) return false;
            if (!config.artContainers && !(screen instanceof InventoryScreen)
                    && !(screen instanceof CreativeModeInventoryScreen)) return false;
        }
        var art = ArtMetadata.from(stack);
        if (art == null) return false;
        int border = config.artFrame ? 1 : 0;
        int size = 16 - 2 * border;
        int cap = config.artResolution == 0 ? size * client.getWindow().getGuiScale() : config.artResolution;
        var texture = ArtCache.get(art.asset(), cap);
        if (texture == null) return false;

        int w = size;
        int h = size;
        if (config.artAspect) {
            int max = Math.max(art.width(), art.height());
            w = Math.max(1, Math.round(size * (float) art.width() / max));
            h = Math.max(1, Math.round(size * (float) art.height() / max));
        }
        int left = x + (16 - w) / 2;
        int top = y + (16 - h) / 2;
        if (border > 0) {
            gui.fill(left - 1, top - 1, left + w + 1, top + h + 1, 0xFF55351C);
            gui.fill(left - 1, top - 1, left + w, top, 0xFFE1B373);
            gui.fill(left - 1, top, left, top + h, 0xFFAC773E);
        }
        gui.blit(texture, left, top, left + w, top + h, 0, 1, 0, 1);
        return true;
    }
}
