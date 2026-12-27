package kris.paintingtweaks.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import kris.paintingtweaks.client.ArtGraphics;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Hud.class)
abstract class ArtHotbarMixin {
    @WrapOperation(method = "extractSlot", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;item(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;III)V"))
    private void krispaintingtweaks$hotbar(GuiGraphicsExtractor gui, LivingEntity player, ItemStack stack,
                                         int x, int y, int seed, Operation<Void> original) {
        if (!ArtGraphics.draw(gui, stack, x, y, true)) original.call(gui, player, stack, x, y, seed);
    }
}
