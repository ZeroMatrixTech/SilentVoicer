package com.silentvoicer.config;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** One configurable wheel phrase. */
public record Phrase(String displayName, String icon, String template, PhraseCategory category,
                    Map<String, CustomAction> customs) {
    private static final Pattern CUSTOM_REFERENCE = Pattern.compile("\\{(?:player|target|item)\\.custom\\.([a-z0-9_]+)}");

    public Phrase(String displayName, String icon, String template) {
        this(displayName, icon, template, null, Map.of());
    }

    public Phrase(String displayName, String icon, String template, PhraseCategory category) {
        this(displayName, icon, template, category, Map.of());
    }

    public Phrase {
        category = category != null ? category : inferCategory(template);
        customs = customs == null || customs.isEmpty()
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(customs));
    }

    /** Old configs have no category; infer the safe condition from target placeholders. */
    private static PhraseCategory inferCategory(String template) {
        return template != null && template.contains("{target.") ? PhraseCategory.TARGET : PhraseCategory.ALWAYS;
    }

    public boolean usesTargetVariables() {
        return this.template != null && (this.template.contains("{target.")
                || this.referencedCustomFieldsContain("{target."));
    }

    public boolean usesItemVariables() {
        return this.template != null && (this.template.contains("{item.")
                || this.referencedCustomFieldsContain("{item."));
    }

    public boolean usesRecipeVariables() {
        return this.template != null && this.template.contains("{recipe.");
    }

    /** Fields of a custom action count for context checks only when the template references it. */
    private boolean referencedCustomFieldsContain(String marker) {
        if (this.template == null || this.customs.isEmpty()) {
            return false;
        }
        Matcher matcher = CUSTOM_REFERENCE.matcher(this.template);
        while (matcher.find()) {
            CustomAction action = this.customs.get(matcher.group(1));
            if (action == null) {
                continue;
            }
            if (contains(action.name(), marker) || contains(action.text(), marker)
                    || contains(action.hover(), marker)) {
                return true;
            }
        }
        return false;
    }

    private static boolean contains(String value, String marker) {
        return value != null && value.contains(marker);
    }
}
