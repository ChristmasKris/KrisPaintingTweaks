package kris.paintingtweaks;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class ActionNetwork implements ModInitializer {
    @Override
    public void onInitialize() {
        PayloadTypeRegistry.serverboundPlay().register(ActionPacket.TYPE, ActionPacket.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(ActionPacket.TYPE, ActionPacket.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ActionPacket.TYPE, (packet, context) -> {
            if (packet.flags() != ActionPacket.QUERY || ServerPlayNetworking.canSend(context.player(), ActionPacket.TYPE)) {
                PlayerActions.receive(context.player(), packet);
            }
        });
    }
}
