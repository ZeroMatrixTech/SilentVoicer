package com.silentvoicer.config;

import java.util.ArrayList;
import java.util.List;

public final class SilentVoicerConfig {
    public int schemaVersion = 1;
    public boolean cancelOnDamage = true;
    public int wheelBackgroundOpacity = 30;
    public int wheelSurfaceOpacity = 65;
    public Wheels wheels = new Wheels();

    public List<Phrase> phrases(WheelContext context) {
        return switch (context) {
            case WORLD -> this.wheels.world;
            case INVENTORY -> this.wheels.inventory;
        };
    }

    public static final class Wheels {
        public List<Phrase> world = new ArrayList<>();
        public List<Phrase> inventory = new ArrayList<>();
    }
}
