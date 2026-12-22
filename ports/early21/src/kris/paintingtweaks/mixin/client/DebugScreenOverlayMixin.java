package kris.paintingtweaks.mixin.client;

import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(DebugScreenOverlay.class)
abstract class DebugScreenOverlayMixin {
    @Inject(method = "getSystemInformation", at = @At("RETURN"))
    private void krispaintingtweaks$addPaintingId(CallbackInfoReturnable<List<String>> result) {
        var client = Minecraft.getInstance();
        // Before 1.20.3 crosshairPickEntity only includes living entities and item frames.
        // The actual pick result already accounts for reach and blocks in front of the painting.
        if (PaintingTweaksConfig.get().showPaintingId && client.player != null
                && !client.options.hideGui && !client.showOnlyReducedInfo()
                && client.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Painting painting) {
            painting.getVariant().unwrapKey().ifPresent(key -> {
                var id = key.location();
                result.getReturnValue().add("Painting ID: " +
                        ("minecraft".equals(id.getNamespace()) ? id.getPath() : id.toString()));
            });
        }
    }
}
