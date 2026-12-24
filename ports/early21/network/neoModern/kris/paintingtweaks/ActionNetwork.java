package kris.paintingtweaks;

import kris.paintingtweaks.client.ActionClient;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@EventBusSubscriber(modid = PaintingTweaks.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class ActionNetwork {
    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playBidirectional(ActionPacket.TYPE, ActionPacket.CODEC, (packet, ctx) -> {
            if (ctx.flow() == PacketFlow.SERVERBOUND) {
                if (ctx.player() instanceof ServerPlayer player) PlayerActions.receive(player, packet);
            } else {
                ActionClient.permissions(packet.flags());
            }
        });
    }
}
