package com.silentvoicer.config;

import java.util.ArrayList;
import java.util.List;

public final class SilentVoicerConfig {
    public int schemaVersion = 1;
    public boolean cancelOnDamage = true;
    public boolean showCategoryTooltips = true;
    public boolean showJoinHint = true;
    public int worldBackdropOpacity = 30;
    public int inventoryBackdropOpacity = 30;
    public int worldSurfaceOpacity = 65;
    public int inventorySurfaceOpacity = 65;
    public Wheels wheels = new Wheels();
    ExtensionFields extensions;

    public List<Phrase> phrases(WheelContext context) {
        return switch (context) {
            case WORLD -> this.wheels.world;
            case INVENTORY -> this.wheels.inventory;
        };
    }

    public static final class Wheels {
        public List<Phrase> world = new ArrayList<>();
        public List<Phrase> inventory = new ArrayList<>();
        ExtensionFields extensions;
    }
}
