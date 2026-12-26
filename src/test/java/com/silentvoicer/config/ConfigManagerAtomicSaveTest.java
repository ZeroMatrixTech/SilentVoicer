package com.silentvoicer.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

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
