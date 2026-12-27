package kris.paintingtweaks.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import kris.paintingtweaks.client.ArtGraphics;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemRenderer.class)
abstract class ArtSlotsMixin {
    @Inject(method = "tryRenderGuiItem(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;IIII)V",
            at = @At("HEAD"), cancellable = true)
    private void krispaintingtweaks$art(PoseStack gui, LivingEntity holder, Level level, ItemStack stack,
                                        int x, int y, int seed, int depth, CallbackInfo ci) {
        if (ArtGraphics.render(gui, stack, x, y, depth)) ci.cancel();
    }
}
