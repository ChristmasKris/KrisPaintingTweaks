package kris.paintingtweaks.client;

import kris.paintingtweaks.PaintingTweaks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = PaintingTweaks.MOD_ID, dist = Dist.CLIENT)
public final class PaintingTweaksClient {
    public PaintingTweaksClient(ModContainer container) {
        if (ModList.get().isLoaded("cloth_config")) {
            container.registerExtensionPoint(IConfigScreenFactory.class,
                    (mod, parent) -> SettingsScreen.create(parent));
        }
    }
}
