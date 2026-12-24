package kris.paintingtweaks;

import kris.paintingtweaks.client.PaintingTweaksClient;
import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

@Mod(PaintingTweaks.MOD_ID)
public final class PaintingTweaks {
    public static final String MOD_ID = "krispaintingtweaks";

    public PaintingTweaks() {
        PaintingTweaksConfig.load(FMLPaths.CONFIGDIR.get());
        ActionNetwork.register();
        if (FMLEnvironment.dist == Dist.CLIENT) PaintingTweaksClient.register();
        MinecraftForge.EVENT_BUS.addListener(PaintingTweaks::onDatapackSync);
    }

    private static void onDatapackSync(OnDatapackSyncEvent event) {
        if (event.getPlayer() == null) {
            PaintingRotation.invalidateVariants(event.getPlayerList().getServer());
        }
    }
}
