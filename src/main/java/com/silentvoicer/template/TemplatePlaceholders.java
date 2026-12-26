package com.silentvoicer.template;

import java.util.Set;
import java.util.regex.Matcher;

/** Helpers for editing brace-delimited template placeholders. */
public final class TemplatePlaceholders {
    private TemplatePlaceholders() {
    }

    /** Match the renderer's syntax. Unknown tokens remain literal and can still be saved. */
    public static String firstUnknown(String template, Set<String> variables, Set<String> customIds) {
        Matcher matcher = TemplateRenderer.PLACEHOLDER.matcher(template);
        while (matcher.find()) {
            String key = template.substring(matcher.start() + 1, matcher.end() - 1);
            if (variables.contains(key)) {
                continue;
            }
            if ((key.startsWith("player.custom.") || key.startsWith("target.custom.")
                    || key.startsWith("item.custom.")) && customIds.contains(key.substring(key.lastIndexOf('.') + 1))) {
                continue;
            }
            return matcher.group();
        }
        return null;
    }

    /** True when the caret is strictly inside an (even malformed or nested) brace pair. */
    public static boolean isCaretInsidePlaceholder(String template, int caret) {
        if (template == null) {
            return false;
        }
        int pos = Math.max(0, Math.min(caret, template.length()));
        int depth = 0;
        int open = -1;
        for (int i = 0; i < template.length(); i++) {
            char c = template.charAt(i);
            if (c == '{') {
                if (depth == 0) {
                    open = i;
                }
                depth++;
            } else if (c == '}' && depth > 0) {
                depth--;
                if (depth == 0) {
                    if (open < pos && pos <= i) {
                        return true;
                    }
                    open = -1;
                }
            }
        }
        return depth > 0 && open >= 0 && open < pos;
    }
}
