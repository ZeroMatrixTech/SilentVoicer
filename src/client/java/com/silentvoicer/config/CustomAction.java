package com.silentvoicer.config;

/** One named custom action link inside a phrase. Hover text is optional. */
public record CustomAction(String name, String text, String hover, ExtensionFields extensions) {
    public CustomAction(String name, String text) {
        this(name, text, null);
    }

    public CustomAction(String name, String text, String hover) {
        this(name, text, hover, null);
    }

    /** Use the original action even if its map key is being renamed. */
    public CustomAction withExtensionsFrom(CustomAction source) {
        return source == null || extensions == source.extensions ? this
                : new CustomAction(name, text, hover, source.extensions);
    }

    String fieldContaining(String marker) {
        if (name != null && name.contains(marker)) {
            return "name";
        }
        if (text != null && text.contains(marker)) {
            return "text";
        }
        return hover != null && hover.contains(marker) ? "hover" : null;
    }

    public boolean usesRecipeVariables() {
        return fieldContaining("{recipe.") != null;
    }

    public CustomAction {
        if (hover != null && hover.isBlank()) {
            hover = null;
        }
    }
}
