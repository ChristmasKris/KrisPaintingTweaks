package kris.paintingtweaks;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public final class ActionNetwork implements ModInitializer {
    @Override
    public void onInitialize() {
        ServerPlayNetworking.registerGlobalReceiver(ActionPacket.ID, (server, player, listener, buf, sender) -> {
            if (buf.readableBytes() != 1) return;
            var packet = new ActionPacket(buf.readByte());
            server.execute(() -> {
                if (packet.flags() != ActionPacket.QUERY || ServerPlayNetworking.canSend(player, ActionPacket.ID)) {
                    PlayerActions.receive(player, packet);
                }
            });
        });
    }

    static void send(ServerPlayer player, ActionPacket packet) {
        var buf = PacketByteBufs.create();
        buf.writeByte(packet.flags());
        ServerPlayNetworking.send(player, ActionPacket.ID, buf);
    }
}
