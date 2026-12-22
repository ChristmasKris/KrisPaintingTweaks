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
