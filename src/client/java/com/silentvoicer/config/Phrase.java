package com.silentvoicer.config;

/** One configurable wheel phrase. Step 1 treats the template as plain text. */
public record Phrase(String displayName, String icon, String template) {
}
