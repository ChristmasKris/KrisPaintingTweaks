package kris.paintingtweaks.client;

import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;

import java.lang.ref.WeakReference;

// Intercept the local player's click before attacking, changing the held item,
// sending an action packet or attempting to interact with either hand.
public final class InteractionGuard {
    private static WeakReference<Entity> pending;
    private static boolean pendingUse;
    private static ItemStack pendingMap;
    private static Object pendingDesign;
    private static long pendingSince;

    private InteractionGuard() {}

    static void reset() {
        pending = null;
        pendingMap = null;
        pendingDesign = null;
    }

    // Another player can change a painting or replace a map without replacing the entity.
    private static boolean sameContents(Entity target) {
        if (target instanceof ItemFrame frame) return pendingMap != null && ItemStack.matches(pendingMap, frame.getItem());
        return target instanceof Painting painting && pendingDesign == painting.getVariant().value();
    }

    static void input(Minecraft client) {
        if (pending != null && (!(client.hitResult instanceof EntityHitResult hit)
                || pending.get() != hit.getEntity() || !sameContents(hit.getEntity())
                || System.nanoTime() - pendingSince > PaintingTweaksConfig.get().confirmMillis * 1_000_000L
                || !client.isWindowActive() || client.gui.screen() != null)) {
            reset();
        }
    }

    public static boolean prevent(Minecraft client, boolean use, boolean repeat) {
        var player = client.player;
        if (player == null || player.isSpectator() || !(client.hitResult instanceof EntityHitResult hit)) {
            reset();
            return false;
        }
        var target = hit.getEntity();
        var c = PaintingTweaksConfig.get();
        int mode = 0;
        if (target instanceof Painting) {
            if (use && repeat && TweakKeys.brushEnabled(player)) return true;
            if (!use) mode = c.paintingProtection;
        } else if (target instanceof ItemFrame frame && frame.getItem().is(Items.FILLED_MAP)) {
            mode = use ? c.mapRotationProtection : c.mapRemovalProtection;
        }
        if (mode == 0 || !(player.isCreative() ? c.protectCreative : c.protectSurvival)) {
            if (!repeat) reset();
            return false;
        }
        // A held Use key is not a new click and must not rotate the map again.
        if (repeat) return true;
        if (mode == 1) {
            long now = System.nanoTime();
            if (pending != null && pending.get() == target && use == pendingUse && sameContents(target)
                    && now - pendingSince <= c.confirmMillis * 1_000_000L) {
                reset();
                return false;
            }
            pending = new WeakReference<>(target);
            pendingMap = target instanceof ItemFrame frame ? frame.getItem().copy() : null;
            pendingDesign = target instanceof Painting painting ? painting.getVariant().value() : null;
            pendingSince = now;
            pendingUse = use;
        } else {
            reset();
            boolean allowed = switch (mode) {
                case 2 -> player.isShiftKeyDown();
                case 3 -> player.getMainHandItem().isEmpty();
                case 4 -> matches(player, c.protectionItems);
                case 5 -> TweakKeys.guardHeld(player);
                default -> true;
            };
            if (allowed) return false;
        }
        if (c.protectionMessage) {
            var message = switch (mode) {
                case 2 -> Component.translatable("guard.krispaintingtweaks.sneak");
                case 3 -> Component.translatable("guard.krispaintingtweaks.empty");
                case 4 -> Component.translatable("guard.krispaintingtweaks.item", c.protectionItems);
                case 5 -> Component.translatable("guard.krispaintingtweaks.key", TweakKeys.guardKey());
                default -> Component.translatable("guard.krispaintingtweaks.double");
            };
            player.sendOverlayMessage(message);
        }
        if (c.protectionSound) player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.35f, 1.15f);
        return true;
    }

    private static boolean matches(Player player, String ids) {
        var held = player.getMainHandItem();
        if (held.isEmpty()) return false;
        String item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
        for (var part : ids.split(",")) {
            String id = part.trim();
            if (item.equals(id.contains(":") ? id : "minecraft:" + id)) return true;
        }
        return false;
    }
}
