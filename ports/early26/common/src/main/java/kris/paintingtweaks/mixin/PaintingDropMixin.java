package kris.paintingtweaks.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import kris.paintingtweaks.PaintingDrops;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Painting.class)
abstract class PaintingDropMixin {
    // In 26.1 and 26.2 vanilla passes a bare item after checking drops and creative mode.
    @WrapOperation(method = "dropItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/decoration/painting/Painting;spawnAtLocation(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/ItemLike;)Lnet/minecraft/world/entity/item/ItemEntity;"))
    private ItemEntity krispaintingtweaks$preserve(Painting painting, ServerLevel level, ItemLike item,
                                                    Operation<ItemEntity> original) {
        if (item != Items.PAINTING || !PaintingDrops.PRESERVED.isBound() || PaintingDrops.PRESERVED.get() != painting) {
            return original.call(painting, level, item);
        }
        var stack = new ItemStack(item);
        stack.set(DataComponents.PAINTING_VARIANT, painting.getVariant());
        if (painting.hasCustomName()) stack.set(DataComponents.CUSTOM_NAME, painting.getCustomName());
        return painting.spawnAtLocation(level, stack);
    }
}
