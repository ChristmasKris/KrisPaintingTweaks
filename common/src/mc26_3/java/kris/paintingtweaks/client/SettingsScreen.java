package kris.paintingtweaks.client;

import com.mojang.blaze3d.platform.InputConstants;
import kris.paintingtweaks.config.PaintingTweaksConfig;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Optional;
import java.util.function.Consumer;

import static kris.paintingtweaks.client.TweakKeys.Binding;

// Loaded only from the optional Mod Menu or NeoForge settings integration.
final class SettingsScreen {
    private final PaintingTweaksConfig c = PaintingTweaksConfig.get();
    private final ConfigBuilder builder = ConfigBuilder.create();

    static Screen create(Screen parent) {
        return new SettingsScreen().build(parent);
    }

    private Screen build(Screen parent) {
        builder.setParentScreen(parent).setTitle(text("title")).setAlwaysShowTabs(true);
        var general = builder.getOrCreateCategory(text("general"));
        toggle(general, "lighting", c.smoothLighting, true, v -> c.smoothLighting = v);
        toggle(general, "mapLighting", c.smoothMapLighting, true, v -> c.smoothMapLighting = v);
        toggle(general, "placement", c.nonRepeatingPlacement, true, v -> c.nonRepeatingPlacement = v);
        note(general, "host");
        toggle(general, "cycle", c.cyclePaintings, false, v -> c.cyclePaintings = v);
        toggle(general, "preserve", c.preservePainting, false, v -> c.preservePainting = v);
        toggle(general, "repeat", c.repeatPainting, false, v -> c.repeatPainting = v);
        note(general, "cycleOptions");
        toggle(general, "empty", c.cycleEmptyHand, true, v -> c.cycleEmptyHand = v);
        toggle(general, "sound", c.cycleSound, true, v -> c.cycleSound = v);
        toggle(general, "feedback", c.cycleFeedback, false, v -> c.cycleFeedback = v);

        note(general, "brush.hint");
        toggle(general, "brushCycling", c.brushCycling, false, v -> c.brushCycling = v);
        itemIds(general, "brushItem", c.brushItem, "minecraft:brush", false, v -> c.brushItem = v);
        toggle(general, "brushDurability", c.brushDurability, false, v -> c.brushDurability = v);
        toggle(general, "brushParticles", c.brushParticles, false, v -> c.brushParticles = v);

        var preview = builder.getOrCreateCategory(text("preview.tab"));
        toggle(preview, "preview", c.placementPreview, false, v -> c.placementPreview = v);
        preview.addEntry(builder.entryBuilder().startBooleanToggle(text("shape"), c.preview3D)
                .setYesNoTextSupplier(value -> text(value ? "shape.3d" : "shape.wall"))
                .setDefaultValue(true).setTooltip(text("shape.tooltip")).setSaveConsumer(v -> c.preview3D = v).build());
        toggle(preview, "size", c.previewDimensions, true, v -> c.previewDimensions = v);
        toggle(preview, "offhand", c.previewOffhand, true, v -> c.previewOffhand = v);
        toggle(preview, "invalid", c.previewInvalid, true, v -> c.previewInvalid = v);
        var defaults = new PaintingTweaksConfig();
        color(preview, "validColor", c.previewColor, defaults.previewColor, v -> c.previewColor = v);
        color(preview, "invalidColor", c.previewInvalidColor, defaults.previewInvalidColor, v -> c.previewInvalidColor = v);
        slider(preview, "opacity", c.previewOpacity, defaults.previewOpacity, 1, 100, v -> c.previewOpacity = v);
        slider(preview, "fill", c.previewFill, defaults.previewFill, 0, 100, v -> c.previewFill = v);
        slider(preview, "width", c.previewLineWidth, defaults.previewLineWidth, 1, 8, v -> c.previewLineWidth = v);

        slider(preview, "textScale", c.previewTextScale, defaults.previewTextScale, 75, 300, v -> c.previewTextScale = v);
        slider(preview, "offset", c.previewLabelOffset, defaults.previewLabelOffset, 8, 90, v -> c.previewLabelOffset = v);

        artwork();
        protection();

        var info = builder.getOrCreateCategory(text("debug"));
        note(info, "target");
        toggle(info, "id", c.showPaintingId, false, v -> c.showPaintingId = v);
        toggle(info, "dimensions", c.showPaintingDimensions, false, v -> c.showPaintingDimensions = v);
        toggle(info, "maps", c.showFramedMapInfo, false, v -> c.showFramedMapInfo = v);
        note(info, "fields");
        toggle(info, "mapId", c.mapInfoId, true, v -> c.mapInfoId = v);
        toggle(info, "rotation", c.mapInfoRotation, true, v -> c.mapInfoRotation = v);
        toggle(info, "scale", c.mapInfoScale, true, v -> c.mapInfoScale = v);
        toggle(info, "lock", c.mapInfoLocked, true, v -> c.mapInfoLocked = v);

        var controls = builder.getOrCreateCategory(text("controls"));
        note(controls, "actionKeys");
        binding(controls, Binding.CYCLE_PAINTING, false, c.cycleShortcut, v -> c.cycleShortcut = v);
        binding(controls, Binding.KEEP_PAINTING, false, c.preserveShortcut, v -> c.preserveShortcut = v);
        binding(controls, Binding.REPEAT_PAINTING, false, c.repeatShortcut, v -> c.repeatShortcut = v);
        note(controls, "visualKeys");
        binding(controls, Binding.PREVIEW, true, c.previewToggle, v -> c.previewToggle = v);
        binding(controls, Binding.DIMENSIONS, true, c.dimensionsToggle, v -> c.dimensionsToggle = v);
        binding(controls, Binding.MAPS, true, c.mapsToggle, v -> c.mapsToggle = v);
        note(controls, "hold.keys");
        keyOnly(controls, Binding.ART_HOVER, "artHover");
        keyOnly(controls, Binding.GUARD, "guard");
        builder.setSavingRunnable(() -> {
            c.save();
            TweakKeys.saved();
        });
        return builder.build();
    }

    private void artwork() {
        var art = builder.getOrCreateCategory(text("art.tab"));
        note(art, "art.hint");
        toggle(art, "inventoryArt", c.inventoryArt, false, v -> c.inventoryArt = v);
        resolution(art, "artResolution", c.artResolution, v -> c.artResolution = v);
        toggle(art, "artHotbar", c.artHotbar, true, v -> c.artHotbar = v);
        toggle(art, "artContainers", c.artContainers, true, v -> c.artContainers = v);
        toggle(art, "artAspect", c.artAspect, true, v -> c.artAspect = v);
        toggle(art, "artFrame", c.artFrame, false, v -> c.artFrame = v);
        note(art, "art.hover");
        toggle(art, "tooltipArt", c.tooltipArt, false, v -> c.tooltipArt = v);
        toggle(art, "tooltipHold", c.tooltipHold, false, v -> c.tooltipHold = v);
        resolution(art, "tooltipResolution", c.tooltipResolution, v -> c.tooltipResolution = v);
        art.addEntry(builder.entryBuilder().startIntSlider(text("tooltipWidth"), c.tooltipWidth, 32, 200)
                .setDefaultValue(96).setTextGetter(v -> Component.literal(v + " px"))
                .setTooltip(text("tooltipWidth.tooltip")).setSaveConsumer(v -> c.tooltipWidth = v).build());
        toggle(art, "tooltipName", c.tooltipName, true, v -> c.tooltipName = v);
        toggle(art, "tooltipArtist", c.tooltipArtist, true, v -> c.tooltipArtist = v);
        toggle(art, "tooltipSize", c.tooltipSize, true, v -> c.tooltipSize = v);
        toggle(art, "tooltipId", c.tooltipId, false, v -> c.tooltipId = v);
        toggle(art, "tooltipMod", c.tooltipMod, false, v -> c.tooltipMod = v);
    }

    private void resolution(ConfigCategory category, String name, int value, Consumer<Integer> save) {
        var options = new Integer[]{0, 16, 32, 64, 128};
        category.addEntry(builder.entryBuilder().startSelector(text(name), options, value)
                .setNameProvider(n -> n == 0 ? text("auto") : Component.literal(n + " px"))
                .setDefaultValue(0).setTooltip(text(name + ".tooltip")).setSaveConsumer(save).build());
    }

    private void protection() {
        var guard = builder.getOrCreateCategory(text("guard.tab"));
        note(guard, "guard.hint");
        guardMode(guard, "paintingProtection", c.paintingProtection, v -> c.paintingProtection = v);
        guardMode(guard, "mapRemovalProtection", c.mapRemovalProtection, v -> c.mapRemovalProtection = v);
        guardMode(guard, "mapRotationProtection", c.mapRotationProtection, v -> c.mapRotationProtection = v);
        note(guard, "guard.options");
        guard.addEntry(builder.entryBuilder().startIntSlider(text("confirmMillis"), c.confirmMillis / 100, 2, 50)
                .setDefaultValue(15).setTextGetter(v -> Component.literal((v / 10) + "." + (v % 10) + " s"))
                .setTooltip(text("confirmMillis.tooltip")).setSaveConsumer(v -> c.confirmMillis = v * 100).build());
        itemIds(guard, "protectionItems", c.protectionItems, "minecraft:shears", true, v -> c.protectionItems = v);
        toggle(guard, "protectSurvival", c.protectSurvival, true, v -> c.protectSurvival = v);
        toggle(guard, "protectCreative", c.protectCreative, true, v -> c.protectCreative = v);
        toggle(guard, "protectionMessage", c.protectionMessage, true, v -> c.protectionMessage = v);
        toggle(guard, "protectionSound", c.protectionSound, false, v -> c.protectionSound = v);
    }

    private void guardMode(ConfigCategory category, String name, int value, Consumer<Integer> save) {
        var modes = new Integer[]{0, 1, 2, 3, 4, 5};
        category.addEntry(builder.entryBuilder().startSelector(text(name), modes, value)
                .setNameProvider(n -> text("guard.mode." + n))
                .setDefaultValue(0).setTooltip(text(name + ".tooltip")).setSaveConsumer(save).build());
    }

    private void itemIds(ConfigCategory category, String name, String value, String reset, boolean list, Consumer<String> save) {
        category.addEntry(builder.entryBuilder().startStrField(text(name), value)
                .setDefaultValue(reset).setTooltip(text(name + ".tooltip"))
                .setErrorSupplier(v -> PaintingTweaksConfig.validItems(v, list)
                        ? Optional.empty() : Optional.of(text(list ? "invalidList" : "invalidItem")))
                .setSaveConsumer(v -> save.accept(v.trim())).build());
    }

    private static Component text(String name) {
        return Component.translatable("config.krispaintingtweaks." + name);
    }

    private void note(ConfigCategory category, String name) {
        category.addEntry(builder.entryBuilder().startTextDescription(text(name).copy().withColor(0xADD6EB)).build());
    }

    private void toggle(ConfigCategory category, String name, boolean value, boolean reset, Consumer<Boolean> save) {
        category.addEntry(builder.entryBuilder().startBooleanToggle(text(name), value)
                .setDefaultValue(reset).setTooltip(text(name + ".tooltip")).setSaveConsumer(save).build());
    }

    private void color(ConfigCategory category, String name, int value, int reset, Consumer<Integer> save) {
        category.addEntry(builder.entryBuilder().startColorField(text(name), value)
                .setAlphaMode(false).setDefaultValue(reset).setTooltip(text(name + ".tooltip"))
                .setSaveConsumer(v -> save.accept(v & 0xFFFFFF)).build());
    }

    private void slider(ConfigCategory category, String name, int value, int reset, int min, int max,
                        Consumer<Integer> save) {
        category.addEntry(builder.entryBuilder().startIntSlider(text(name), value, min, max)
                .setTextGetter(n -> Component.literal(n + (max >= 100 ? "%" : " px")))
                .setDefaultValue(reset).setTooltip(text(name + ".tooltip")).setSaveConsumer(save).build());
    }

    private void binding(ConfigCategory category, Binding binding, boolean visual,
                         boolean mode, Consumer<Boolean> save) {
        String group = visual ? "visual" : "action";
        keyOnly(category, binding, group);
        category.addEntry(builder.entryBuilder().startBooleanToggle(text(binding.id + ".mode"), mode)
                .setYesNoTextSupplier(value -> text(group + (value ? ".on" : ".off")))
                .setDefaultValue(false).setTooltip(text(group + ".mode.tooltip")).setSaveConsumer(save).build());
    }

    private void keyOnly(ConfigCategory category, Binding binding, String group) {
        category.addEntry(builder.entryBuilder().startKeyCodeField(text(binding.id + ".key"), binding.current())
                .setDefaultValue(InputConstants.UNKNOWN).setAllowMouse(true).setAllowKey(true).setAllowModifiers(false)
                .setKeySaveConsumer(binding::rebind).setKeyTooltipSupplier(code -> {
                    var hint = text(group + ".key.tooltip");
                    var conflict = binding.conflict(code);
                    if (conflict == null) return Optional.of(new Component[]{hint});
                    return Optional.of(new Component[]{hint, Component.translatable(
                            "config.krispaintingtweaks.conflict", conflict).withColor(0xFFAA66)});
                }).build());
    }
}
