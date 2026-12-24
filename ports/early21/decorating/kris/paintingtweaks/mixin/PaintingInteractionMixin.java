package kris.paintingtweaks.mixin;

import kris.paintingtweaks.PaintingRotation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Player.class)
abstract class PaintingInteractionMixin {
    @Redirect(method = "interactOn", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;interact(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;"))
    private InteractionResult krispaintingtweaks$interact(Entity target, Player player, InteractionHand hand) {
        var result = target.interact(player, hand);
        if (result == InteractionResult.PASS && hand == InteractionHand.MAIN_HAND
                && target instanceof Painting painting && player instanceof ServerPlayer serverPlayer
                && PaintingRotation.cycle(serverPlayer, painting)) {
            return InteractionResult.SUCCESS_SERVER;
        }
        return result;
    }
}
