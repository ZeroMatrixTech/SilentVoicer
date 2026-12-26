package com.silentvoicer.config;

import com.google.gson.annotations.SerializedName;

/** When a phrase is allowed to appear on the wheel. */
public enum PhraseCategory {
    @SerializedName("always") ALWAYS("screen.silentvoicer.phrase_category.always"),
    @SerializedName("target") TARGET("screen.silentvoicer.phrase_category.target"),
    @SerializedName("block") BLOCK("screen.silentvoicer.phrase_category.block"),
    @SerializedName("entity") ENTITY("screen.silentvoicer.phrase_category.entity"),
    @SerializedName("item") ITEM("screen.silentvoicer.phrase_category.item"),
    @SerializedName("recipe") RECIPE("screen.silentvoicer.phrase_category.recipe");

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
            case "item" -> ITEM;
            case "recipe" -> RECIPE;
            default -> throw new IllegalArgumentException("Unknown phrase category '" + name
                    + "'. Expected: always, target, block, entity, item or recipe.");
        };
    }

    public boolean isAvailable(boolean blockTarget, boolean entityTarget) {
        return switch (this) {
            case ALWAYS -> true;
            case TARGET -> blockTarget || entityTarget;
            case BLOCK -> blockTarget;
            case ENTITY -> entityTarget;
            case ITEM, RECIPE -> false;
        };
    }

    public boolean isAvailableInInventory(boolean hasItem, boolean hasRecipe) {
        return switch (this) {
            case ALWAYS -> true;
            case ITEM -> hasItem;
            case RECIPE -> hasRecipe;
            default -> false;
        };
    }

    /** Categories offered by the phrase editor for the given wheel context. */
    public static PhraseCategory[] forWheel(WheelContext context) {
        return context == WheelContext.WORLD
                ? new PhraseCategory[]{ALWAYS, TARGET, BLOCK, ENTITY}
                : new PhraseCategory[]{ALWAYS, ITEM, RECIPE};
    }

    public String configName() {
        return switch (this) {
            case ALWAYS -> "always";
            case TARGET -> "target";
            case BLOCK -> "block";
            case ENTITY -> "entity";
            case ITEM -> "item";
            case RECIPE -> "recipe";
        };
    }

    public String translationKey() {
        return this.translationKey;
    }

    public String descriptionKey(WheelContext context) {
        if (context == WheelContext.INVENTORY && this == ALWAYS) {
            return this.translationKey + ".inventory.description";
        }
        return this.translationKey + ".description";
    }
}
