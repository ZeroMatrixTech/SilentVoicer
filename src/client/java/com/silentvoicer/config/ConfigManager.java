package com.silentvoicer.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonParseException;
import com.google.gson.JsonDeserializer;
import com.silentvoicer.SilentVoicerClient;
import com.silentvoicer.chat.CustomShareLinks;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder()
            .setExclusionStrategies(ExtensionFields.EXCLUDE)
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
    private static final String ENGLISH_RESOURCE = "/assets/silentvoicer/default_config_en_us.json";
    private static final Pattern CUSTOM_ID = Pattern.compile("[a-z0-9_]{1,32}");
    private static final Pattern BRACED_TOKEN = Pattern.compile("\\{([^{}]*)}");

    private static SilentVoicerConfig config = new SilentVoicerConfig();
    private static Path configPath;
    private enum LoadFailure { STARTUP, RELOAD }

    private static LoadFailure loadFailure;

    private ConfigManager() {
    }

    public static void initialize() {
        initialize("zh_cn");
    }

    /** Language only chooses the initial file. Once created, every phrase belongs to the player. */
    public static void initialize(String languageCode) {
        initialize(FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME), languageCode);
    }

    static void initialize(Path path) {
        initialize(path, null);
    }

    static void initialize(Path path, String languageCode) {
        configPath = path;
        try {
            if (Files.notExists(configPath)) {
                Files.createDirectories(configPath.getParent());
                copyDefaultFile("en_us".equalsIgnoreCase(languageCode) ? ENGLISH_RESOURCE : DEFAULT_RESOURCE);
                SilentVoicerClient.LOGGER.info("Created default config at {}", configPath);
            }
            config = readAndValidate(configPath);
            loadFailure = null;
            SilentVoicerClient.LOGGER.info("Loaded config from {}", configPath);
        } catch (Exception e) {
            SilentVoicerClient.LOGGER.error("Could not load {}; using built-in defaults for this session.", configPath, e);
            config = loadBuiltInDefaults();
            loadFailure = LoadFailure.STARTUP;
        }
    }

    public static SilentVoicerConfig get() {
        return config;
    }

    public static Path path() {
        return configPath;
    }

    /** Keep the disk file untouched until it loads successfully again. */
    public static boolean hasLoadFailure() {
        return loadFailure != null;
    }

    public static boolean hasReloadFailure() {
        return loadFailure == LoadFailure.RELOAD;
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

    public static void setShowJoinHint(boolean value) throws IOException {
        boolean previous = config.showJoinHint;
        config.showJoinHint = value;
        try {
            save();
        } catch (IOException e) {
            config.showJoinHint = previous;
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
            loadFailure = null;
            SilentVoicerClient.LOGGER.info("Reloaded config from {}", configPath);
        } catch (IOException | RuntimeException e) {
            if (loadFailure != LoadFailure.STARTUP) {
                loadFailure = LoadFailure.RELOAD;
            }
            SilentVoicerClient.LOGGER.error("Could not reload {}; keeping current in-memory config.", configPath, e);
            if (e instanceof IOException io) {
                throw io;
            }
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
        if (hasLoadFailure()) {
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
            Files.writeString(temp, ExtensionFields.encode(config, GSON), StandardCharsets.UTF_8);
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

    private static void copyDefaultFile(String resource) throws IOException {
        try (InputStream in = ConfigManager.class.getResourceAsStream(resource)) {
            if (in == null) {
                throw new IOException("Missing default config resource: " + resource);
            }
            Files.copy(in, configPath);
        }
    }

    static SilentVoicerConfig readAndValidate(Path path) throws IOException {
        String json = Files.readString(path, StandardCharsets.UTF_8);
        SilentVoicerConfig parsed = GSON.fromJson(json, SilentVoicerConfig.class);
        JsonElement element = JsonParser.parseString(json);
        if (parsed != null && element.isJsonObject()) {
            migrateGlobalOpacity(element.getAsJsonObject(), parsed);
        }
        validate(parsed);
        ExtensionFields.checkNumbers(json);
        ExtensionFields.capture(parsed, element.getAsJsonObject());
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
        migrateInventoryCategories(candidate);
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
            validateCustomActions(phrase, name, i);
            validateSameKindRadii(phrase, name, i);
            if (name.equals("wheels.inventory") && Pattern.compile("\\{target\\.custom\\.[a-z0-9_]+}").matcher(phrase.template()).find()) {
                throw new IOException(name + "[" + i + "] uses target custom links;"
                        + " target custom links are only available in wheels.world.");
            }
            PhraseCategory category = phrase.category();
            String recipePath = phrase.recipeVariablePath();
            if (recipePath != null && !(name.equals("wheels.inventory") && category == PhraseCategory.RECIPE)) {
                throw new IOException(name + "[" + i + "]." + recipePath
                        + " uses recipe variables in category '" + category.configName()
                        + "'. Use category 'recipe' in wheels.inventory.");
            }
            if (name.equals("wheels.world")) {
                if (category == PhraseCategory.ITEM || category == PhraseCategory.RECIPE) {
                    throw new IOException(name + "[" + i + "].category '" + category.configName()
                            + "' is not valid for wheels.world.");
                }
                if (category == PhraseCategory.ALWAYS && phrase.usesTargetVariables()) {
                    throw new IOException(name + "[" + i + "].category 'always' cannot use target variables;"
                            + " use 'target', 'block' or 'entity'.");
                }
                if (phrase.usesItemVariables()) {
                    throw new IOException(name + "[" + i + "] uses item variables;"
                            + " item variables are only available in wheels.inventory.");
                }
            } else if (name.equals("wheels.inventory")) {
                if (category == PhraseCategory.TARGET || category == PhraseCategory.BLOCK
                        || category == PhraseCategory.ENTITY) {
                    throw new IOException(name + "[" + i + "].category '" + category.configName()
                            + "' is not valid for wheels.inventory; use always, item or recipe.");
                }
                if (phrase.usesTargetVariables()) {
                    throw new IOException(name + "[" + i + "] uses target variables;"
                            + " target variables are only available in wheels.world.");
                }
                if (category == PhraseCategory.ALWAYS && phrase.usesItemVariables()) {
                    throw new IOException(name + "[" + i + "].category 'always' cannot use item variables;"
                            + " use 'item' for an inventory item snapshot.");
                }
                if (category == PhraseCategory.RECIPE && phrase.usesItemVariables()) {
                    throw new IOException(name + "[" + i + "].category 'recipe' cannot use item variables.");
                }
            }
        }
    }

    private static final Pattern SAME_KIND_RADIUS = Pattern.compile("\\{target\\.same_kind([^}]*)\\}");

    private static void validateSameKindRadii(Phrase phrase, String name, int index) throws IOException {
        List<String> fields = new ArrayList<>();
        fields.add(phrase.template());
        for (CustomAction action : phrase.customs().values()) {
            fields.add(action.name());
            fields.add(action.text());
            fields.add(action.hover());
        }
        for (String field : fields) {
            if (field == null) continue;
            var matcher = SAME_KIND_RADIUS.matcher(field);
            while (matcher.find()) {
                String suffix = matcher.group(1);
                boolean digits = suffix.startsWith(":") && suffix.substring(1).matches("[0-9]{1,3}");
                int radius = digits ? Integer.parseInt(suffix.substring(1)) : -1;
                boolean canonical = digits && Integer.toString(radius).equals(suffix.substring(1));
                if (!canonical || radius < 1 || radius > 16) {
                    throw new IOException(name + "[" + index + "] has invalid target.same_kind radius;"
                            + " use {target.same_kind:1} through {target.same_kind:16} without leading zeros.");
                }
            }
        }
    }

    private static void validateCustomActions(Phrase phrase, String name, int index) throws IOException {
        String where = name + "[" + index + "].customs";
        Map<String, CustomAction> customs = phrase.customs();
        for (Map.Entry<String, CustomAction> entry : customs.entrySet()) {
            String id = entry.getKey();
            String at = where + "." + id;
            if (id == null || !CUSTOM_ID.matcher(id).matches()) {
                throw new IOException(where + " has an invalid id; expected 1-32 lowercase letters, digits or underscores.");
            }
            CustomAction action = entry.getValue();
            if (action == null) {
                throw new IOException(at + " is null.");
            }
            if (action.name() == null || action.name().isBlank()) {
                throw new IOException(at + ".name is empty.");
            }
            if (action.text() == null || action.text().isBlank()) {
                throw new IOException(at + ".text is empty.");
            }
            if (action.name().length() > CustomShareLinks.MAX_NAME_LENGTH) {
                throw new IOException(at + ".name is longer than " + CustomShareLinks.MAX_NAME_LENGTH + " characters.");
            }
            if (action.text().length() > CustomShareLinks.MAX_TEXT_LENGTH) {
                throw new IOException(at + ".text is longer than " + CustomShareLinks.MAX_TEXT_LENGTH + " characters.");
            }
            if (action.hover() != null && action.hover().length() > CustomShareLinks.MAX_HOVER_LENGTH) {
                throw new IOException(at + ".hover is longer than " + CustomShareLinks.MAX_HOVER_LENGTH + " characters.");
            }
            rejectNestedCustom(action.name(), at + ".name");
            rejectNestedCustom(action.text(), at + ".text");
            if (action.hover() != null) {
                rejectNestedCustom(action.hover(), at + ".hover");
            }
        }

        int cursor = 0;
        String template = phrase.template();
        while (cursor < template.length()) {
            int open = template.indexOf('{', cursor);
            if (open < 0) {
                break;
            }
            int nextOpen = template.indexOf('{', open + 1);
            int close = template.indexOf('}', open + 1);
            if (nextOpen >= 0 && (close < 0 || nextOpen < close)) {
                String suspected = template.substring(open, close < 0 ? template.length() : close);
                if (hasCustomFamilyReference(suspected)) {
                    throw new IOException(name + "[" + index + "] has nested braces around a custom placeholder;"
                            + " each custom placeholder must be complete.");
                }
                cursor = open + 1;
                continue;
            }
            if (close < 0) {
                String tail = template.substring(open);
                if (hasCustomFamilyReference(tail)) {
                    throw new IOException(name + "[" + index + "] has an unclosed custom placeholder.");
                }
                break;
            }
            String token = template.substring(open + 1, close);
            cursor = close + 1;
            if (!isCustomFamilyToken(token)) {
                continue;
            }
            String prefix;
            if (token.startsWith("player.custom.")) {
                prefix = "player.custom.";
            } else if (token.startsWith("target.custom.")) {
                prefix = "target.custom.";
            } else if (token.startsWith("item.custom.")) {
                prefix = "item.custom.";
            } else {
                throw new IOException(name + "[" + index + "] uses malformed custom placeholder {" + token
                        + "}; expected {player.custom.<id>}, {target.custom.<id>} or {item.custom.<id>}.");
            }
            String id = token.substring(prefix.length());
            if (!CUSTOM_ID.matcher(id).matches()) {
                throw new IOException(name + "[" + index + "] uses invalid custom link id '" + id
                        + "'; expected 1-32 lowercase letters, digits or underscores.");
            }
            if (!customs.containsKey(id)) {
                throw new IOException(name + "[" + index + "] references undefined custom link '" + id + "'.");
            }
        }
    }

    private static boolean hasCustomFamilyReference(String text) {
        if (text == null) {
            return false;
        }
        return text.contains("{player.custom.") || text.contains("{player.custom}")
                || text.contains("{target.custom.") || text.contains("{target.custom}")
                || text.contains("{item.custom.") || text.contains("{item.custom}");
    }

    private static boolean isCustomFamilyToken(String token) {
        return token.equals("player.custom") || token.startsWith("player.custom.")
                || token.equals("target.custom") || token.startsWith("target.custom.")
                || token.equals("item.custom") || token.startsWith("item.custom.");
    }

    private static void rejectNestedCustom(String value, String at) throws IOException {
        if (hasCustomFamilyReference(value)) {
            throw new IOException(at + " cannot contain another custom placeholder.");
        }
    }
    /** Existing inventory phrases did not distinguish item snapshots; keep them visible. */
    private static void migrateInventoryCategories(SilentVoicerConfig candidate) {
        if (candidate.wheels == null || candidate.wheels.inventory == null) {
            return;
        }
        for (int i = 0; i < candidate.wheels.inventory.size(); i++) {
            Phrase phrase = candidate.wheels.inventory.get(i);
            if (phrase != null && phrase.category() == PhraseCategory.ALWAYS && phrase.usesItemVariables()) {
                candidate.wheels.inventory.set(i, new Phrase(phrase.displayName(), phrase.icon(),
                        phrase.template(), PhraseCategory.ITEM, phrase.customs()));
            }
        }
    }

}
