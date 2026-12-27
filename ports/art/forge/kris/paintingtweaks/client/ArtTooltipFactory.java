package kris.paintingtweaks.client;

import kris.paintingtweaks.PaintingTweaks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;

// The older Forge Mixin processor cannot inject into interface methods.
@EventBusSubscriber(modid = PaintingTweaks.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ArtTooltipFactory {
    private ArtTooltipFactory() {}

    @SubscribeEvent
    public static void register(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(ArtTooltip.class, art -> art);
    }
}
