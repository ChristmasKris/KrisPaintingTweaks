package kris.paintingtweaks.client;

import java.util.ArrayList;
import java.util.List;
import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.TooltipDisplay;

/** The key identifies the painting, while its asset selects the actual texture. */
public record ArtMetadata(Identifier id, Identifier asset, int width, int height, Component title, Component artist) {
    public static ArtMetadata from(ItemStack stack) {
        var client = Minecraft.getInstance();
        if (!stack.is(Items.PAINTING) || client == null || !client.isSameThread() || client.level == null) return null;
        var registry = client.level.registryAccess().lookupOrThrow(Registries.PAINTING_VARIANT);
        var holder = PlacementPreview.fixedVariant(stack, registry);
        if (holder == null || !holder.isBound()) return null;
        var variant = holder.value();
        var asset = variant.assetId();
        var id = holder.unwrapKey().map(key -> key.identifier()).orElse(asset);
        int width = variant.width(), height = variant.height();
        if (width <= 0 || height <= 0) return null;
        return new ArtMetadata(id, asset, width, height, variant.title().orElse(null), variant.author().orElse(null));
    }

    private static Component translated(Identifier id, String field) {
        String key = id.toLanguageKey("painting", field);
        return Language.getInstance().has(key) ? Component.translatable(key) : null;
    }

    private static ArtMetadata visible(ItemStack stack) {
        if (!stack.is(Items.PAINTING)) return null;
        var config = PaintingTweaksConfig.get();
        if (!config.tooltipArt || Minecraft.getInstance() == null || !Minecraft.getInstance().isSameThread()) return null;
        if (config.tooltipHold && !TweakKeys.artHeld()) return null;
        if (!stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT).shows(DataComponents.PAINTING_VARIANT)) return null;
        return from(stack);
    }

    public static ArtTooltip tooltip(ItemStack stack) {
        var art = visible(stack);
        if (art == null) return null;
        var config = PaintingTweaksConfig.get();
        var window = Minecraft.getInstance().getWindow();
        int room = Math.min(window.getGuiScaledHeight() - 104, window.getGuiScaledWidth() / 2 - 22);
        if (room < 16) return null;
        int size = Math.min(room, config.tooltipWidth);
        int cap = config.tooltipResolution > 0 ? config.tooltipResolution : (int) Math.ceil(size * window.getGuiScale());
        var texture = ArtCache.get(art.asset, cap);
        if (texture == null) return null;
        float scale = (float) size / Math.max(art.width, art.height);
        return new ArtTooltip(art, texture, Math.max(1, Math.round(art.width * scale)),
                Math.max(1, Math.round(art.height * scale)));
    }

    public static List<Component> lines(ItemStack stack, List<Component> original) {
        if (original.isEmpty()) return original;
        var art = visible(stack);
        if (art == null) return original;
        var config = PaintingTweaksConfig.get();
        var result = new ArrayList<Component>(original.size() + 3);
        result.add(original.get(0));
        if (config.tooltipName) {
            Component displayName = art.title != null ? art.title : Component.literal(art.id.getPath().replace('_', ' '));
            result.add(displayName.copy().withStyle(ChatFormatting.YELLOW));
        }
        if (config.tooltipArtist && art.artist != null) {
            result.add(Component.translatable("art.krispaintingtweaks.author", art.artist).withStyle(ChatFormatting.GRAY));
        }
        if (config.tooltipSize) {
            result.add(Component.translatable("art.krispaintingtweaks.size", art.width, art.height).withStyle(ChatFormatting.GRAY));
        }
        if (config.tooltipId) result.add(Component.literal(art.id.toString()).withStyle(ChatFormatting.DARK_GRAY));

        // Preserve the stack name, lore, advanced details and additions by other mods.
        // Replace the contiguous vanilla painting description only once.
        int end = 1;
        for (; end < original.size(); end++) {
            var line = original.get(end);
            if (line.getContents() instanceof TranslatableContents field && "painting.dimensions".equals(field.getKey())) {
                end++;
                break;
            }
            if (line.getContents() instanceof TranslatableContents key && key.getKey().equals("painting.random")) {
                end++;
                break;
            }
            if (art.title != null && line.getString().equals(art.title.getString())) continue;
            if (art.artist != null && line.getString().equals(art.artist.getString())) continue;
            break;
        }
        var extra = original.subList(end, original.size());
        if (config.tooltipMod) {
            var source = Component.literal(ArtBrand.name(art.id.getNamespace())).withStyle(ChatFormatting.BLUE, ChatFormatting.ITALIC);
            // Preserve an identical source footer already supplied by another mod.
            if (extra.isEmpty() || !source.equals(extra.get(extra.size() - 1))) result.add(source);
        }
        result.addAll(extra);
        return result;
    }
}
