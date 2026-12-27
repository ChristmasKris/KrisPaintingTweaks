package kris.paintingtweaks.client;

import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.resources.ResourceLocation;

// Run only in an isolated development profile. No world, account or server required.
public final class LegacyClientTest {
    private static int ticks;

    public static void tick(Minecraft mc) {
        if (mc.getOverlay() != null || mc.screen == null) return;
        if (++ticks > 400) throw new AssertionError("Painting asset unavailable");
        if (ticks == 1) {
            if (!"minecraft:feather".equals(PaintingTweaksConfig.get().brushItem)) {
                throw new AssertionError("Legacy cycling tool should be a feather");
            }
            var settings = SettingsScreen.create(mc.screen);
            if (settings == null) throw new AssertionError("Missing settings");
            mc.setScreen(settings);
        }
        var asset = new ResourceLocation("minecraft", "pointer");
        var small = ArtCache.get(asset, 16);
        var large = ArtCache.get(asset, 128);
        if (small == null || large == null) return;
        if (small.equals(large)) throw new AssertionError("Shared thumbnail resolution");
        var tooltip = new ArtTooltip(new ArtMetadata(asset, asset, 4, 4, null, null), large, 96, 96);
        if (ClientTooltipComponent.create(tooltip) != tooltip) throw new AssertionError("Missing art factory");
        ArtCache.clear();
        if (mc.getTextureManager().getTexture(small, null) != null || mc.getTextureManager().getTexture(large, null) != null) {
            throw new AssertionError("Thumbnail retained after cache eviction");
        }
        org.apache.logging.log4j.LogManager.getLogger("krispaintingtweaks").info("Legacy settings, artwork cache and tooltip checks passed");
        mc.stop();
    }
}
