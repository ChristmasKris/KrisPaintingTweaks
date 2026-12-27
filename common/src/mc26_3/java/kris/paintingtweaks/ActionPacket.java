package kris.paintingtweaks;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

// A query returns the host's allowed actions. A key press travels immediately
// before the corresponding vanilla interaction and never names a target.
public record ActionPacket(byte flags) implements CustomPacketPayload {
    public static final Type<ActionPacket> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(PaintingTweaks.MOD_ID, "actions_v1"));
    public static final StreamCodec<ByteBuf, ActionPacket> CODEC =
            ByteBufCodecs.BYTE.map(ActionPacket::new, ActionPacket::flags);
    public static final byte QUERY = -1;
    public static final byte CYCLE = 1, PRESERVE = 2, REPEAT = 4, ALLOW_PAINTING = 8, BRUSH = 16;

    @Override
    public Type<ActionPacket> type() {
        return TYPE;
    }
}
