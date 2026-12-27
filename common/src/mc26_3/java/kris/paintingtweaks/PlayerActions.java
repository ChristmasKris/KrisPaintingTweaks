package kris.paintingtweaks;

import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.WeakHashMap;

import static kris.paintingtweaks.ActionPacket.*;

public final class PlayerActions {
    // Accessed on the server thread. Keys expire even when another mod cancels the interaction.
    private record Intent(byte action, long tick) {}
    private static final WeakHashMap<ServerPlayer, Intent> clients = new WeakHashMap<>();

    private PlayerActions() {}

    private static ActionPacket permissions() {
        var c = PaintingTweaksConfig.get();
        return new ActionPacket((byte) ((c.cyclePaintings ? CYCLE : 0)
                | (c.preservePainting ? PRESERVE : 0) | (c.repeatPainting ? REPEAT : 0)
                | (!c.cycleEmptyHand ? ALLOW_PAINTING : 0) | (c.brushCycling ? BRUSH : 0)));
    }

    public static void receive(ServerPlayer player, ActionPacket packet) {
        byte flags = packet.flags();
        if (flags == QUERY) {
            clients.put(player, new Intent((byte) 0, 0));
            player.connection.send(new ClientboundCustomPayloadPacket(permissions()));
        } else if (flags == 0 || flags == CYCLE || flags == PRESERVE || flags == REPEAT || flags == BRUSH) {
            clients.put(player, new Intent(flags, player.level().getGameTime()));
        }
    }

    public static void updateHost(MinecraftServer server) {
        for (var player : server.getPlayerList().getPlayers()) {
            if (clients.containsKey(player)) {
                player.connection.send(new ClientboundCustomPayloadPacket(permissions()));
            }
        }
    }

    private static boolean active(ServerPlayer player, byte action) {
        var intent = clients.get(player);
        // A vanilla client can use a brush directly, and Sneak for the other actions.
        if (intent == null) return action == BRUSH || player.isShiftKeyDown();
        boolean match = intent.action == action && Math.abs(player.level().getGameTime() - intent.tick) <= 2;
        if (match) clients.put(player, new Intent((byte) 0, 0));
        return match;
    }

    public static boolean cycle(ServerPlayer player) {
        return PaintingTweaksConfig.get().cyclePaintings && active(player, CYCLE);
    }

    public static boolean brush(ServerPlayer player) {
        return PaintingTweaksConfig.get().brushCycling && active(player, BRUSH);
    }

    public static boolean preserve(ServerPlayer player) {
        return PaintingTweaksConfig.get().preservePainting && active(player, PRESERVE);
    }

    public static boolean repeatEnabled(ServerPlayer player) {
        return PaintingTweaksConfig.get().repeatPainting;
    }

    public static boolean repeat(ServerPlayer player) {
        return repeatEnabled(player) && active(player, REPEAT);
    }
}
