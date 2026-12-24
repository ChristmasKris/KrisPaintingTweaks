package kris.paintingtweaks;

import kris.paintingtweaks.client.ActionClient;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlerEvent;

@EventBusSubscriber(modid = PaintingTweaks.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class ActionNetwork {
    @SubscribeEvent
    public static void register(RegisterPayloadHandlerEvent event) {
        event.registrar(PaintingTweaks.MOD_ID).optional().play(ActionPacket.ID,
                buf -> new ActionPacket(buf.readByte()), (packet, ctx) -> ctx.workHandler().execute(() -> {
                    if (ctx.flow() == PacketFlow.SERVERBOUND) {
                        if (ctx.player().orElse(null) instanceof ServerPlayer player) PlayerActions.receive(player, packet);
                    } else {
                        ActionClient.permissions(packet.flags());
                    }
                }));
    }
}
