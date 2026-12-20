package kris.paintingtweaks.mixin.client;

import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.minecraft.world.entity.decoration.Painting;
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
        if (PaintingTweaksConfig.get().showPaintingId && client.player != null
                && !client.showOnlyReducedInfo() && client.crosshairPickEntity instanceof Painting painting) {
            painting.getVariant().unwrapKey().ifPresent(key -> {
                var id = key.location();
                result.getReturnValue().add("Painting ID: " +
                        ("minecraft".equals(id.getNamespace()) ? id.getPath() : id.toString()));
            });
        }
    }
}
