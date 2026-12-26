package com.silentvoicer.config;

import com.google.gson.ExclusionStrategy;
import com.google.gson.FieldAttributes;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/** Uninterpreted v1 fields, owned by a specific config object for its entire lifetime. */
final class ExtensionFields {
    // Keep "extensions" itself available to file authors, like any other unknown key.
    static final ExclusionStrategy EXCLUDE = new ExclusionStrategy() {
        @Override public boolean shouldSkipField(FieldAttributes field) {
            return field.getDeclaredClass() == ExtensionFields.class;
        }

        @Override public boolean shouldSkipClass(Class<?> type) {
            return false;
        }
    };
    private static final Gson JSON = new GsonBuilder()
            .setPrettyPrinting().disableHtmlEscaping().serializeNulls().create();
    private static final Set<String> ROOT = Set.of("schemaVersion", "cancelOnDamage", "showCategoryTooltips",
            "worldBackdropOpacity", "inventoryBackdropOpacity", "worldSurfaceOpacity", "inventorySurfaceOpacity",
            "wheelBackgroundOpacity", "wheelSurfaceOpacity", "wheels");
    private static final Set<String> WHEELS = Set.of("world", "inventory");
    private static final Set<String> PHRASE = Set.of("displayName", "icon", "template", "category", "customs");
    private static final Set<String> ACTION = Set.of("name", "text", "hover");

    // Gson 2.14's lenient JsonReader reports bare numbers filling its entire buffer as STRING.
    private static final int NUMBER_LIMIT = 1024;
    private static final Pattern NUMBER = Pattern.compile("-?(?:0|[1-9][0-9]*+)(?:\\.[0-9]++)?(?:[eE][+-]?[0-9]++)?");

    /** Inspect whole bare tokens only. Keep Gson's support for comments, unquoted keys and single quotes. */
    static void checkNumbers(String json) throws IOException {
        if (json.length() < NUMBER_LIMIT) {
            return;
        }
        boolean longNumber = false;
        for (int i = 0; i < json.length();) {
            char c = json.charAt(i++);
            if (c == '#' || json.startsWith("//", i - 1)) {
                while (i < json.length() && json.charAt(i) != '\n' && json.charAt(i) != '\r') {
                    i++;
                }
            } else if (json.startsWith("/*", i - 1)) {
                int end = json.indexOf("*/", i + 1);
                if (end < 0) {
                    throw new IOException("Unterminated comment.");
                }
                i = end + 2;
            } else if (c == ':' || c == '=') {
                longNumber = false; // An unquoted object key is already a string.
            } else if (" \t\n\r\f".indexOf(c) >= 0) {
                continue;
            } else if (longNumber) {
                throw new IOException("Cannot preserve a JSON number of 1024 or more characters. Shorten it or quote it.");
            } else if (c == '"' || c == '\'') {
                while (i < json.length()) {
                    char next = json.charAt(i++);
                    if (next == c) break;
                    if (next == '\\') i++;
                }
            } else if (",;[]{}\\/".indexOf(c) < 0) {
                int start = i - 1;
                while (i < json.length() && " \t\n\r\f,;:=[]{}\\/#".indexOf(json.charAt(i)) < 0) {
                    i++;
                }
                longNumber = i - start >= NUMBER_LIMIT && NUMBER.matcher(json).region(start, i).matches();
            }
        }
    }

    private final JsonObject fields;

    private ExtensionFields(JsonObject fields) {
        this.fields = fields;
    }

    private static ExtensionFields take(JsonObject object, Set<String> known) {
        object.keySet().removeAll(known);
        return object.isEmpty() ? null : new ExtensionFields(object);
    }

    /** Consume the freshly parsed tree after validation and migration, before any user edits. */
    static void capture(SilentVoicerConfig config, JsonObject root) {
        if (root.has("wheels")) {
            JsonObject wheels = root.getAsJsonObject("wheels");
            capture(config.wheels.world, wheels.getAsJsonArray("world"));
            capture(config.wheels.inventory, wheels.getAsJsonArray("inventory"));
            config.wheels.extensions = take(wheels, WHEELS);
        }
        config.extensions = take(root, ROOT);
    }

    private static void capture(List<Phrase> phrases, JsonArray rows) {
        for (int i = 0; i < phrases.size(); i++) {
            Phrase phrase = phrases.get(i);
            JsonObject row = rows.get(i).getAsJsonObject();
            var actions = new LinkedHashMap<>(phrase.customs());
            if (!actions.isEmpty()) {
                JsonObject rawActions = actionFields(row);
                actions.replaceAll((id, action) -> new CustomAction(action.name(), action.text(), action.hover(),
                        take(rawActions.getAsJsonObject(id), ACTION)));
            }
            phrases.set(i, new Phrase(phrase.displayName(), phrase.icon(), phrase.template(), phrase.category(),
                    actions, take(row, PHRASE)));
        }
    }

    // Gson also accepts maps written as [[key, value], ...]. Match those actions by ID as well.
    private static JsonObject actionFields(JsonObject row) {
        var customs = row.get("customs");
        if (customs.isJsonObject()) {
            return customs.getAsJsonObject();
        }
        JsonObject byId = new JsonObject();
        for (var entry : customs.getAsJsonArray()) {
            JsonArray pair = entry.getAsJsonArray();
            byId.add(pair.get(0).getAsString(), pair.get(1));
        }
        return byId;
    }

    /** Pair current objects only with their freshly encoded JSON, never with old file positions. */
    static String encode(SilentVoicerConfig config, Gson gson) {
        JsonObject root = gson.toJsonTree(config).getAsJsonObject();
        JsonObject wheels = root.getAsJsonObject("wheels");
        append(config.extensions, root);
        append(config.wheels.extensions, wheels);
        append(config.wheels.world, wheels.getAsJsonArray("world"));
        append(config.wheels.inventory, wheels.getAsJsonArray("inventory"));
        // The model omits absent optional fields. The final tree must retain explicit extension nulls.
        return JSON.toJson(root);
    }

    private static void append(List<Phrase> phrases, JsonArray rows) {
        for (int i = 0; i < phrases.size(); i++) {
            Phrase phrase = phrases.get(i);
            JsonObject row = rows.get(i).getAsJsonObject();
            append(phrase.extensions(), row);
            phrase.customs().forEach((id, action) ->
                    append(action.extensions(), row.getAsJsonObject("customs").getAsJsonObject(id)));
        }
    }

    private static void append(ExtensionFields extras, JsonObject target) {
        if (extras != null) {
            extras.fields.entrySet().forEach(entry -> target.add(entry.getKey(), entry.getValue()));
        }
    }

    @Override public boolean equals(Object other) {
        return other instanceof ExtensionFields extras && fields.equals(extras.fields);
    }

    @Override public int hashCode() {
        return fields.hashCode();
    }
}
