package com.silentvoicer.template;

/** Small caret helpers for editing brace-delimited template placeholders. */
public final class TemplatePlaceholders {
    private TemplatePlaceholders() {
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
