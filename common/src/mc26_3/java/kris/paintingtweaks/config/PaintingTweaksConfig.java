package kris.paintingtweaks.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import kris.paintingtweaks.PaintingTweaks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class PaintingTweaksConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger(PaintingTweaks.MOD_ID);
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    private static Path file;
    private static PaintingTweaksConfig instance = new PaintingTweaksConfig();

    public boolean smoothLighting = true;
    public boolean smoothMapLighting = true;
    // The integrated server can read this while the host changes the setting.
    public volatile boolean nonRepeatingPlacement = true;
    public boolean showPaintingId = false;

    // The host enables each action. A modded client can opt out or rebind it locally.
    public volatile boolean cyclePaintings;
    public volatile boolean preservePainting;
    public volatile boolean repeatPainting;
    public volatile boolean cycleEmptyHand = true;
    public volatile boolean cycleSound = true;
    public volatile boolean cycleFeedback;

    public volatile boolean brushCycling;
    public volatile boolean brushDurability;
    public volatile boolean brushParticles;
    public volatile String brushItem = "minecraft:brush";

    // Client-side interaction guards apply only to this player's own clicks.
    public int paintingProtection;
    public int mapRemovalProtection;
    public int mapRotationProtection;
    public String protectionItems = "minecraft:shears";
    public int confirmMillis = 1500;
    public boolean protectSurvival = true;
    public boolean protectCreative = true;
    public boolean protectionMessage = true;
    public boolean protectionSound;

    public boolean inventoryArt;
    public boolean artAspect = true;
    public boolean artFrame;
    public boolean artHotbar = true;
    public boolean artContainers = true;
    public int artResolution;
    public boolean tooltipArt;
    public boolean tooltipHold;
    public boolean tooltipName = true;
    public boolean tooltipArtist = true;
    public boolean tooltipSize = true;
    public boolean tooltipId;
    public boolean tooltipMod;
    public int tooltipResolution;
    public int tooltipWidth = 96;

    public boolean showPaintingDimensions;
    public boolean showFramedMapInfo;
    public boolean mapInfoId = true;
    public boolean mapInfoRotation = true;
    public boolean mapInfoScale = true;
    public boolean mapInfoLocked = true;

    public boolean placementPreview;
    public boolean preview3D = true;
    public boolean previewDimensions = true;
    public boolean previewInvalid = true;
    public boolean previewOffhand = true;
    public int previewColor = 0x68FF68;
    public int previewInvalidColor = 0xFF6868;
    public int previewOpacity = 100;
    public int previewFill = 12;
    public int previewLineWidth = 2;
    public int previewTextScale = 160;
    public int previewLabelOffset = 18;

    // Key bindings themselves live in Minecraft's Controls menu and options.txt.
    public boolean cycleShortcut;
    public boolean preserveShortcut;
    public boolean repeatShortcut;
    public boolean dimensionsToggle;
    public boolean mapsToggle;
    public boolean previewToggle;

    public static PaintingTweaksConfig get() {
        return instance;
    }

    public static void load(Path directory) {
        file = directory.resolve(PaintingTweaks.MOD_ID + ".json");
        if (Files.notExists(file)) {
            instance.save();
            return;
        }
        try (var reader = Files.newBufferedReader(file)) {
            var loaded = JSON.fromJson(reader, PaintingTweaksConfig.class);
            if (loaded == null) throw new JsonParseException("Expected a JSON object");
            loaded.previewColor &= 0xFFFFFF;
            loaded.previewInvalidColor &= 0xFFFFFF;
            loaded.previewOpacity = clamp(loaded.previewOpacity, 1, 100);
            loaded.previewFill = clamp(loaded.previewFill, 0, 100);
            loaded.previewLineWidth = clamp(loaded.previewLineWidth, 1, 8);
            loaded.previewTextScale = clamp(loaded.previewTextScale, 75, 300);
            loaded.previewLabelOffset = clamp(loaded.previewLabelOffset, 8, 90);
            loaded.artResolution = resolution(loaded.artResolution);
            loaded.tooltipResolution = resolution(loaded.tooltipResolution);
            loaded.tooltipWidth = clamp(loaded.tooltipWidth, 32, 200);
            loaded.confirmMillis = clamp(loaded.confirmMillis, 200, 5000);
            loaded.paintingProtection = protection(loaded.paintingProtection);
            loaded.mapRemovalProtection = protection(loaded.mapRemovalProtection);
            loaded.mapRotationProtection = protection(loaded.mapRotationProtection);
            if (!validItems(loaded.brushItem, false)) loaded.brushItem = "minecraft:brush";
            if (!validItems(loaded.protectionItems, true)) loaded.protectionItems = "minecraft:shears";
            instance = loaded;
        } catch (IOException | JsonParseException e) {
            LOGGER.warn("Could not load {}. Keeping current settings and leaving the file intact.", file, e);
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static int protection(int mode) {
        return mode >= 0 && mode <= 5 ? mode : 0;
    }

    private static int resolution(int pixels) {
        return pixels == 16 || pixels == 32 || pixels == 64 || pixels == 128 ? pixels : 0;
    }

    public static boolean validItems(String value, boolean list) {
        if (value == null || value.isBlank() || value.length() > 1024) return false;
        if (!list && value.contains(",")) return false;
        for (String part : value.split(",", -1)) {
            var id = part.trim();
            if (!id.matches("([a-z0-9_.-]+:)?[a-z0-9_./-]+") || id.equals("air") || id.equals("minecraft:air")) return false;
        }
        return true;
    }

    public void save() {
        try {
            Files.createDirectories(file.getParent());
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(temp, JSON.toJson(this) + "\n");
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            LOGGER.error("Could not save {}", file, e);
        }
    }
}
