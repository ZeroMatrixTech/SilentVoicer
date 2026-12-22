package com.silentvoicer.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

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
        } finally {
            pathField.set(null, oldPath);
            configField.set(null, oldConfig);
        }
    }

    @Test
    void loadFailureBlocksDiskWritesButKeepsSessionChanges() throws Exception {
        Path file = this.write("blocked.json", "{\"sentinel\":true}");
        byte[] before = Files.readAllBytes(file);
        Field loadField = ConfigManager.class.getDeclaredField("loadFailed");
        Field pathField = ConfigManager.class.getDeclaredField("configPath");
        Field configField = ConfigManager.class.getDeclaredField("config");
        loadField.setAccessible(true);
        pathField.setAccessible(true);
        configField.setAccessible(true);
        boolean oldLoad = loadField.getBoolean(null);
        Object oldPath = pathField.get(null);
        SilentVoicerConfig oldConfig = ConfigManager.get();
        try {
            configField.set(null, new SilentVoicerConfig());
            pathField.set(null, file);
            loadField.setBoolean(null, true);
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
            loadField.setBoolean(null, oldLoad);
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
}
