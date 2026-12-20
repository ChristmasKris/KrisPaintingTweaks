package kris.paintingtweaks.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import kris.paintingtweaks.PaintingRotation;
import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.item.HangingEntityItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(HangingEntityItem.class)
abstract class PaintingPlacementMixin {
    @WrapOperation(method = "useOn", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean krispaintingtweaks$placePainting(Level level, Entity entity, Operation<Boolean> original, UseOnContext context) {
        if (entity instanceof Painting painting && level instanceof ServerLevel serverLevel
                && context.getPlayer() instanceof ServerPlayer player && PaintingTweaksConfig.get().nonRepeatingPlacement) {
            var stack = context.getItemInHand();
            if (stack.is(Items.PAINTING) && !stack.has(DataComponents.PAINTING_VARIANT)
                    && !stack.has(DataComponents.ENTITY_DATA)) {
                return PaintingRotation.place(serverLevel, player.getUUID(), painting, () -> original.call(level, entity));
            }
        }
        return original.call(level, entity);
    }
}
