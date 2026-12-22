package com.silentvoicer.config;

public enum WheelContext {
    WORLD("screen.silentvoicer.context.world"),
    INVENTORY("screen.silentvoicer.context.inventory");

    private final String translationKey;

    WheelContext(String translationKey) {
        this.translationKey = translationKey;
    }

    public String translationKey() {
        return this.translationKey;
    }

    /** The non-player custom action class inserted in this wheel context. */
    public String contextCustomPrefix() {
        return this == WORLD ? "target.custom." : "item.custom.";
    }
}
