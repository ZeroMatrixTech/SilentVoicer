package com.silentvoicer.config;

import com.google.gson.annotations.SerializedName;

/** When a phrase is allowed to appear on the wheel. */
public enum PhraseCategory {
    @SerializedName("always") ALWAYS("screen.silentvoicer.phrase_category.always"),
    @SerializedName("target") TARGET("screen.silentvoicer.phrase_category.target"),
    @SerializedName("block") BLOCK("screen.silentvoicer.phrase_category.block"),
    @SerializedName("entity") ENTITY("screen.silentvoicer.phrase_category.entity");

    private final String translationKey;

    PhraseCategory(String translationKey) {
        this.translationKey = translationKey;
    }

    public static PhraseCategory fromConfigName(String name) {
        return switch (name) {
            case "always" -> ALWAYS;
            case "target" -> TARGET;
            case "block" -> BLOCK;
            case "entity" -> ENTITY;
            default -> throw new IllegalArgumentException("Unknown phrase category '" + name
                    + "'. Expected: always, target, block or entity.");
        };
    }

    public boolean isAvailable(boolean blockTarget, boolean entityTarget) {
        return switch (this) {
            case ALWAYS -> true;
            case TARGET -> blockTarget || entityTarget;
            case BLOCK -> blockTarget;
            case ENTITY -> entityTarget;
        };
    }

    public String translationKey() {
        return this.translationKey;
    }

    public String descriptionKey() {
        return this.translationKey + ".description";
    }
}
