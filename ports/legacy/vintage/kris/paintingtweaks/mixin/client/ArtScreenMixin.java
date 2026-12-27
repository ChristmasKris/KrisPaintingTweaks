package kris.paintingtweaks.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import kris.paintingtweaks.client.ArtMetadata;
import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
abstract class ArtScreenMixin {
    @Inject(method = "renderTooltip(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemStack;II)V",
            at = @At("HEAD"), cancellable = true)
    private void krispaintingtweaks$preview(PoseStack gui, ItemStack stack, int x, int y, CallbackInfo ci) {
        if (!PaintingTweaksConfig.get().tooltipArt) return;
        var art = ArtMetadata.tooltip(stack);
        if (art != null && art.draw((Screen) (Object) this, gui, stack, x, y)) ci.cancel();
    }
}
