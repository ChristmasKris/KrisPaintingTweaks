package kris.paintingtweaks.mixin;

import kris.paintingtweaks.PaintingItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Painting.class)
abstract class PaintingDropMixin {
    @Redirect(method = "dropItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/decoration/Painting;spawnAtLocation(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/ItemLike;)Lnet/minecraft/world/entity/item/ItemEntity;"))
    private ItemEntity krispaintingtweaks$drop(Painting painting, ServerLevel world, ItemLike item) {
        if (item == Items.PAINTING && PaintingItems.PRESERVED.get() == painting) {
            return painting.spawnAtLocation(world, PaintingItems.preserved(painting));
        }
        return painting.spawnAtLocation(world, item);
    }
}
