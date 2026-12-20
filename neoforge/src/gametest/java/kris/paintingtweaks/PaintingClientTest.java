package kris.paintingtweaks;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@EventBusSubscriber(modid = PaintingTweaks.MOD_ID, value = Dist.CLIENT)
public final class PaintingClientTest {
    private static boolean pending = Boolean.getBoolean("krispaintingtweaks.clientTest");

    @SubscribeEvent
    public static void verify(ClientTickEvent.Post event) {
        if (!pending) return;
        var client = Minecraft.getInstance();
        // First launch can open the accessibility screen instead of the title screen.
        if (client.gui.overlay() != null || client.gui.screen() == null) return;
        pending = false;
        try {
            PaintingLightingTest.verify(client);
            var mods = ModList.get();
            var container = mods.getModContainerById(PaintingTweaks.MOD_ID).orElseThrow();
            var factory = container.getCustomExtension(IConfigScreenFactory.class);
            if (factory.isPresent() != mods.isLoaded("cloth_config")) {
                throw new AssertionError("NeoForge settings availability did not match Cloth Config");
            }
            if (factory.isPresent() && factory.get().createScreen(container, client.gui.screen()) == null) {
                throw new AssertionError("NeoForge failed to create the settings screen");
            }
            System.out.println("NeoForge painting client tests passed with Cloth Config " + factory.isPresent());
        } finally {
            client.stop();
        }
    }
}
