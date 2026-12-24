package kris.paintingtweaks.mixin;

import kris.paintingtweaks.PaintingItems;
import kris.paintingtweaks.PlayerActions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import net.minecraft.world.entity.decoration.Painting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(BlockAttachedEntity.class)
abstract class PaintingDamageMixin {
    @Redirect(method = "hurtServer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/decoration/BlockAttachedEntity;dropItem(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;)V"))
    private void krispaintingtweaks$direct(BlockAttachedEntity target, ServerLevel level, Entity breaker,
                                           ServerLevel world, DamageSource damage, float amount) {
        if (target instanceof Painting painting && breaker instanceof ServerPlayer player
                && damage.getDirectEntity() == player && !player.isCreative()
                && !player.isSpectator() && player.mayBuild() && PlayerActions.preserve(player)
                && player.mayInteract(player.serverLevel(), painting.getPos())) {
            var previous = PaintingItems.PRESERVED.get();
            PaintingItems.PRESERVED.set(painting);
            try {
                target.dropItem(level, breaker);
            } finally {
                if (previous == null) PaintingItems.PRESERVED.remove();
                else PaintingItems.PRESERVED.set(previous);
            }
        } else target.dropItem(level, breaker);
    }
}
