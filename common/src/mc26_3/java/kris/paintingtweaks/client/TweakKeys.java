package kris.paintingtweaks.client;

import com.mojang.blaze3d.platform.InputConstants;
import kris.paintingtweaks.ActionPacket;
import kris.paintingtweaks.PaintingTweaks;
import kris.paintingtweaks.PaintingRotation;
import kris.paintingtweaks.PlayerActions;
import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import java.lang.ref.WeakReference;
import java.util.function.Consumer;

import static kris.paintingtweaks.ActionPacket.*;

public final class TweakKeys {
    public static final Identifier GROUP = Identifier.fromNamespaceAndPath(PaintingTweaks.MOD_ID, "decorating");
    public enum Binding {
        CYCLE_PAINTING("cycle"), KEEP_PAINTING("preserve"), REPEAT_PAINTING("repeat"),
        DIMENSIONS("dimensions"), MAPS("maps"), PREVIEW("preview"),
        GUARD("guard"), ART_HOVER("artHover");

        final String id;
        private KeyMapping key;
        private boolean toggled;

        Binding(String id) {
            this.id = id;
        }

        InputConstants.Key current() {
            return key == null ? InputConstants.UNKNOWN : InputConstants.getKey(key.saveString());
        }

        Component conflict(InputConstants.Key code) {
            if (!InputConstants.UNKNOWN.equals(code)) {
                for (var other : Minecraft.getInstance().options.keyMappings) {
                    if (other != key && other.matches(code)) return Component.translatable(other.getName());
                }
            }
            return null;
        }

        void rebind(InputConstants.Key code) {
            if (key != null && !current().equals(code)) {
                key.setKey(code);
                key.setDown(false);
            }
        }

        private boolean bound() {
            return key != null && !key.isUnbound();
        }

        private boolean visible(boolean toggle) {
            return !bound() || (toggle ? toggled : key.isDown());
        }

        private boolean pressed() {
            boolean clicked = false;
            if (key != null) while (key.consumeClick()) clicked = true;
            return bound() && clicked;
        }

        private void visual(boolean enabled, boolean toggle) {
            if (pressed() && enabled && toggle) toggled = !toggled;
        }

        private boolean held(Player player, boolean shortcut) {
            return !bound() ? player.isShiftKeyDown() : !shortcut && key.isDown();
        }
    }

    private static WeakReference<Player> session = new WeakReference<>(null);
    private static int allowed;
    private static int queryDelay;
    private static byte shortcut;
    private static boolean cycling;

    private TweakKeys() {}

    public static void register(KeyMapping.Category category, Consumer<KeyMapping> registrar) {
        for (var binding : Binding.values()) {
            binding.key = new KeyMapping("key.krispaintingtweaks." + binding.id,
                    InputConstants.UNKNOWN.getType(), InputConstants.UNKNOWN.getValue(), category);
            registrar.accept(binding.key);
        }
    }

    // Inventory screens consume key events before normal in-game mappings. Poll the
    // current key only while inspecting a painting with a modifier-only tooltip.
    public static boolean artHeld() {
        if (!Minecraft.getInstance().isWindowActive()) return false;
        if (!Binding.ART_HOVER.bound()) {
            return keyboardDown(InputConstants.KEY_LSHIFT) || keyboardDown(InputConstants.KEY_RSHIFT);
        }
        var binding = Binding.ART_HOVER.current();
        int code = binding.getValue();
        if (binding.getType() == InputConstants.Type.MOUSE) {
            return (org.lwjgl.sdl.SDLMouse.SDL_GetMouseState(null, null) & (1 << (code - 1))) != 0;
        }
        return keyboardDown(code);
    }

    private static boolean keyboardDown(int code) {
        return code >= 0 && code < 512 && InputConstants.isKeyDown(code);
    }

    static boolean guardHeld(Player player) {
        return Binding.GUARD.held(player, false);
    }

    static Component guardKey() {
        var binding = Binding.GUARD;
        return (binding.bound() ? binding.key : Minecraft.getInstance().options.keyShift).getTranslatedKeyMessage();
    }

    public static boolean dimensions() {
        var c = PaintingTweaksConfig.get();
        return c.showPaintingDimensions && Binding.DIMENSIONS.visible(c.dimensionsToggle);
    }

    public static boolean maps() {
        var c = PaintingTweaksConfig.get();
        return c.showFramedMapInfo && Binding.MAPS.visible(c.mapsToggle);
    }

    public static boolean preview() {
        var c = PaintingTweaksConfig.get();
        return c.placementPreview && Binding.PREVIEW.visible(c.previewToggle);
    }

    public static void permissions(Player player, byte flags) {
        if (player == session.get()) allowed = flags & (CYCLE | REPEAT | PRESERVE | ALLOW_PAINTING | BRUSH);
    }

    static void saved() {
        var client = Minecraft.getInstance();
        InteractionGuard.reset();
        KeyMapping.resetMapping();
        client.options.save();
        for (var binding : Binding.values()) binding.toggled = false;
        var server = client.getSingleplayerServer();
        if (server != null) server.execute(() -> PlayerActions.updateHost(server));
        queryDelay = 0;
    }

    private static boolean canCycle(Player player) {
        var stack = player.getMainHandItem();
        return stack.isEmpty() || ((allowed & ALLOW_PAINTING) != 0
                && !PaintingTweaksConfig.get().cycleEmptyHand && stack.is(Items.PAINTING));
    }

    // Runs in vanilla's in-game input loop, never while typing or browsing settings.
    public static void input(Minecraft mc, Runnable use, Runnable attack) {
        var player = mc.player;
        if (player == null || mc.getConnection() == null) return;
        InteractionGuard.input(mc);
        if (session.get() != player) {
            InteractionGuard.reset();
            session = new WeakReference<>(player);
            allowed = 0;
            queryDelay = 0;
            for (var binding : Binding.values()) binding.toggled = false;
        }
        if (queryDelay >= 0 && queryDelay-- == 0) {
            if (ActionClient.available()) ActionClient.send(new ActionPacket(QUERY));
            else queryDelay = 20;
        }

        var c = PaintingTweaksConfig.get();
        Binding.GUARD.pressed();
        Binding.ART_HOVER.pressed();
        Binding.DIMENSIONS.visual(c.showPaintingDimensions, c.dimensionsToggle);
        Binding.MAPS.visual(c.showFramedMapInfo, c.mapsToggle);
        Binding.PREVIEW.visual(c.placementPreview, c.previewToggle);
        boolean cycle = Binding.CYCLE_PAINTING.pressed() && c.cyclePaintings && c.cycleShortcut;
        boolean keep = Binding.KEEP_PAINTING.pressed() && c.preservePainting && c.preserveShortcut;
        boolean repeat = Binding.REPEAT_PAINTING.pressed() && c.repeatPainting && c.repeatShortcut;
        if (!(cycle || keep || repeat) || allowed == 0 || player.isSpectator() || player.isUsingItem()
                || mc.hitResult == null || mc.gui.screen() != null || !mc.isWindowActive()) return;

        if (mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Painting) {
            if (cycle && canCycle(player)) shortcut = CYCLE;
            else if (keep && !player.isCreative()) shortcut = PRESERVE;
        } else if (repeat && mc.hitResult.getType() == HitResult.Type.BLOCK) {
            var item = player.getMainHandItem();
            if (item.isEmpty()) item = player.getOffhandItem();
            if (item.is(Items.PAINTING) && !item.has(DataComponents.PAINTING_VARIANT)
                    && !item.has(DataComponents.ENTITY_DATA)) shortcut = REPEAT;
        }
        try {
            if ((allowed & shortcut) != 0) {
                if (shortcut == PRESERVE) attack.run();
                else use.run();
            }
        } finally {
            shortcut = 0;
        }
    }

    // A key never triggers an action by itself on the server. The normal packet
    // still selects the target and passes through vanilla and loader checks.
    public static void before(Player player, byte action) {
        cycling = false;
        if (session.get() != player) return;
        if (action == CYCLE && brushEnabled(player)) action = BRUSH;
        if ((allowed & action) == 0) return;
        var c = PaintingTweaksConfig.get();
        boolean active = switch (action) {
            case BRUSH -> true;
            case CYCLE -> c.cyclePaintings && canCycle(player)
                    && (shortcut == CYCLE || Binding.CYCLE_PAINTING.held(player, c.cycleShortcut));
            case PRESERVE -> c.preservePainting
                    && (shortcut == PRESERVE || Binding.KEEP_PAINTING.held(player, c.preserveShortcut));
            case REPEAT -> c.repeatPainting
                    && (shortcut == REPEAT || Binding.REPEAT_PAINTING.held(player, c.repeatShortcut));
            default -> false;
        };
        if (active) {
            ActionClient.send(new ActionPacket(action));
            cycling = action == CYCLE || action == BRUSH;
        }
    }

    static boolean brushEnabled(Player player) {
        return (allowed & BRUSH) != 0 && PaintingRotation.isBrush(player.getMainHandItem());
    }

    public static boolean consumingUse() {
        return cycling;
    }
}
