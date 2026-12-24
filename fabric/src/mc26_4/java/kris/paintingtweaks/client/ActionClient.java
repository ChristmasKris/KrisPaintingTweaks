package kris.paintingtweaks.client;

import kris.paintingtweaks.ActionPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;

import java.lang.ref.WeakReference;

public final class ActionClient {
    private static WeakReference<ClientPacketListener> host = new WeakReference<>(null);

    private ActionClient() {}

    public static void receive(ClientPacketListener source, ActionPacket packet) {
        var client = Minecraft.getInstance();
        if (client.getConnection() != source) return;
        if (packet.flags() == ActionPacket.QUERY) {
            host = new WeakReference<>(source);
        } else if (available() && client.player != null) {
            TweakKeys.permissions(client.player, packet.flags());
        }
    }

    static boolean available() {
        var current = Minecraft.getInstance().getConnection();
        return current != null && host.get() == current;
    }

    static void send(ActionPacket packet) {
        var connection = Minecraft.getInstance().getConnection();
        if (connection != null && host.get() == connection) {
            connection.send(new ServerboundCustomPayloadPacket(packet));
        }
    }
}
