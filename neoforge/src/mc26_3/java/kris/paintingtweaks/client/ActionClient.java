package kris.paintingtweaks.client;

import kris.paintingtweaks.ActionPacket;
import kris.paintingtweaks.PaintingTweaks;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

@EventBusSubscriber(modid = PaintingTweaks.MOD_ID, value = Dist.CLIENT)
public final class ActionClient {
    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        var category = new net.minecraft.client.KeyMapping.Category(TweakKeys.GROUP);
        event.registerCategory(category);
        TweakKeys.register(category, event::register);
    }

    public static void permissions(Player player, byte flags) {
        TweakKeys.permissions(player, flags);
    }

    static boolean available() {
        return NetworkRegistry.hasChannel(Minecraft.getInstance().getConnection(), ActionPacket.TYPE.id());
    }

    static void send(ActionPacket packet) {
        ClientPacketDistributor.sendToServer(packet);
    }
}
