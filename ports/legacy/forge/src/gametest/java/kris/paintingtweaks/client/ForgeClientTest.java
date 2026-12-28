package kris.paintingtweaks.client;

import kris.paintingtweaks.PaintingTweaks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.forgespi.language.IModInfo;

@Mod.EventBusSubscriber(modid = PaintingTweaks.MOD_ID, value = Dist.CLIENT)
public final class ForgeClientTest {
    private static Screen details;
    private static int ticks;
    private static int frames;

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var client = Minecraft.getInstance();
        if (client.getOverlay() != null || client.screen == null) return;
        if (ticks++ == 0) {
            selectMod(client);
            details = client.screen;
            return;
        }
        if (ticks <= 6 || frames < 2) {
            if (client.screen != details || ticks > 200) throw new AssertionError("Forge mod details did not render");
            return;
        }
        LegacyClientTest.tick(client);
    }

    @SubscribeEvent
    public static void render(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.END && details != null && Minecraft.getInstance().screen == details) frames++;
    }

    private static void selectMod(Minecraft client) {
        if (!(client.screen instanceof TitleScreen)) client.setScreen(new TitleScreen());
        var mods = client.screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(button -> I18n.get("fml.menu.mods").equals(button.getMessage().getString()))
                .findFirst().orElseThrow(() -> new AssertionError("Forge Mods button missing"));
        mods.onPress();
        for (var child : client.screen.children()) {
            if (!(child instanceof ObjectSelectionList<?> list)) continue;
            for (var entry : list.children()) {
                if (!PaintingTweaks.MOD_ID.equals(info(entry).getModId())) continue;
                // Forge updates the details and loads the logo even though mouseClicked returns false.
                entry.mouseClicked(0, 0, 0);
                if (list.getSelected() != entry) throw new AssertionError("Forge mod selection failed");
                System.out.println("Selected Kris's painting tweaks in the Forge mod list");
                return;
            }
        }
        throw new AssertionError("Painting mod not listed");
    }

    // Forge moved ModListWidget.ModEntry to another package in 1.18.
    private static IModInfo info(Object entry) {
        try {
            return (IModInfo) entry.getClass().getMethod("getInfo").invoke(entry);
        } catch (ReflectiveOperationException ex) {
            throw new AssertionError("Cannot read Forge mod list entry", ex);
        }
    }
}
