package com.silentvoicer.config;

/** One configurable wheel phrase. */
public record Phrase(String displayName, String icon, String template, PhraseCategory category) {
    public Phrase(String displayName, String icon, String template) {
        this(displayName, icon, template, null);
    }

    public Phrase(String displayName, String icon, String template, PhraseCategory category) {
        this.displayName = displayName;
        this.icon = icon;
        this.template = template;
        this.category = category != null ? category : inferCategory(template);
    }

    /** Old configs have no category; infer the safe condition from target placeholders. */
    private static PhraseCategory inferCategory(String template) {
        return template != null && template.contains("{target.") ? PhraseCategory.TARGET : PhraseCategory.ALWAYS;
    }

    public boolean usesTargetVariables() {
        return this.template != null && this.template.contains("{target.");
    }

    public boolean usesItemVariables() {
        return this.template != null && this.template.contains("{item.");
    }
}
