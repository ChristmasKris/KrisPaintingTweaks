package kris.paintingtweaks.mixin.client;

import kris.paintingtweaks.ActionPacket;
import kris.paintingtweaks.client.TweakKeys;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
abstract class ActionUseMixin {
    @Inject(method = "interact", at = @At("HEAD"))
    private void krispaintingtweaks$cycle(Player player, Entity entity, EntityHitResult hit, InteractionHand hand,
                                          CallbackInfoReturnable<InteractionResult> cir) {
        if (hand == InteractionHand.MAIN_HAND && entity instanceof Painting) {
            TweakKeys.before(player, ActionPacket.CYCLE);
        }
    }

    @Inject(method = "interact", at = @At("RETURN"), cancellable = true)
    private void krispaintingtweaks$consume(Player player, Entity entity, EntityHitResult hit, InteractionHand hand,
                                            CallbackInfoReturnable<InteractionResult> cir) {
        if (hand == InteractionHand.MAIN_HAND && entity instanceof Painting && TweakKeys.consumingUse()
                && cir.getReturnValue() == InteractionResult.PASS) {
            cir.setReturnValue(InteractionResult.SUCCESS);
        }
    }

    @Inject(method = "attack", at = @At("HEAD"))
    private void krispaintingtweaks$keep(Player player, Entity entity, CallbackInfo ci) {
        if (entity instanceof Painting) TweakKeys.before(player, ActionPacket.PRESERVE);
    }

    @Inject(method = "useItemOn", at = @At("HEAD"))
    private void krispaintingtweaks$repeat(LocalPlayer player, InteractionHand hand, BlockHitResult hit,
                                           CallbackInfoReturnable<InteractionResult> cir) {
        if (player.getItemInHand(hand).is(Items.PAINTING)) TweakKeys.before(player, ActionPacket.REPEAT);
    }
}
