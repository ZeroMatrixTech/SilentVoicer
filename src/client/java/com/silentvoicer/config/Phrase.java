package com.silentvoicer.config;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** One configurable wheel phrase. */
public record Phrase(String displayName, String icon, String template, PhraseCategory category,
                    Map<String, CustomAction> customs, ExtensionFields extensions) {
    private static final Pattern CUSTOM_REFERENCE = Pattern.compile("\\{(?:player|target|item)\\.custom\\.([a-z0-9_]+)}");

    public Phrase(String displayName, String icon, String template) {
        this(displayName, icon, template, null, Map.of());
    }

    public Phrase(String displayName, String icon, String template, PhraseCategory category) {
        this(displayName, icon, template, category, Map.of());
    }

    public Phrase(String displayName, String icon, String template, PhraseCategory category,
                  Map<String, CustomAction> customs) {
        this(displayName, icon, template, category, customs, null);
    }

    /** Edits and copies inherit only the phrase's fields. Each action carries its own extensions. */
    public Phrase withExtensionsFrom(Phrase source) {
        return source == null || extensions == source.extensions ? this
                : new Phrase(displayName, icon, template, category, customs, source.extensions);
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

    /** Custom ids actually referenced by the template (the same regex used by context checks). */
    public Set<String> referencedCustomIds() {
        if (this.template == null || this.customs.isEmpty()) {
            return Set.of();
        }
        Set<String> referenced = new LinkedHashSet<>();
        Matcher matcher = CUSTOM_REFERENCE.matcher(this.template);
        while (matcher.find()) {
            if (this.customs.containsKey(matcher.group(1))) {
                referenced.add(matcher.group(1));
            }
        }
        return Set.copyOf(referenced);
    }

    public boolean usesTargetVariables() {
        return variablePath("{target.") != null;
    }

    public boolean usesItemVariables() {
        return variablePath("{item.") != null;
    }

    public boolean usesRecipeVariables() {
        return recipeVariablePath() != null;
    }

    String recipeVariablePath() {
        return variablePath("{recipe.");
    }

    /** Return a config path only for the template or an action it actually references. */
    private String variablePath(String marker) {
        if (template != null && template.contains(marker)) {
            return "template";
        }
        for (String id : referencedCustomIds()) {
            CustomAction action = customs.get(id);
            String field = action == null ? null : action.fieldContaining(marker);
            if (field != null) {
                return "customs." + id + "." + field;
            }
        }
        return null;
    }
}
