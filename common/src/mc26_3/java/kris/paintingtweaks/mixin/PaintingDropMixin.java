package kris.paintingtweaks.mixin;

import kris.paintingtweaks.PaintingDrops;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Painting.class)
abstract class PaintingDropMixin {
    @ModifyArg(method = "dropItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/decoration/painting/Painting;spawnAtLocation(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/entity/item/ItemEntity;"), index = 1)
    private ItemStack krispaintingtweaks$preserve(ItemStack stack) {
        var painting = (Painting) (Object) this;
        // Modify only the stack vanilla decided to drop. Keep its count and custom name.
        if (PaintingDrops.PRESERVED.isBound() && PaintingDrops.PRESERVED.get() == painting
                && stack.is(Items.PAINTING)) {
            stack.set(DataComponents.PAINTING_VARIANT, painting.getVariant());
        }
        return stack;
    }
}
