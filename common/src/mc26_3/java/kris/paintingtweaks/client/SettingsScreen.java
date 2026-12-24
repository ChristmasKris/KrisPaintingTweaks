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
        builder.setSavingRunnable(() -> {
            c.save();
            TweakKeys.saved();
        });
        return builder.build();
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
        category.addEntry(builder.entryBuilder().startKeyCodeField(text(binding.id + ".key"), binding.current())
                .setDefaultValue(InputConstants.UNKNOWN).setAllowMouse(true).setAllowKey(true).setAllowModifiers(false)
                .setKeySaveConsumer(binding::rebind).setKeyTooltipSupplier(code -> {
                    var hint = text(group + ".key.tooltip");
                    var conflict = binding.conflict(code);
                    if (conflict == null) return Optional.of(new Component[]{hint});
                    return Optional.of(new Component[]{hint, Component.translatable(
                            "config.krispaintingtweaks.conflict", conflict).withColor(0xFFAA66)});
                }).build());
        category.addEntry(builder.entryBuilder().startBooleanToggle(text(binding.id + ".mode"), mode)
                .setYesNoTextSupplier(value -> text(group + (value ? ".on" : ".off")))
                .setDefaultValue(false).setTooltip(text(group + ".mode.tooltip")).setSaveConsumer(save).build());
    }
}
