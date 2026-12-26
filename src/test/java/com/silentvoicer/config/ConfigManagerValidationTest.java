package com.silentvoicer.config;

import com.google.gson.Gson;
import com.silentvoicer.chat.CustomShareLinks;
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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigManagerValidationTest {
    @TempDir
    Path tempDir;

    private Path write(String name, String json) throws IOException {
        Path file = this.tempDir.resolve(name);
        Files.writeString(file, json, StandardCharsets.UTF_8);
        return file;
    }

    @Test
    void alwaysCategoryWithTargetVariableIsRejected() throws IOException {
        Path file = this.write("always-target.json", """
                {
                  "schemaVersion": 1,
                  "wheels": {
                    "world": [
                      {"displayName":"bad","icon":"minecraft:paper",
                       "template":"看到 {target.name}","category":"always"}
                    ],
                    "inventory": []
                  }
                }
                """);
        IOException error = assertThrows(IOException.class, () -> ConfigManager.readAndValidate(file));
        assertTrue(error.getMessage().contains("always"));
        assertTrue(error.getMessage().contains("target variables"));
    }

    @Test
    void unknownCategoryDoesNotSilentlyPass() throws IOException {
        Path file = this.write("unknown-category.json", """
                {
                  "schemaVersion": 1,
                  "wheels": {
                    "world": [
                      {"displayName":"bad","icon":"minecraft:paper",
                       "template":"我在这里。","category":"any"}
                    ],
                    "inventory": []
                  }
                }
                """);
        Exception error = assertThrows(Exception.class, () -> ConfigManager.readAndValidate(file));
        assertTrue(error.getMessage().toLowerCase().contains("any"),
                "Expected message to name the invalid category, got: " + error);
    }

    @Test
    void missingCategoryIsInferredAndNewSettingDefaultsOnForOldConfigs() throws IOException {
        Path file = this.write("legacy.json", """
                {
                  "schemaVersion": 1,
                  "wheels": {
                    "world": [
                      {"displayName":"target","icon":"minecraft:paper",
                       "template":"看到 {target.name}"},
                      {"displayName":"plain","icon":"minecraft:paper",
                       "template":"我在这里。"}
                    ],
                    "inventory": []
                  }
                }
                """);
        SilentVoicerConfig loaded = ConfigManager.readAndValidate(file);
        assertEquals(PhraseCategory.TARGET, loaded.wheels.world.get(0).category());
        assertEquals(PhraseCategory.ALWAYS, loaded.wheels.world.get(1).category());
        assertTrue(loaded.wheels.world.get(0).customs().isEmpty());
        assertTrue(loaded.showCategoryTooltips);
    }

    @Test
    void savedCategoryTooltipsOffIsRespected() throws IOException {
        Path file = this.write("tips-off.json", """
                {
                  "schemaVersion": 1,
                  "cancelOnDamage": true,
                  "showCategoryTooltips": false,
                  "wheels": {
                    "world": [
                      {"displayName":"plain","icon":"minecraft:paper",
                       "template":"我在这里。","category":"always"}
                    ],
                    "inventory": []
                  }
                }
                """);
        assertFalse(ConfigManager.readAndValidate(file).showCategoryTooltips);
    }

    @Test
    void reloadReplacesOnlyAfterSuccessfulValidation() throws Exception {
        Path valid = this.write("reload-valid.json", """
                {
                  "schemaVersion": 1,
                  "cancelOnDamage": false,
                  "worldBackdropOpacity": 77,
                  "wheels": {"world": [], "inventory": []}
                }
                """);
        Path invalid = this.write("reload-invalid.json", """
                {
                  "schemaVersion": 1,
                  "wheels": {
                    "world": [
                      {"displayName":"bad","icon":"minecraft:paper",
                       "template":"看到 {target.name}","category":"always"}
                    ],
                    "inventory": []
                  }
                }
                """);
        Field loadField = ConfigManager.class.getDeclaredField("loadFailure");
        loadField.setAccessible(true);
        Object oldLoad = loadField.get(null);
        Field pathField = ConfigManager.class.getDeclaredField("configPath");
        Field configField = ConfigManager.class.getDeclaredField("config");
        pathField.setAccessible(true);
        configField.setAccessible(true);
        Object oldPath = pathField.get(null);
        SilentVoicerConfig oldConfig = ConfigManager.get();
        try {
            pathField.set(null, valid);
            ConfigManager.reloadFromDisk();
            SilentVoicerConfig reloaded = ConfigManager.get();
            assertNotSame(oldConfig, reloaded);
            assertFalse(reloaded.cancelOnDamage);
            assertEquals(77, reloaded.worldBackdropOpacity);

            pathField.set(null, invalid);
            assertThrows(IOException.class, ConfigManager::reloadFromDisk);
            assertSame(reloaded, ConfigManager.get());
            assertTrue(ConfigManager.hasReloadFailure());
            String repaired = Files.readString(invalid).replace("always", "target").replace("bad", "新短语");
            for (String broken : List.of(Files.readString(invalid), "{malformed")) {
                Files.writeString(invalid, broken);
                assertThrows(IOException.class, ConfigManager::reloadFromDisk);
                ConfigManager.setCancelOnDamage(true);
                ConfigManager.setShowCategoryTooltips(false);
                OpacityDraft draft = new OpacityDraft();
                draft.worldBackdropOpacity = 74;
                draft.save();
                ConfigManager.replacePhrases(WheelContext.WORLD,
                        List.of(new Phrase("临时", "minecraft:paper", "临时修改")));
                assertEquals(74, ConfigManager.get().worldBackdropOpacity);
                assertEquals("临时", ConfigManager.get().wheels.world.getFirst().displayName());
                assertEquals(broken, Files.readString(invalid));
            }
            Files.writeString(invalid, repaired);
            ConfigManager.reloadFromDisk();
            assertFalse(ConfigManager.hasLoadFailure());
            assertEquals(30, ConfigManager.get().worldBackdropOpacity);
            ConfigManager.setCancelOnDamage(false);
            SilentVoicerConfig saved = ConfigManager.readAndValidate(invalid);
            assertFalse(saved.cancelOnDamage);
            assertEquals("新短语", saved.wheels.world.getFirst().displayName());
            assertTrue(saved.wheels.inventory.isEmpty());
        } finally {
            loadField.set(null, oldLoad);
            pathField.set(null, oldPath);
            configField.set(null, oldConfig);
        }
    }

    @Test
    void loadFailureBlocksDiskWritesButKeepsSessionChanges() throws Exception {
        Path file = this.write("blocked.json", "{malformed");
        byte[] before = Files.readAllBytes(file);
        Field loadField = ConfigManager.class.getDeclaredField("loadFailure");
        loadField.setAccessible(true);
        Object oldLoad = loadField.get(null);
        Field pathField = ConfigManager.class.getDeclaredField("configPath");
        Field configField = ConfigManager.class.getDeclaredField("config");
        pathField.setAccessible(true);
        configField.setAccessible(true);
        Object oldPath = pathField.get(null);
        SilentVoicerConfig oldConfig = ConfigManager.get();
        try {
            ConfigManager.initialize(file);
            assertFalse(ConfigManager.hasReloadFailure());
            assertTrue(ConfigManager.hasLoadFailure());

            ConfigManager.setCancelOnDamage(false);
            assertFalse(ConfigManager.get().cancelOnDamage);
            assertArrayEquals(before, Files.readAllBytes(file));

            ConfigManager.replacePhrases(WheelContext.WORLD,
                    List.of(new Phrase("临时短语", "minecraft:paper", "仅本次会话。", PhraseCategory.ALWAYS)));
            assertEquals(1, ConfigManager.get().wheels.world.size());
            assertArrayEquals(before, Files.readAllBytes(file));

            ConfigManager.save();
            assertArrayEquals(before, Files.readAllBytes(file));
        } finally {
            loadField.set(null, oldLoad);
            pathField.set(null, oldPath);
            configField.set(null, oldConfig);
        }
    }

    @Test
    void itemVariablesAreOnlyAllowedInInventoryPhrases() throws IOException {
        Path worldFile = this.write("item-world.json", """
                {
                  "schemaVersion": 1,
                  "wheels": {
                    "world": [
                      {"displayName":"bad","icon":"minecraft:paper",
                       "template":"{item.name}","category":"always"}
                    ],
                    "inventory": []
                  }
                }
                """);
        IOException error = assertThrows(IOException.class, () -> ConfigManager.readAndValidate(worldFile));
        assertTrue(error.getMessage().contains("item variables"));
        assertTrue(error.getMessage().contains("wheels.inventory"));

        Path inventoryFile = this.write("item-inventory.json", """
                {
                  "schemaVersion": 1,
                  "wheels": {
                    "world": [],
                    "inventory": [
                      {"displayName":"item","icon":"minecraft:paper",
                       "template":"{item.name} ×{item.count}（{item.id}）","category":"always"}
                    ]
                  }
                }
                """);
        SilentVoicerConfig loaded = ConfigManager.readAndValidate(inventoryFile);
        assertTrue(loaded.wheels.inventory.get(0).usesItemVariables());
    }
    @Test
    void customActionsLoadWithTheirNamedFields() throws IOException {
        Path file = this.write("custom-valid.json", """
                {
                  "schemaVersion": 1,
                  "wheels": {
                    "world": [
                      {"displayName":"动作","icon":"minecraft:paper",
                       "template":"{target.custom.tp} 和 {player.custom.help}","category":"target",
                       "customs":{
                         "tp":{"name":"传送到{target.name}","text":"/tp @s {target.x} {target.y} {target.z}","hover":"去{target.name}"},
                         "help":{"name":"帮助","text":"/help"}
                       }}
                    ],
                    "inventory": []
                  }
                }
                """);
        Phrase loaded = ConfigManager.readAndValidate(file).wheels.world.get(0);
        assertEquals(Map.of("tp", new CustomAction("传送到{target.name}",
                        "/tp @s {target.x} {target.y} {target.z}", "去{target.name}"),
                "help", new CustomAction("帮助", "/help")), loaded.customs());
    }

    @Test
    void customPlaceholderMustReferenceAnExistingId() throws IOException {
        Path file = this.write("custom-unknown.json", """
                {
                  "schemaVersion": 1,
                  "wheels": {
                    "world": [
                      {"displayName":"坏引用","icon":"minecraft:paper",
                       "template":"{player.custom.missing}","category":"always",
                       "customs":{"help":{"name":"帮助","text":"/help"}}}
                    ],
                    "inventory": []
                  }
                }
                """);
        IOException error = assertThrows(IOException.class, () -> ConfigManager.readAndValidate(file));
        assertTrue(error.getMessage().contains("undefined custom link 'missing'"));
    }

    @Test
    void targetVariablesInsideReferencedCustomFieldsStillRequireTargetCategory() throws IOException {
        Path file = this.write("custom-target-hidden.json", """
                {
                  "schemaVersion": 1,
                  "wheels": {
                    "world": [
                      {"displayName":"隐藏目标变量","icon":"minecraft:paper",
                       "template":"{player.custom.help}","category":"always",
                       "customs":{"help":{"name":"帮助","text":"去{target.x}"}}}
                    ],
                    "inventory": []
                  }
                }
                """);
        IOException error = assertThrows(IOException.class, () -> ConfigManager.readAndValidate(file));
        assertTrue(error.getMessage().contains("target variables"));
        assertTrue(error.getMessage().contains("always"));
    }

    @Test
    void itemVariablesInsideCustomFieldsRemainInventoryOnly() throws IOException {
        Path file = this.write("custom-item-world.json", """
                {
                  "schemaVersion": 1,
                  "wheels": {
                    "world": [
                      {"displayName":"坏物品变量","icon":"minecraft:paper",
                       "template":"{player.custom.help}","category":"always",
                       "customs":{"help":{"name":"帮助","text":"{item.name}"}}}
                    ],
                    "inventory": []
                  }
                }
                """);
        IOException error = assertThrows(IOException.class, () -> ConfigManager.readAndValidate(file));
        assertTrue(error.getMessage().contains("item variables"));
    }

    @Test
    void malformedCustomDefinitionsAreRejected() throws IOException {
        String base = "{\"schemaVersion\":1,\"wheels\":{\"world\":[{\"displayName\":\"x\",\"icon\":\"minecraft:paper\","
                + "\"template\":%s,\"category\":\"always\",\"customs\":%s}],\"inventory\":[]}}";
        String help = "{\"help\":{\"name\":\"帮助\",\"text\":\"/help\"}}";
        assertError(this.write("custom-bare.json", base.formatted("\"{player.custom}\"", help)), "malformed custom placeholder");
        assertError(this.write("custom-nested.json", base.formatted("\"{player.custom.help}\"",
                "{\"help\":{\"name\":\"帮助\",\"text\":\"/say {player.custom.help}\"}}")), "another custom placeholder");
        assertError(this.write("custom-empty-name.json", base.formatted("\"{player.custom.help}\"",
                "{\"help\":{\"name\":\" \",\"text\":\"/help\"}}")), "name is empty");
        assertError(this.write("custom-invalid-id.json", base.formatted("\"{player.custom.help}\"",
                "{\"Help\":{\"name\":\"帮助\",\"text\":\"/help\"}}")), "invalid id");
        assertError(this.write("custom-missing-text.json", base.formatted("\"{player.custom.help}\"",
                "{\"help\":{\"name\":\"帮助\"}}")), "text is empty");
    }


    @Test
    void customHoverLengthBoundaryIsEnforced() throws IOException {
        String prefix = "{\"schemaVersion\":1,\"wheels\":{\"world\":[{\"displayName\":\"x\",\"icon\":\"minecraft:paper\","
                + "\"template\":\"{player.custom.help}\",\"category\":\"always\",\"customs\":{\"help\":{\"name\":\"帮助\","
                + "\"text\":\"/help\",\"hover\":\"";
        String suffix = "\"}}}],\"inventory\":[]}}";
        String okayHover = "1".repeat(CustomShareLinks.MAX_HOVER_LENGTH);
        SilentVoicerConfig loaded = ConfigManager.readAndValidate(
                this.write("custom-hover-128.json", prefix + okayHover + suffix));
        assertEquals(128, loaded.wheels.world.get(0).customs().get("help").hover().length());
        assertError(this.write("custom-hover-129.json", prefix + "1".repeat(129) + suffix),
                "hover is longer than 128 characters");
    }


    @Test
    void nestedCustomPlaceholderFromBrokenInsertionIsRejected() throws IOException {
        Path file = this.write("custom-nested-template.json", """
                {
                  "schemaVersion": 1,
                  "wheels": {
                    "world": [
                      {"displayName":"broken","icon":"minecraft:paper",
                       "template":"{player.custom.h{player.custom.help}ello}","category":"always",
                       "customs":{"help":{"name":"帮助","text":"/help"}}}
                    ],
                    "inventory": []
                  }
                }
                """);
        IOException error = assertThrows(IOException.class, () -> ConfigManager.readAndValidate(file));
        assertTrue(error.getMessage().contains("nested braces around a custom placeholder"), error.getMessage());
    }


    @Test
    void inventoryItemCustomLinkLoadsWithItemVariables() throws IOException {
        Path file = this.write("custom-item-valid.json", """
                {
                  "schemaVersion": 1,
                  "wheels": {
                    "world": [],
                    "inventory": [
                      {"displayName":"物品链接","icon":"minecraft:paper","template":"{item.custom.info}",
                       "category":"always","customs":{"info":{"name":"查看{item.name}",
                       "text":"/say 我有 {item.name} x{item.count}","hover":"物品信息"}}}
                    ]
                  }
                }
                """);
        Phrase loaded = ConfigManager.readAndValidate(file).wheels.inventory.get(0);
        assertEquals("查看{item.name}", loaded.customs().get("info").name());
        assertTrue(loaded.usesItemVariables());
    }

    @Test
    void inventoryRejectsTargetCustomLinks() throws IOException {
        Path file = this.write("custom-target-inventory.json", """
                {
                  "schemaVersion": 1,
                  "wheels": {
                    "world": [],
                    "inventory": [
                      {"displayName":"错类","icon":"minecraft:paper","template":"{target.custom.tp}",
                       "category":"target","customs":{"tp":{"name":"传送","text":"/tp @s 1 2 3"}}}
                    ]
                  }
                }
                """);
        IOException error = assertThrows(IOException.class, () -> ConfigManager.readAndValidate(file));
        assertTrue(error.getMessage().contains("target custom links are only available in wheels.world"));
    }

    @Test
    void worldRejectsItemCustomLinks() throws IOException {
        Path file = this.write("custom-item-world.json", """
                {
                  "schemaVersion": 1,
                  "wheels": {
                    "world": [
                      {"displayName":"错类","icon":"minecraft:paper","template":"{item.custom.info}",
                       "category":"always","customs":{"info":{"name":"查看","text":"/say hi"}}}
                    ],
                    "inventory": []
                  }
                }
                """);
        IOException error = assertThrows(IOException.class, () -> ConfigManager.readAndValidate(file));
        assertTrue(error.getMessage().contains("item variables"));
    }

    @Test
    void itemCustomNameVariableIsNotMistakenForCustomPlaceholder() throws IOException {
        Path file = this.write("item-custom-name-variable.json", """
                {
                  "schemaVersion": 1,
                  "wheels": {
                    "world": [],
                    "inventory": [
                      {"displayName":"物品信息","icon":"minecraft:name_tag",
                       "template":"自定义名={item.custom_name}","category":"always"}
                    ]
                  }
                }
                """);
        SilentVoicerConfig loaded = ConfigManager.readAndValidate(file);
        assertTrue(loaded.wheels.inventory.get(0).usesItemVariables());
    }

    private static void assertError(Path file, String expected) throws IOException {
        IOException error = assertThrows(IOException.class, () -> ConfigManager.readAndValidate(file));
        assertTrue(error.getMessage().contains(expected),
                "Expected error containing '" + expected + "', got: " + error.getMessage());
    }

    private Path oneInventoryPhrase(String category, String template) throws IOException {
        String json = "{\"schemaVersion\":1,\"wheels\":{\"world\":[],\"inventory\":["
                + "{\"displayName\":\"p\",\"icon\":\"minecraft:paper\",\"template\":"
                + com.google.gson.JsonParser.parseString("\"" + template.replace("\"", "\\\"") + "\"")
                + ",\"category\":\"" + category + "\"}]}}";
        return this.write("category-" + category + "-" + template.hashCode() + ".json", json);
    }

    @Test
    void inventoryAlwaysCannotUseItemVariables() throws IOException {
        List<Phrase> invalid = List.of(new Phrase("p", "minecraft:paper", "{item.name}", PhraseCategory.ALWAYS));
        IOException e = assertThrows(IOException.class,
                () -> ConfigManager.replacePhrases(WheelContext.INVENTORY, invalid));
        assertTrue(e.getMessage().contains("always") && e.getMessage().contains("item"));
    }

    @Test
    void inventoryItemCannotUseRecipeVariables() throws IOException {
        IOException e = assertThrows(IOException.class,
                () -> ConfigManager.readAndValidate(this.oneInventoryPhrase("item", "{recipe.missing}")));
        assertTrue(e.getMessage().contains("item") && e.getMessage().contains("recipe"));
    }

    @Test
    void inventoryRecipeCannotUseItemVariables() throws IOException {
        IOException e = assertThrows(IOException.class,
                () -> ConfigManager.readAndValidate(this.oneInventoryPhrase("recipe", "{item.name}")));
        assertTrue(e.getMessage().contains("recipe") && e.getMessage().contains("item"));
    }

    @Test
    void inventoryRejectsWorldTargetCategory() throws IOException {
        IOException e = assertThrows(IOException.class,
                () -> ConfigManager.readAndValidate(this.oneInventoryPhrase("target", "hello")));
        assertTrue(e.getMessage().contains("not valid for wheels.inventory"));
    }

    @Test
    void recipeFieldsAreCheckedOnlyForReferencedActions() throws IOException {
        for (String field : List.of("name", "text", "hover")) {
            String token = "{recipe.missing}";
            CustomAction action = new CustomAction(field.equals("name") ? token : "材料",
                    field.equals("text") ? token : "查看", field.equals("hover") ? token : null);
            for (WheelContext context : WheelContext.values()) {
                for (PhraseCategory category : PhraseCategory.forWheel(context)) {
                    SilentVoicerConfig input = new SilentVoicerConfig();
                    Phrase phrase = new Phrase("材料", "minecraft:paper", "{player.custom.help}",
                            category, Map.of("help", action));
                    input.phrases(context).add(phrase);
                    String json = new Gson().toJson(input);
                    Path file = this.write("action.json", json);
                    if (category == PhraseCategory.RECIPE) {
                        Phrase valid = ConfigManager.readAndValidate(file).wheels.inventory.getFirst();
                        String marker = PhraseRenderer.render(valid, Map.of("recipe.missing", "木板x2"));
                        var result = CustomShareLinks.decode(marker.substring(CustomShareLinks.PREFIX.length(),
                                marker.length() - 1));
                        assertEquals("木板x2", switch (field) {
                            case "name" -> result.name();
                            case "text" -> result.text();
                            default -> result.hover();
                        });
                    } else {
                        IOException error = assertThrows(IOException.class, () -> ConfigManager.readAndValidate(file));
                        assertTrue(error.getMessage().contains("[0].customs.help." + field), error.getMessage());
                        assertTrue(error.getMessage().contains("wheels.inventory"));
                        assertEquals(json, Files.readString(file));
                    }
                    Files.writeString(file, json.replace("{player.custom.help}", "未引用"));
                    Phrase unused = ConfigManager.readAndValidate(file).phrases(context).getFirst();
                    assertFalse(unused.usesRecipeVariables());
                    assertEquals(action, unused.customs().get("help"));
                }
            }
        }
    }

    @Test
    void worldCannotUseRecipeVariables() throws IOException {
        String json = "{\"schemaVersion\":1,\"wheels\":{\"world\":["
                + "{\"displayName\":\"p\",\"icon\":\"minecraft:paper\","
                + "\"template\":\"{recipe.missing}\",\"category\":\"always\"}],"
                + "\"inventory\":[]}}";
        IOException e = assertThrows(IOException.class,
                () -> ConfigManager.readAndValidate(this.write("world-recipe.json", json)));
        assertTrue(e.getMessage().contains("recipe variables"));
    }

    @Test
    void legacyInventoryItemPhraseMigratesToItemCategory() throws IOException {
        Path file = this.write("legacy-inventory-item.json", """
                {
                  "schemaVersion": 1,
                  "wheels": {
                    "world": [],
                    "inventory": [
                      {"displayName":"legacy","icon":"minecraft:paper",
                       "template":"我有{item.name}","category":"always"}
                    ]
                  }
                }
                """);
        SilentVoicerConfig loaded = ConfigManager.readAndValidate(file);
        assertEquals(PhraseCategory.ITEM, loaded.wheels.inventory.getFirst().category());
    }

    @Test
    void sameKindRadiusOutsideOneToSixteenIsRejected() {
        Phrase bad = new Phrase("bad", "minecraft:paper", "{target.same_kind:17}", PhraseCategory.TARGET);
        IOException e = assertThrows(IOException.class,
                () -> ConfigManager.replacePhrases(WheelContext.WORLD, List.of(bad)));
        assertTrue(e.getMessage().contains("target.same_kind"));
        Phrase zero = new Phrase("bad0", "minecraft:paper", "{target.same_kind:0}", PhraseCategory.TARGET);
        assertThrows(IOException.class, () -> ConfigManager.replacePhrases(WheelContext.WORLD, List.of(zero)));
    }

    @Test
    void sameKindRadiusWithLeadingZeroIsRejected() {
        Phrase one = new Phrase("lead1", "minecraft:paper", "{target.same_kind:01}", PhraseCategory.TARGET);
        assertThrows(IOException.class, () -> ConfigManager.replacePhrases(WheelContext.WORLD, List.of(one)));
        Phrase sixteen = new Phrase("lead16", "minecraft:paper", "{target.same_kind:016}", PhraseCategory.TARGET);
        assertThrows(IOException.class, () -> ConfigManager.replacePhrases(WheelContext.WORLD, List.of(sixteen)));
    }

}
