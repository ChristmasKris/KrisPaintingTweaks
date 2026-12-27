package kris.paintingtweaks.mixin.client;

import kris.paintingtweaks.client.ArtMetadata;
import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Optional;

@Mixin(ItemStack.class)
abstract class ArtTooltipMixin {
    @Inject(method = "getTooltipImage", at = @At("RETURN"), cancellable = true)
    private void krispaintingtweaks$image(CallbackInfoReturnable<Optional<TooltipComponent>> result) {
        if (!PaintingTweaksConfig.get().tooltipArt || result.getReturnValue().isPresent()) return;
        var art = ArtMetadata.tooltip((ItemStack) (Object) this);
        if (art != null) result.setReturnValue(Optional.of(art));
    }

    @Inject(method = "getTooltipLines", at = @At("RETURN"), cancellable = true)
    private void krispaintingtweaks$details(CallbackInfoReturnable<List<Component>> result) {
        if (!PaintingTweaksConfig.get().tooltipArt) return;
        var lines = result.getReturnValue();
        var updated = ArtMetadata.lines((ItemStack) (Object) this, lines);
        if (updated != lines) result.setReturnValue(updated);
    }
}
