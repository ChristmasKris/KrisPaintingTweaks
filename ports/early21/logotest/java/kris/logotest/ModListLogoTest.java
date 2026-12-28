package kris.logotest;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ModListScreen;
import net.neoforged.neoforge.client.gui.widget.ModListWidget;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TickEvent;

@Mod("kpt_logo_test")
public final class ModListLogoTest {
    private boolean finished;

    public ModListLogoTest() {
        if (Boolean.getBoolean("krispaintingtweaks.logoTest")) {
            NeoForge.EVENT_BUS.addListener(this::onTick);
        }
    }

    private void onTick(TickEvent.ClientTickEvent event) {
        if (finished || event.phase != TickEvent.Phase.END) return;
        Minecraft client = Minecraft.getInstance();
        if (client.getOverlay() != null || client.screen == null) return;
        finished = true;
        try {
            var screen = new ModListScreen(client.screen);
            client.setScreen(screen);
            var list = screen.children().stream()
                    .filter(ModListWidget.class::isInstance).map(ModListWidget.class::cast)
                    .findFirst().orElseThrow();
            list.refreshList();
            var entry = list.children().stream()
                    .filter(row -> row.getInfo().getModId().equals("krispaintingtweaks"))
                    .findFirst().orElseThrow();

            // This is the first selected mod in a clean client. NeoForge registers
            // its decoded image under Minecraft's first dynamic "modlogo" ID.
            var id = new ResourceLocation("dynamic/modlogo_1");
            var textures = client.getTextureManager();
            if (textures.getTexture(id, null) != null) throw new AssertionError("Unexpected existing logo");
            entry.mouseClicked(0, 0, 0);
            if (list.getSelected() != entry || !(textures.getTexture(id, null) instanceof DynamicTexture logo)
                    || logo.getPixels() == null) {
                throw new AssertionError("The selected mod did not load a logo");
            }
            System.out.println("Painting tweaks mod list logo passed " + entry.getInfo().getLogoFile().orElseThrow());
        } finally {
            client.stop();
        }
    }
}
