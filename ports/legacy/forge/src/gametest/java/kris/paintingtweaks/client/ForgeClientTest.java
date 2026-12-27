package kris.paintingtweaks.client;

import kris.paintingtweaks.PaintingTweaks;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = PaintingTweaks.MOD_ID, value = Dist.CLIENT)
public final class ForgeClientTest {
    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) LegacyClientTest.tick(Minecraft.getInstance());
    }
}
