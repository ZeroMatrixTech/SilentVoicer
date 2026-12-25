package com.silentvoicer.chat;

import com.silentvoicer.template.ColorCodes;

/** Sanitizes untrusted fields decoded from chat link payloads before they become Components. */
public final class ChatLinkSanitizer {
    private ChatLinkSanitizer() {
    }

    /** Keep text on one line: every ISO control character becomes a space. */
    public static String singleLine(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder result = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            result.append(Character.isISOControl(c) ? ' ' : c);
        }
        return result.toString();
    }

    /** Plain labels cannot carry legacy formatting. */
    public static String plainLabel(String value) {
        return ColorCodes.toPlainText(singleLine(value));
    }

    /** Custom link labels may carry our controlled colors, but may not escape [name]. */
    public static String customName(String value) {
        return singleLine(value).replace('[', '［').replace(']', '］');
    }
}
