package kris.paintingtweaks;

import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;

@Mod(PaintingTweaks.MOD_ID)
public final class PaintingTweaks {
    public static final String MOD_ID = "krispaintingtweaks";

    public PaintingTweaks() {
        PaintingTweaksConfig.load(FMLPaths.CONFIGDIR.get());
        NeoForge.EVENT_BUS.addListener(PaintingTweaks::onDatapackSync);
    }

    private static void onDatapackSync(OnDatapackSyncEvent event) {
        // A sync for one player is a login. Only a full reload changes the placeable tag.
        if (event.getPlayer() == null) {
            PaintingRotation.invalidateVariants(event.getPlayerList().getServer());
        }
    }
}
