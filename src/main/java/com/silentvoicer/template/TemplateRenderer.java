package com.silentvoicer.template;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Replaces known {name} placeholders in a phrase template with snapshot values. */
public final class TemplateRenderer {
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([a-z][a-z0-9_.]*)\\}");

    private TemplateRenderer() {
    }

    /**
     * Unknown placeholders stay exactly as written. A known variable that has no value is
     * supplied as an empty string in the snapshot, so it disappears from the result.
     */
    public static String render(String template, Map<String, String> variables) {
        Matcher matcher = PLACEHOLDER.matcher(template);
        StringBuilder result = new StringBuilder(template.length());
        while (matcher.find()) {
            String value = variables.get(matcher.group(1));
            if (value == null) {
                matcher.appendReplacement(result, Matcher.quoteReplacement(matcher.group(0)));
            } else {
                matcher.appendReplacement(result, Matcher.quoteReplacement(sanitize(value)));
            }
        }
        matcher.appendTail(result);
        return result.toString();
    }

    /** Keep a substituted value on one plain-text line (no control or formatting codes). */
    private static String sanitize(String value) {
        StringBuilder result = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (Character.isISOControl(c) || c == '\u00A7') {
                result.append(' ');
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }
}
