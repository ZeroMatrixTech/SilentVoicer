package com.silentvoicer.config;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.silentvoicer.template.PhraseRenderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigManagerAtomicSaveTest {
    @TempDir
    Path tempDir;

    private Path oldPath;
    private SilentVoicerConfig oldConfig;
    private Object oldLoadFailure;

    private Field pathField() throws Exception {
        Field field = ConfigManager.class.getDeclaredField("configPath");
        field.setAccessible(true);
        return field;
    }

    private Field configField() throws Exception {
        Field field = ConfigManager.class.getDeclaredField("config");
        field.setAccessible(true);
        return field;
    }

    private Field loadField() throws Exception {
        Field field = ConfigManager.class.getDeclaredField("loadFailure");
        field.setAccessible(true);
        return field;
    }

    private void captureState() throws Exception {
        this.oldPath = (Path) this.pathField().get(null);
        this.oldConfig = ConfigManager.get();
        this.oldLoadFailure = this.loadField().get(null);
    }

    private void restoreState() throws Exception {
        this.pathField().set(null, this.oldPath);
        this.configField().set(null, this.oldConfig);
        this.loadField().set(null, this.oldLoadFailure);
    }

    @Test
    void englishDefaultsOnlyTranslateTheLabelsAndTemplateText() throws Exception {
        this.captureState();
        try {
            Path zh = tempDir.resolve("zh.json");
            Path en = tempDir.resolve("en.json");
            ConfigManager.initialize(zh, "zh_cn");
            assertFalse(ConfigManager.hasLoadFailure());
            ConfigManager.initialize(en, "en_us");
            assertFalse(ConfigManager.hasLoadFailure());
            var config = ConfigManager.get();
            assertEquals(8, config.wheels.world.size());
            assertEquals(9, config.wheels.inventory.size());
            assertEquals("I'm here.", config.wheels.world.getFirst().template());
            var recipe = config.wheels.inventory.getFirst();
            assertEquals("I need Oak Slab × 4. Missing Oak Planksx2.", PhraseRenderer.render(recipe, Map.of(
                    "recipe.result.name", "Oak Slab", "recipe.wanted", "4", "recipe.missing", "Missing Oak Planksx2")));

            JsonObject chinese = JsonParser.parseString(Files.readString(zh)).getAsJsonObject();
            JsonObject english = JsonParser.parseString(Files.readString(en)).getAsJsonObject();
            Pattern token = Pattern.compile("\\{[^{}]+}");
            for (String wheel : List.of("world", "inventory")) {
                var original = chinese.getAsJsonObject("wheels").getAsJsonArray(wheel);
                var localized = english.getAsJsonObject("wheels").getAsJsonArray(wheel);
                assertEquals(original.size(), localized.size());
                for (int i = 0; i < original.size(); i++) {
                    var first = original.get(i).getAsJsonObject();
                    var second = localized.get(i).getAsJsonObject();
                    assertFalse(first.remove("displayName").equals(second.remove("displayName")));
                    String template = first.remove("template").getAsString();
                    String translated = second.remove("template").getAsString();
                    assertFalse(template.equals(translated));
                    assertEquals(token.matcher(template).results().map(MatchResult::group).toList(),
                            token.matcher(translated).results().map(MatchResult::group).toList());
                }
            }
            assertEquals(chinese, english);
        } finally {
            this.restoreState();
        }
    }

    @Test
    void languageSwitchNeverReplacesExistingTextOrRepairsABrokenFile() throws Exception {
        this.captureState();
        try {
            Path file = tempDir.resolve("silentvoicer.json");
            ConfigManager.initialize(file, "en_us");
            String english = Files.readString(file);
            ConfigManager.initialize(file, "zh_cn");
            assertEquals(english, Files.readString(file));
            assertEquals("I'm here.", ConfigManager.get().wheels.world.getFirst().template());
            String edited = english.replace("I'm here.", "My own message.");
            Files.writeString(file, edited);
            ConfigManager.initialize(file, "en_us");
            assertEquals("My own message.", ConfigManager.get().wheels.world.getFirst().template());
            assertEquals(edited, Files.readString(file));

            Files.writeString(file, "{broken");
            ConfigManager.initialize(file, "en_us");
            assertTrue(ConfigManager.hasLoadFailure());
            ConfigManager.setCancelOnDamage(false);
            assertEquals("{broken", Files.readString(file));
        } finally {
            this.restoreState();
        }
    }

    @Test
    void unknownAndMissingLanguagesUseTheOriginalChineseResource() throws Exception {
        this.captureState();
        try {
            Path legacy = tempDir.resolve("legacy.json");
            ConfigManager.initialize(legacy);
            assertEquals("我在这里。", ConfigManager.get().wheels.world.getFirst().template());
            for (String language : new String[]{null, "", "de_de", "en_gb", "zh_cn"}) {
                Path file = tempDir.resolve("defaults-" + language + ".json");
                ConfigManager.initialize(file, language);
                assertFalse(ConfigManager.hasLoadFailure());
                assertEquals(Files.readString(legacy), Files.readString(file));
            }
        } finally {
            this.restoreState();
        }
    }

    @Test
    void saveReplacesConfigAndLeavesNoTemporaryFile() throws Exception {
        this.captureState();
        try {
            Path target = this.tempDir.resolve("silentvoicer.json");
            Files.writeString(target, "old", StandardCharsets.UTF_8);
            this.pathField().set(null, target);
            SilentVoicerConfig candidate = new SilentVoicerConfig();
            candidate.cancelOnDamage = false;
            candidate.worldBackdropOpacity = 17;
            this.configField().set(null, candidate);

            ConfigManager.save();

            SilentVoicerConfig loaded = ConfigManager.readAndValidate(target);
            assertFalse(loaded.cancelOnDamage);
            assertEquals(17, loaded.worldBackdropOpacity);
            assertFalse(Files.exists(this.tempDir.resolve("silentvoicer.json.tmp")));
        } finally {
            this.restoreState();
        }
    }

    @Test
    void togglesSaveOnlyCommittedOpacitiesUntilTheDraftIsSaved() throws Exception {
        this.captureState();
        try {
            Path target = this.tempDir.resolve("silentvoicer.json");
            ConfigManager.initialize(target);
            OpacityDraft draft = new OpacityDraft();
            draft.worldBackdropOpacity = 74;
            draft.worldSurfaceOpacity = 75;
            draft.inventoryBackdropOpacity = 76;
            draft.inventorySurfaceOpacity = 77;
            ConfigManager.setCancelOnDamage(false);
            assertEquals(30, ConfigManager.readAndValidate(target).worldBackdropOpacity);
            ConfigManager.setShowCategoryTooltips(false);
            ConfigManager.reloadFromDisk();
            SilentVoicerConfig loaded = ConfigManager.get();
            assertFalse(loaded.cancelOnDamage);
            assertFalse(loaded.showCategoryTooltips);
            assertEquals(30, loaded.worldBackdropOpacity);
            assertEquals(65, loaded.worldSurfaceOpacity);
            assertEquals(30, loaded.inventoryBackdropOpacity);
            assertEquals(65, loaded.inventorySurfaceOpacity);
            assertEquals(30, new OpacityDraft().worldBackdropOpacity);

            draft.save();
            loaded = ConfigManager.readAndValidate(target);
            assertEquals(74, loaded.worldBackdropOpacity);
            assertEquals(75, loaded.worldSurfaceOpacity);
            assertEquals(76, loaded.inventoryBackdropOpacity);
            assertEquals(77, loaded.inventorySurfaceOpacity);
        } finally {
            this.restoreState();
        }
    }

    @Test
    void oversizedBareNumbersNeverTurnIntoStringsOnSave() throws Exception {
        this.captureState();
        try {
            Path file = this.tempDir.resolve("silentvoicer.json");
            String number = "9".repeat(1024);
            String json = "{\"meta\":[{\"number\":" + number + "}]}";
            Files.writeString(file, json);
            ConfigManager.initialize(file);
            ConfigManager.setCancelOnDamage(false);
            assertFalse(Files.readString(file).contains("\"" + number + "\""),
                    "Saving changed a bare number to a JSON string");
            assertTrue(ConfigManager.hasLoadFailure());
            assertEquals(json, Files.readString(file));
        } finally {
            this.restoreState();
        }
    }

    @Test
    void longQuotedValuesAndLenientConfigSyntaxStillRoundTrip() throws Exception {
        this.captureState();
        try {
            Path file = this.tempDir.resolve("silentvoicer.json");
            String digits = "7".repeat(1024);
            String shorter = digits.substring(1);
            String json = """
                    { // " %1$s
                      quoted:"%1$s", single:'%1$s', escaped:"a\\" %1$s",
                      /* ' %1$s */ %1$s: true, bare:%2$s
                      # " %1$s
                    }
                    """.formatted(digits, shorter);
            Files.writeString(file, json);
            ConfigManager.initialize(file);
            assertFalse(ConfigManager.hasLoadFailure());
            ConfigManager.setCancelOnDamage(false);
            JsonObject saved = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            assertFalse(saved.get("cancelOnDamage").getAsBoolean());
            assertTrue(saved.getAsJsonPrimitive("quoted").isString());
            assertEquals(digits, saved.get("quoted").getAsString());
            assertEquals(digits, saved.get("single").getAsString());
            assertEquals("a\" " + digits, saved.get("escaped").getAsString());
            assertTrue(saved.get(digits).getAsBoolean());
            assertTrue(saved.getAsJsonPrimitive("bare").isNumber());
            assertEquals(shorter, saved.get("bare").getAsString());

            for (String number : List.of("-" + shorter, "0." + digits, "1e+" + digits)) {
                String invalid = "{meta: [" + number + " /* comment */ ]}";
                Files.writeString(file, invalid);
                assertThrows(IOException.class, ConfigManager::reloadFromDisk);
                assertTrue(ConfigManager.hasReloadFailure());
                ConfigManager.setShowCategoryTooltips(false);
                assertEquals(invalid, Files.readString(file));
            }
        } finally {
            this.restoreState();
        }
    }

    @Test
    void extensionsRoundTripThroughSettingsAndLegacyMigrations() throws Exception {
        this.captureState();
        try {
            Path file = this.tempDir.resolve("silentvoicer.json");
            String json = """
                    {
                      "schemaVersion":1, "wheelBackgroundOpacity":55, "wheelSurfaceOpacity":77,
                      "worldBackdropOpacity":11, "extensions":{"future":[null,{"number":12345678901234567890}]},
                      "wheels":{"newWheel":null,"inventory":[
                        {"displayName":"item","icon":"minecraft:paper","template":"{item.name}",
                         "flags":[false,{"extra":null}],"customs":{
                           "info":{"name":"hint","text":"ok","hover":"", "extensions":["x",null],"note":null}
                         }}
                      ]}
                    }
                    """;
            Files.writeString(file, json);
            ConfigManager.initialize(file);
            assertFalse(ConfigManager.hasLoadFailure());
            ConfigManager.setCancelOnDamage(false);
            ConfigManager.reloadFromDisk();
            ConfigManager.setShowCategoryTooltips(false);
            JsonObject before = JsonParser.parseString(json).getAsJsonObject();
            JsonObject after = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            assertFalse(after.get("cancelOnDamage").getAsBoolean());
            assertFalse(after.get("showCategoryTooltips").getAsBoolean());
            assertEquals(11, after.get("worldBackdropOpacity").getAsInt());
            assertEquals(55, after.get("inventoryBackdropOpacity").getAsInt());
            assertEquals(77, after.get("worldSurfaceOpacity").getAsInt());
            assertFalse(after.has("wheelBackgroundOpacity"));
            assertFalse(after.has("wheelSurfaceOpacity"));
            assertEquals(before.get("extensions"), after.get("extensions"));
            assertTrue(after.getAsJsonObject("wheels").get("newWheel").isJsonNull());
            JsonObject oldRow = before.getAsJsonObject("wheels").getAsJsonArray("inventory").get(0).getAsJsonObject();
            JsonObject row = after.getAsJsonObject("wheels").getAsJsonArray("inventory").get(0).getAsJsonObject();
            assertEquals("item", row.get("category").getAsString());
            assertEquals(oldRow.get("flags"), row.get("flags"));
            JsonObject action = row.getAsJsonObject("customs").getAsJsonObject("info");
            assertTrue(action.get("note").isJsonNull());
            assertEquals(oldRow.getAsJsonObject("customs").getAsJsonObject("info").get("extensions"),
                    action.get("extensions"));
            assertFalse(action.has("hover"));
        } finally {
            this.restoreState();
        }
    }

    @Test
    void extensionsFollowTheirOwnersAcrossEditsCopiesAndReusedIds() throws Exception {
        this.captureState();
        try {
            Path file = this.tempDir.resolve("silentvoicer.json");
            String row = """
                    {"displayName":"same","icon":"minecraft:paper","template":"{player.custom.info}",
                     "tag":"%s","customs":{"info":{"name":"info","text":"ok","meta":{"tag":"%s"}}}}
                    """;
            Files.writeString(file, """
                    {"schemaVersion":1,"wheels":{"world":[%s,%s,%s]}}
                    """.formatted(row.formatted("a", "A"), row.formatted("b", "B"), row.formatted("c", "C")));
            ConfigManager.initialize(file);
            assertFalse(ConfigManager.hasLoadFailure());
            var phrases = ConfigManager.get().wheels.world;
            Phrase first = phrases.get(0);
            Phrase third = phrases.get(2);
            CustomAction renamed = new CustomAction("new name", "new text", "hover")
                    .withExtensionsFrom(first.customs().get("info"));
            CustomAction fresh = new CustomAction("info", "ok").withExtensionsFrom(null);
            Phrase edited = new Phrase("edited", first.icon(), "{player.custom.new}", first.category(),
                    Map.of("new", renamed, "info", fresh)).withExtensionsFrom(first);
            Phrase copy = new Phrase("copy", first.icon(), first.template(), first.category(), first.customs())
                    .withExtensionsFrom(first);
            Phrase inserted = new Phrase("same", first.icon(), first.template(), first.category(), Map.of("info", fresh))
                    .withExtensionsFrom(null);
            ConfigManager.replacePhrases(WheelContext.WORLD, List.of(third, inserted, edited, copy));
            ConfigManager.reloadFromDisk();
            assertEquals(List.of(third, inserted, edited, copy), ConfigManager.get().wheels.world);
            ConfigManager.save();
            var rows = JsonParser.parseString(Files.readString(file)).getAsJsonObject()
                    .getAsJsonObject("wheels").getAsJsonArray("world");
            assertEquals("c", rows.get(0).getAsJsonObject().get("tag").getAsString());
            assertFalse(rows.get(1).getAsJsonObject().has("tag"));
            assertFalse(rows.get(1).getAsJsonObject().getAsJsonObject("customs").getAsJsonObject("info").has("meta"));
            JsonObject changed = rows.get(2).getAsJsonObject();
            assertEquals("a", changed.get("tag").getAsString());
            JsonObject actions = changed.getAsJsonObject("customs");
            assertFalse(actions.getAsJsonObject("info").has("meta"));
            assertEquals("A", actions.getAsJsonObject("new").getAsJsonObject("meta").get("tag").getAsString());
            assertEquals("new text", actions.getAsJsonObject("new").get("text").getAsString());
            JsonObject copied = rows.get(3).getAsJsonObject();
            assertEquals("a", copied.get("tag").getAsString());
            assertEquals("A", copied.getAsJsonObject("customs").getAsJsonObject("info")
                    .getAsJsonObject("meta").get("tag").getAsString());
        } finally {
            this.restoreState();
        }
    }

    @Test
    void reloadReplacesExtensionsOnlyAfterSuccessfulValidation() throws Exception {
        this.captureState();
        try {
            Path file = this.tempDir.resolve("silentvoicer.json");
            String json = """
                    {"schemaVersion":1,"tag":"first","wheels":{"world":[
                      {"displayName":"hello","icon":"minecraft:paper","template":"hello",
                       "customs":[["info",{"name":"link","text":"ok","tag":"action"}]]}
                    ]}}
                    """;
            Files.writeString(file, json);
            ConfigManager.initialize(file);
            assertFalse(ConfigManager.hasLoadFailure());
            ConfigManager.save();
            var row = JsonParser.parseString(Files.readString(file)).getAsJsonObject()
                    .getAsJsonObject("wheels").getAsJsonArray("world").get(0).getAsJsonObject();
            assertEquals("action", row.getAsJsonObject("customs").getAsJsonObject("info").get("tag").getAsString());
            String invalid = json.replace("first", "invalid").replace("hello", "");
            Files.writeString(file, invalid);
            assertThrows(IOException.class, ConfigManager::reloadFromDisk);
            ConfigManager.setCancelOnDamage(false);
            assertEquals(invalid, Files.readString(file));
            Files.writeString(file, json.replace("first", "new").replace(",\"tag\":\"action\"", ""));
            ConfigManager.reloadFromDisk();
            ConfigManager.save();
            JsonObject saved = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            assertEquals("new", saved.get("tag").getAsString());
            var reloaded = saved.getAsJsonObject("wheels").getAsJsonArray("world").get(0).getAsJsonObject();
            assertFalse(reloaded.getAsJsonObject("customs").getAsJsonObject("info").has("tag"));
        } finally {
            this.restoreState();
        }
    }

    @Test
    void failedReplaceKeepsExistingTargetAndRollsBackMemory() throws Exception {
        this.captureState();
        try {
            Path target = Files.createDirectory(this.tempDir.resolve("target-is-directory"));
            Files.writeString(target.resolve("keep.txt"), "keep", StandardCharsets.UTF_8);
            this.pathField().set(null, target);
            SilentVoicerConfig candidate = new SilentVoicerConfig();
            candidate.wheels.world.add(new Phrase("old", "minecraft:paper", "旧文本", PhraseCategory.ALWAYS));
            candidate.cancelOnDamage = true;
            this.configField().set(null, candidate);

            assertThrows(IOException.class, () -> ConfigManager.replacePhrases(WheelContext.WORLD,
                    List.of(new Phrase("new", "minecraft:paper", "新文本", PhraseCategory.ALWAYS))));
            assertEquals("old", ConfigManager.get().wheels.world.get(0).displayName());
            assertTrue(Files.isDirectory(target));
            assertEquals("keep", Files.readString(target.resolve("keep.txt"), StandardCharsets.UTF_8));

            OpacityDraft draft = new OpacityDraft();
            draft.worldBackdropOpacity = 74;
            assertThrows(IOException.class, draft::save);
            assertEquals(30, ConfigManager.get().worldBackdropOpacity);
            assertEquals(74, draft.worldBackdropOpacity);
            assertThrows(IOException.class, () -> ConfigManager.setCancelOnDamage(false));
            assertTrue(ConfigManager.get().cancelOnDamage);
            assertFalse(Files.exists(this.tempDir.resolve("target-is-directory.tmp")));
        } finally {
            this.restoreState();
        }
    }
}
