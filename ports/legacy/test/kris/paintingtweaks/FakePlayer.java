package kris.paintingtweaks;

import com.mojang.authlib.GameProfile;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

// Releases before Fabric's FakePlayer API use local server players with no external socket.
final class FakePlayer {
    static ServerPlayer get(ServerLevel level, GameProfile profile) {
        var player = new ServerPlayer(level.getServer(), level, profile);
        new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), player);
        return player;
    }
}
