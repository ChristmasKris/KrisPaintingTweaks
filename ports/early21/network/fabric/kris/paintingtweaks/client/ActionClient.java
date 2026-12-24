package kris.paintingtweaks.client;

import kris.paintingtweaks.ActionPacket;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;

public final class ActionClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        TweakKeys.register("key.categories.krispaintingtweaks", KeyBindingHelper::registerKeyBinding);
        ClientPlayNetworking.registerGlobalReceiver(ActionPacket.ID, (client, listener, buf, sender) -> {
            if (buf.readableBytes() != 1) return;
            byte flags = buf.readByte();
            client.execute(() -> {
                if (client.getConnection() == listener) TweakKeys.permissions(client.player, flags);
            });
        });
    }

    static boolean available() {
        return ClientPlayNetworking.canSend(ActionPacket.ID);
    }

    static void send(ActionPacket packet) {
        var buf = PacketByteBufs.create();
        buf.writeByte(packet.flags());
        ClientPlayNetworking.send(ActionPacket.ID, buf);
    }
}
