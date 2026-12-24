package kris.paintingtweaks.mixin;

import kris.paintingtweaks.ActionPacket;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.TypeAndCodec;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.ArrayList;
import java.util.List;

// Add exactly one type to each play codec. Leave the configuration protocol
// and the fallback decoder for unknown channels alone.
@Mixin({ClientboundCustomPayloadPacket.class, ServerboundCustomPayloadPacket.class})
abstract class ActionCodecMixin {
    @ModifyArg(method = "<clinit>", index = 1, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;codec(Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload$FallbackProvider;Ljava/util/List;)Lnet/minecraft/network/codec/StreamCodec;"))
    private static List<TypeAndCodec<?, ?>> krispaintingtweaks$actions(List<TypeAndCodec<?, ?>> original) {
        var types = new ArrayList<>(original);
        types.add(new TypeAndCodec<>(ActionPacket.TYPE, ActionPacket.CODEC));
        return types;
    }
}
