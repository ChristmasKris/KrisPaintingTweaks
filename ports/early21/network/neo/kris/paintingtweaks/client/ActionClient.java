package kris.paintingtweaks.client;

import kris.paintingtweaks.ActionPacket;
import kris.paintingtweaks.PaintingTweaks;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

@EventBusSubscriber(modid = PaintingTweaks.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ActionClient {
    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        TweakKeys.register("key.categories.krispaintingtweaks", event::register);
    }

    public static void permissions(byte flags) {
        var player = Minecraft.getInstance().player;
        if (player != null) TweakKeys.permissions(player, flags);
    }

    static boolean available() {
        var connection = Minecraft.getInstance().getConnection();
        return NetworkRegistry.hasChannel(connection, ActionPacket.TYPE.id());
    }

    static void send(ActionPacket packet) {
        PacketDistributor.sendToServer(packet);
    }
}
