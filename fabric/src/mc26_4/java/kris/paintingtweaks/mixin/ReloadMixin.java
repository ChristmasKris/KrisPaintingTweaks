package kris.paintingtweaks.mixin;

import kris.paintingtweaks.PaintingRotation;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerList.class)
abstract class ReloadMixin {
    @Inject(method = "reloadResources", at = @At("TAIL"))
    private void krispaintingtweaks$reload(CallbackInfo ci) {
        PaintingRotation.invalidateVariants(((PlayerList) (Object) this).getServer());
    }
}
