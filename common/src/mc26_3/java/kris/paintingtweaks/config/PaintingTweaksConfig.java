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
            loaded.previewOpacity = Math.clamp(loaded.previewOpacity, 1, 100);
            loaded.previewFill = Math.clamp(loaded.previewFill, 0, 100);
            loaded.previewLineWidth = Math.clamp(loaded.previewLineWidth, 1, 8);
            loaded.previewTextScale = Math.clamp(loaded.previewTextScale, 75, 300);
            loaded.previewLabelOffset = Math.clamp(loaded.previewLabelOffset, 8, 90);
            instance = loaded;
        } catch (IOException | JsonParseException e) {
            LOGGER.warn("Could not load {}. Keeping current settings and leaving the file intact.", file, e);
        }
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
