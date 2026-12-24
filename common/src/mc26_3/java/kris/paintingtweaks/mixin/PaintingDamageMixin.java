package kris.paintingtweaks.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import kris.paintingtweaks.PaintingDrops;
import kris.paintingtweaks.PlayerActions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import net.minecraft.world.entity.decoration.painting.Painting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockAttachedEntity.class)
abstract class PaintingDamageMixin {
    @WrapOperation(method = "hurtServer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/decoration/BlockAttachedEntity;dropItem(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;)V"))
    private void krispaintingtweaks$directBreak(BlockAttachedEntity target, ServerLevel level, Entity breaker,
                                                Operation<Void> original, ServerLevel damageLevel, DamageSource source, float damage) {
        if (target instanceof Painting painting && breaker instanceof ServerPlayer player
                && source.getDirectEntity() == player && !player.hasInfiniteMaterials()
                && !player.isSpectator() && player.mayBuild() && PlayerActions.preserve(player)
                && player.mayInteract(level, painting.getPos())) {
            ScopedValue.where(PaintingDrops.PRESERVED, painting).run(() -> original.call(target, level, breaker));
        } else {
            original.call(target, level, breaker);
        }
    }
}
