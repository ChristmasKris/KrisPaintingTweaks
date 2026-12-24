package kris.paintingtweaks.client;

import kris.paintingtweaks.ActionPacket;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class ActionClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        TweakKeys.register(net.minecraft.client.KeyMapping.Category.register(TweakKeys.GROUP), KeyMappingHelper::registerKeyMapping);
        ClientPlayNetworking.registerGlobalReceiver(ActionPacket.TYPE, (packet, context) ->
                TweakKeys.permissions(context.player(), packet.flags()));
    }

    static boolean available() {
        return ClientPlayNetworking.canSend(ActionPacket.TYPE);
    }

    static void send(ActionPacket packet) {
        ClientPlayNetworking.send(packet);
    }
}
