package kris.paintingtweaks;

import java.util.function.Supplier;
import kris.paintingtweaks.client.ActionClient;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.network.NetworkDirection;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.PacketDistributor;
import net.minecraftforge.fml.network.simple.SimpleChannel;

public final class ActionNetwork {
    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ActionPacket.ID, () -> VERSION, NetworkRegistry.acceptMissingOr(VERSION),
            NetworkRegistry.acceptMissingOr(VERSION));

    private ActionNetwork() {}

    static void register() {
        CHANNEL.registerMessage(0, ActionPacket.class, (packet, buf) -> buf.writeByte(packet.flags()),
                buf -> buf.readableBytes() == 1 ? new ActionPacket(buf.readByte()) : null,
                ActionNetwork::handle);
    }

    private static void handle(ActionPacket packet, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.setPacketHandled(true);
        if (packet == null) return;
        if (ctx.getDirection() == NetworkDirection.PLAY_TO_SERVER) {
            ServerPlayer player = ctx.getSender();
            if (player != null) ctx.enqueueWork(() -> PlayerActions.receive(player, packet));
        } else if (ctx.getDirection() == NetworkDirection.PLAY_TO_CLIENT) {
            ctx.enqueueWork(() -> ActionClient.permissions(ctx.getNetworkManager(), packet.flags()));
        }
    }

    static void send(ServerPlayer player, ActionPacket packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }
}
