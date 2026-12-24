package kris.paintingtweaks;

import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.server.level.ServerPlayer;

// 26.4 Quilt can run without Fabric API. Use Minecraft's play payloads on both
// loaders so joining still works when only one side has Fabric API installed.
public final class ActionNetwork {
    private ActionNetwork() {}

    public static void announce(ServerPlayer player) {
        // Vanilla discards unknown payloads. A modded client responds with its
        // usual query. Until then, normal Sneak interactions remain available.
        player.connection.send(new ClientboundCustomPayloadPacket(new ActionPacket(ActionPacket.QUERY)));
    }
}
