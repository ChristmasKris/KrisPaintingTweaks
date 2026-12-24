package kris.paintingtweaks.mixin;

import kris.paintingtweaks.ActionPacket;
import kris.paintingtweaks.PlayerActions;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerCommonPacketListenerImpl.class)
abstract class ServerActionPacketMixin {
    @Inject(method = "handleCustomPayload(Lnet/minecraft/network/protocol/common/ServerboundCustomPayloadPacket;)V",
            at = @At(value = "INVOKE", shift = At.Shift.AFTER,
                    target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V"),
            cancellable = true)
    private void krispaintingtweaks$receive(ServerboundCustomPayloadPacket packet, CallbackInfo ci) {
        if (packet.payload() instanceof ActionPacket action && (Object) this instanceof ServerGamePacketListenerImpl listener) {
            PlayerActions.receive(listener.player, action);
            ci.cancel();
        }
    }
}
