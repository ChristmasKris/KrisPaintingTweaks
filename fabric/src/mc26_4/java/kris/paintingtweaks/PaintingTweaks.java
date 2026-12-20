package kris.paintingtweaks;

import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;

public final class PaintingTweaks implements ModInitializer {
    public static final String MOD_ID = "krispaintingtweaks";

    @Override
    public void onInitialize() {
        PaintingTweaksConfig.load(FabricLoader.getInstance().getConfigDir());
        RotationStorage.register();
    }
}
