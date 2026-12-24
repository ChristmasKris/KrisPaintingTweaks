package kris.paintingtweaks;

import kris.paintingtweaks.client.ActionClient;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.NetworkRegistry;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.simple.SimpleChannel;

public final class ActionNetwork {
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ActionPacket.ID, () -> "1", NetworkRegistry.acceptMissingOr("1"), NetworkRegistry.acceptMissingOr("1"));

    public static void register() {
        CHANNEL.registerMessage(0, ActionPacket.class, (packet, buf) -> buf.writeByte(packet.flags()),
                buf -> new ActionPacket(buf.readByte()), (packet, context) -> {
                    var ctx = context;
                    ctx.setPacketHandled(true);
                    if (ctx.getDirection().getReceptionSide().isServer()) {
                        ServerPlayer player = ctx.getSender();
                        if (player != null) ctx.enqueueWork(() -> PlayerActions.receive(player, packet));
                    } else {
                        ctx.enqueueWork(() -> ActionClient.permissions(packet.flags()));
                    }
                });
    }

    static void send(ServerPlayer player, ActionPacket packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }
}
