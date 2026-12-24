package kris.paintingtweaks.mixin.client;

import kris.paintingtweaks.ActionPacket;
import kris.paintingtweaks.client.ActionClient;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientCommonPacketListenerImpl.class)
abstract class ClientActionPacketMixin {
    @Inject(method = "handleCustomPayload(Lnet/minecraft/network/protocol/common/ClientboundCustomPayloadPacket;)V",
            at = @At(value = "INVOKE", shift = At.Shift.AFTER,
                    target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V"),
            cancellable = true)
    private void krispaintingtweaks$receive(ClientboundCustomPayloadPacket packet, CallbackInfo ci) {
        if (packet.payload() instanceof ActionPacket action && (Object) this instanceof ClientPacketListener listener) {
            ActionClient.receive(listener, action);
            ci.cancel();
        }
    }
}
