package kris.paintingtweaks.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import kris.paintingtweaks.PaintingRotation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Player.class)
abstract class PaintingInteractionMixin {
    // Let vanilla and loader-level interaction checks and cancellations run first.
    @WrapOperation(method = "interactOn", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;interact(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/InteractionResult;"))
    private InteractionResult krispaintingtweaks$interact(Entity entity, Player player, InteractionHand hand,
                                                          Vec3 point, Operation<InteractionResult> original) {
        var result = original.call(entity, player, hand, point);
        if (result == InteractionResult.PASS && hand == InteractionHand.MAIN_HAND
                && entity instanceof Painting painting && player instanceof ServerPlayer serverPlayer
                && PaintingRotation.cycle(serverPlayer, painting)) {
            return InteractionResult.SUCCESS_SERVER;
        }
        return result;
    }
}
