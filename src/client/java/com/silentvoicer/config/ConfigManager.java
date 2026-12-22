package com.silentvoicer.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonParseException;
import com.google.gson.JsonDeserializer;
import com.silentvoicer.SilentVoicerClient;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.List;

public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting().disableHtmlEscaping()
            .registerTypeAdapter(PhraseCategory.class, (JsonDeserializer<PhraseCategory>) (json, type, context) -> {
                if (json.isJsonNull()) {
                    return null;
                }
                if (!json.isJsonPrimitive() || !json.getAsJsonPrimitive().isString()) {
                    throw new JsonParseException("Invalid phrase category: " + json
                            + " (expected always, target, block or entity).");
                }
                try {
                    return PhraseCategory.fromConfigName(json.getAsString());
                } catch (IllegalArgumentException e) {
                    throw new JsonParseException(e.getMessage(), e);
                }
            })
            .create();
    private static final String FILE_NAME = "silentvoicer.json";
    private static final String DEFAULT_RESOURCE = "/assets/silentvoicer/default_config.json";

    private static SilentVoicerConfig config = new SilentVoicerConfig();
    private static Path configPath;
    private static boolean loadFailed;

    private ConfigManager() {
    }

    public static void initialize() {
        configPath = FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
        try {
            if (Files.notExists(configPath)) {
                Files.createDirectories(configPath.getParent());
                copyDefaultFile();
                SilentVoicerClient.LOGGER.info("Created default config at {}", configPath);
            }
            config = readAndValidate(configPath);
            loadFailed = false;
            SilentVoicerClient.LOGGER.info("Loaded config from {}", configPath);
        } catch (Exception e) {
            SilentVoicerClient.LOGGER.error("Could not load {}; using built-in defaults for this session.", configPath, e);
            config = loadBuiltInDefaults();
            loadFailed = true;
        }
    }

    public static SilentVoicerConfig get() {
        return config;
    }

    public static Path path() {
        return configPath;
    }

    /** True when the startup config failed to load and defaults are only a session fallback. */
    public static boolean hasLoadFailure() {
        return loadFailed;
    }

    public static void setCancelOnDamage(boolean value) throws IOException {
        boolean previous = config.cancelOnDamage;
        config.cancelOnDamage = value;
        try {
            save();
        } catch (IOException e) {
            config.cancelOnDamage = previous;
            throw e;
        }
    }

    public static void setShowCategoryTooltips(boolean value) throws IOException {
        boolean previous = config.showCategoryTooltips;
        config.showCategoryTooltips = value;
        try {
            save();
        } catch (IOException e) {
            config.showCategoryTooltips = previous;
            throw e;
        }
    }

    public static void setWorldBackdropOpacity(int value) {
        config.worldBackdropOpacity = clampOpacity(value);
    }

    public static void setInventoryBackdropOpacity(int value) {
        config.inventoryBackdropOpacity = clampOpacity(value);
    }

    public static void setWorldSurfaceOpacity(int value) {
        config.worldSurfaceOpacity = clampOpacity(value);
    }

    public static void setInventorySurfaceOpacity(int value) {
        config.inventorySurfaceOpacity = clampOpacity(value);
    }

    private static int clampOpacity(int value) {
        return Math.max(0, Math.min(100, value));
    }

    /** Re-reads the on-disk config; the live config changes only after parse and validation succeed. */
    public static void reloadFromDisk() throws IOException {
        try {
            SilentVoicerConfig loaded = readAndValidate(configPath);
            config = loaded;
            loadFailed = false;
            SilentVoicerClient.LOGGER.info("Reloaded config from {}", configPath);
        } catch (IOException e) {
            SilentVoicerClient.LOGGER.error("Could not reload {}; keeping current in-memory config.", configPath, e);
            throw e;
        } catch (RuntimeException e) {
            SilentVoicerClient.LOGGER.error("Could not reload {}; keeping current in-memory config.", configPath, e);
            throw new IOException(e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage(), e);
        }
    }

    /** Applies an edited phrase list, validating the whole list before mutating the live config. */
    public static void replacePhrases(WheelContext context, List<Phrase> replacement) throws IOException {
        if (context == null || replacement == null) {
            throw new IOException("Wheel context and phrase list are required.");
        }
        List<Phrase> copy = List.copyOf(replacement);
        validatePhrases(copy, context == WheelContext.WORLD ? "wheels.world" : "wheels.inventory");
        List<Phrase> current = config.phrases(context);
        List<Phrase> previous = List.copyOf(current);
        current.clear();
        current.addAll(copy);
        try {
            save();
        } catch (IOException e) {
            current.clear();
            current.addAll(previous);
            throw e;
        }
    }

    public static void save() throws IOException {
        if (loadFailed) {
            SilentVoicerClient.LOGGER.warn("Skipped config save: the config failed to load; changes are session-only.");
            return;
        }
        try {
            writeConfigAtomically();
            SilentVoicerClient.LOGGER.info("Saved config to {}", configPath);
        } catch (IOException e) {
            SilentVoicerClient.LOGGER.error("Failed to save config to {}", configPath, e);
            throw e;
        }
    }

    private static void writeConfigAtomically() throws IOException {
        Path parent = configPath.getParent();
        Path temp = configPath.resolveSibling(configPath.getFileName() + ".tmp");
        Files.createDirectories(parent);
        try {
            Files.writeString(temp, GSON.toJson(config), StandardCharsets.UTF_8);
            try (FileChannel channel = FileChannel.open(temp, StandardOpenOption.WRITE)) {
                channel.force(true);
            }
            try {
                Files.move(temp, configPath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                SilentVoicerClient.LOGGER.warn("Atomic config move is not supported; falling back to replace: {}", e.getMessage());
                Files.move(temp, configPath, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            try {
                Files.deleteIfExists(temp);
            } catch (IOException cleanupFailure) {
                e.addSuppressed(cleanupFailure);
            }
            throw e;
        }
    }

    private static void copyDefaultFile() throws IOException {
        try (InputStream in = ConfigManager.class.getResourceAsStream(DEFAULT_RESOURCE)) {
            if (in == null) {
                throw new IOException("Missing default config resource: " + DEFAULT_RESOURCE);
            }
            Files.copy(in, configPath);
        }
    }

    static SilentVoicerConfig readAndValidate(Path path) throws IOException {
        String json = Files.readString(path, StandardCharsets.UTF_8);
        SilentVoicerConfig parsed = GSON.fromJson(json, SilentVoicerConfig.class);
        if (parsed != null) {
            JsonElement element = JsonParser.parseString(json);
            if (element.isJsonObject()) {
                migrateGlobalOpacity(element.getAsJsonObject(), parsed);
            }
        }
        validate(parsed);
        return parsed;
    }

    /** Old configs had two global opacity values; use them for both contexts when new fields are absent. */
    private static void migrateGlobalOpacity(JsonObject root, SilentVoicerConfig target) {
        if (root.has("wheelBackgroundOpacity")) {
            int legacy = root.get("wheelBackgroundOpacity").getAsInt();
            if (!root.has("worldBackdropOpacity")) {
                target.worldBackdropOpacity = legacy;
            }
            if (!root.has("inventoryBackdropOpacity")) {
                target.inventoryBackdropOpacity = legacy;
            }
        }
        if (root.has("wheelSurfaceOpacity")) {
            int legacy = root.get("wheelSurfaceOpacity").getAsInt();
            if (!root.has("worldSurfaceOpacity")) {
                target.worldSurfaceOpacity = legacy;
            }
            if (!root.has("inventorySurfaceOpacity")) {
                target.inventorySurfaceOpacity = legacy;
            }
        }
    }

    private static SilentVoicerConfig loadBuiltInDefaults() {
        try (InputStream in = ConfigManager.class.getResourceAsStream(DEFAULT_RESOURCE)) {
            if (in == null) {
                throw new IOException("Missing default config resource: " + DEFAULT_RESOURCE);
            }
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                SilentVoicerConfig parsed = GSON.fromJson(reader, SilentVoicerConfig.class);
                validate(parsed);
                return parsed;
            }
        } catch (Exception e) {
            SilentVoicerClient.LOGGER.error("Could not load built-in defaults; starting with empty phrase lists.", e);
            SilentVoicerConfig fallback = new SilentVoicerConfig();
            fallback.cancelOnDamage = true;
            return fallback;
        }
    }

    private static void validate(SilentVoicerConfig candidate) throws IOException {
        if (candidate == null) {
            throw new IOException("Config is empty.");
        }
        if (candidate.schemaVersion != 1) {
            throw new IOException("Unsupported schemaVersion: " + candidate.schemaVersion);
        }
        if (candidate.wheels == null) {
            throw new IOException("Missing 'wheels'.");
        }
        candidate.worldBackdropOpacity = clampOpacity(candidate.worldBackdropOpacity);
        candidate.inventoryBackdropOpacity = clampOpacity(candidate.inventoryBackdropOpacity);
        candidate.worldSurfaceOpacity = clampOpacity(candidate.worldSurfaceOpacity);
        candidate.inventorySurfaceOpacity = clampOpacity(candidate.inventorySurfaceOpacity);
        validatePhrases(candidate.wheels.world, "wheels.world");
        validatePhrases(candidate.wheels.inventory, "wheels.inventory");
    }

    private static void validatePhrases(List<Phrase> phrases, String name) throws IOException {
        if (phrases == null) {
            throw new IOException("Missing " + name + ".");
        }
        for (int i = 0; i < phrases.size(); i++) {
            Phrase phrase = phrases.get(i);
            if (phrase == null) {
                throw new IOException(name + "[" + i + "] is null.");
            }
            if (phrase.displayName() == null || phrase.displayName().isBlank()) {
                throw new IOException(name + "[" + i + "].displayName is empty.");
            }
            if (phrase.icon() == null || phrase.icon().isBlank()) {
                throw new IOException(name + "[" + i + "].icon is empty.");
            }
            if (phrase.template() == null || phrase.template().isBlank()) {
                throw new IOException(name + "[" + i + "].template is empty.");
            }
            if (phrase.category() == PhraseCategory.ALWAYS && phrase.usesTargetVariables()) {
                throw new IOException(name + "[" + i + "].category 'always' cannot use target variables;"
                        + " use 'target', 'block' or 'entity'.");
            }
            if (name.equals("wheels.world") && phrase.usesItemVariables()) {
                throw new IOException(name + "[" + i + "] uses item variables;"
                        + " item variables are only available in wheels.inventory.");
            }
        }
    }
}
