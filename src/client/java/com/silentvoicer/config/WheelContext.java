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
}
