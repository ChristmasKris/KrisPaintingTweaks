package kris.paintingtweaks;

import kris.paintingtweaks.client.ActionClient;
import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.fml.ExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.fml.network.FMLNetworkConstants;
import org.apache.commons.lang3.tuple.Pair;

@Mod(PaintingTweaks.MOD_ID)
public final class PaintingTweaks {
    public static final String MOD_ID = "krispaintingtweaks";

    public PaintingTweaks() {
        PaintingTweaksConfig.load(FMLPaths.CONFIGDIR.get());
        // Forge 36 uses a display extension to mark the remote installation as optional.
        ModLoadingContext.get().registerExtensionPoint(ExtensionPoint.DISPLAYTEST,
                () -> Pair.of(() -> FMLNetworkConstants.IGNORESERVERONLY, (version, network) -> true));
        ActionNetwork.register();
        if (FMLEnvironment.dist == Dist.CLIENT) ActionClient.register();
        MinecraftForge.EVENT_BUS.addListener(PaintingTweaks::onDatapackSync);
    }

    private static void onDatapackSync(OnDatapackSyncEvent event) {
        if (event.getPlayer() == null) {
            PaintingRotation.invalidateVariants(event.getPlayerList().getServer());
        }
    }
}
