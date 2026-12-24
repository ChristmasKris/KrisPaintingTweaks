package kris.paintingtweaks;

import kris.paintingtweaks.client.ActionClient;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@EventBusSubscriber(modid = PaintingTweaks.MOD_ID)
public final class ActionNetwork {
    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playBidirectional(ActionPacket.TYPE, ActionPacket.CODEC,
                (packet, context) -> PlayerActions.receive((ServerPlayer) context.player(), packet),
                (packet, context) -> ActionClient.permissions(context.player(), packet.flags()));
    }
}
