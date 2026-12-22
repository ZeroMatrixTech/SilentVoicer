package com.silentvoicer.config;

/** One named custom action link inside a phrase. Hover text is optional. */
public record CustomAction(String name, String text, String hover) {
    public CustomAction(String name, String text) {
        this(name, text, null);
    }

    public CustomAction {
        if (hover != null && hover.isBlank()) {
            hover = null;
        }
    }
}
