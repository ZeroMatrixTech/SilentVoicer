package com.silentvoicer.config;

import java.io.IOException;

/** The settings screen owns this draft so immediate toggle saves cannot persist unfinished sliders. */
public final class OpacityDraft {
    public int worldBackdropOpacity = ConfigManager.get().worldBackdropOpacity;
    public int worldSurfaceOpacity = ConfigManager.get().worldSurfaceOpacity;
    public int inventoryBackdropOpacity = ConfigManager.get().inventoryBackdropOpacity;
    public int inventorySurfaceOpacity = ConfigManager.get().inventorySurfaceOpacity;

    public void save() throws IOException {
        OpacityDraft previous = new OpacityDraft();
        apply();
        try {
            ConfigManager.save();
        } catch (IOException e) {
            previous.apply();
            throw e;
        }
    }

    private void apply() {
        ConfigManager.setWorldBackdropOpacity(worldBackdropOpacity);
        ConfigManager.setWorldSurfaceOpacity(worldSurfaceOpacity);
        ConfigManager.setInventoryBackdropOpacity(inventoryBackdropOpacity);
        ConfigManager.setInventorySurfaceOpacity(inventorySurfaceOpacity);
    }
}
