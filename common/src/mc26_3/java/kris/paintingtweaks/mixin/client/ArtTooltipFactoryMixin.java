package kris.paintingtweaks.mixin.client;

import kris.paintingtweaks.client.ArtTooltip;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientTooltipComponent.class)
interface ArtTooltipFactoryMixin {
    @Inject(method = "create(Lnet/minecraft/world/inventory/tooltip/TooltipComponent;)Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipComponent;",
            at = @At("HEAD"), cancellable = true)
    private static void krispaintingtweaks$create(TooltipComponent data,
                                                 CallbackInfoReturnable<ClientTooltipComponent> result) {
        if (data instanceof ArtTooltip art) result.setReturnValue(art);
    }
}
