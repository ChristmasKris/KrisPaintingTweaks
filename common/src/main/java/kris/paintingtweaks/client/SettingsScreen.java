package kris.paintingtweaks.client;

import kris.paintingtweaks.config.PaintingTweaksConfig;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

// Only loaded when both optional UI mods are installed.
final class SettingsScreen {
    private static final String KEY = "config.krispaintingtweaks.";

    static Screen create(Screen parent) {
        var config = PaintingTweaksConfig.get();
        var defaults = new PaintingTweaksConfig();
        var builder = ConfigBuilder.create().setParentScreen(parent)
                .setTitle(Component.translatable(KEY + "title"));
        var category = builder.getOrCreateCategory(Component.translatable(KEY + "general"));
        var entries = builder.entryBuilder();
        category.addEntry(entries.startBooleanToggle(Component.translatable(KEY + "lighting"), config.smoothLighting)
                .setDefaultValue(defaults.smoothLighting)
                .setTooltip(Component.translatable(KEY + "lighting.tooltip"))
                .setSaveConsumer(value -> config.smoothLighting = value).build());
        category.addEntry(entries.startBooleanToggle(Component.translatable(KEY + "mapLighting"), config.smoothMapLighting)
                .setDefaultValue(defaults.smoothMapLighting)
                .setTooltip(Component.translatable(KEY + "mapLighting.tooltip"))
                .setSaveConsumer(value -> config.smoothMapLighting = value).build());
        category.addEntry(entries.startBooleanToggle(Component.translatable(KEY + "placement"), config.nonRepeatingPlacement)
                .setDefaultValue(defaults.nonRepeatingPlacement)
                .setTooltip(Component.translatable(KEY + "placement.tooltip"))
                .setSaveConsumer(value -> config.nonRepeatingPlacement = value).build());
        category.addEntry(entries.startBooleanToggle(Component.translatable(KEY + "id"), config.showPaintingId)
                .setDefaultValue(defaults.showPaintingId)
                .setTooltip(Component.translatable(KEY + "id.tooltip"))
                .setSaveConsumer(value -> config.showPaintingId = value).build());
        builder.setSavingRunnable(config::save);
        return builder.build();
    }
}
