package kris.paintingtweaks.mixin.client;

import kris.paintingtweaks.client.ArtGraphics;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphicsExtractor.class)
abstract class ArtSlotsMixin {
    @Inject(method = {"item(Lnet/minecraft/world/item/ItemStack;III)V",
            "fakeItem(Lnet/minecraft/world/item/ItemStack;III)V"}, at = @At("HEAD"), cancellable = true)
    private void krispaintingtweaks$slot(ItemStack item, int x, int y, int seed, CallbackInfo ci) {
        if (ArtGraphics.draw((GuiGraphicsExtractor) (Object) this, item, x, y, false)) ci.cancel();
    }

    @Inject(method = "item(Lnet/minecraft/world/item/ItemStack;II)V", at = @At("HEAD"), cancellable = true)
    private void krispaintingtweaks$carried(ItemStack item, int x, int y, CallbackInfo ci) {
        if (ArtGraphics.draw((GuiGraphicsExtractor) (Object) this, item, x, y, false)) ci.cancel();
    }
}
