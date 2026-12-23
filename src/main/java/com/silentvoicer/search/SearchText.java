package com.silentvoicer.search;

import java.util.Locale;

/** Case-insensitive, separator-insensitive matching used by recipe search. */
public final class SearchText {
    private SearchText() {
    }

    public static String normalize(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder result = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = Character.toLowerCase(text.charAt(i));
            if (Character.isLetterOrDigit(c)) {
                result.append(c);
            }
        }
        return result.toString();
    }

    /** Higher is better; 0 means no match. Terms should already be un-normalized names or ids. */
    public static int score(String query, String... terms) {
        String needle = normalize(query);
        if (needle.isEmpty()) {
            return 0;
        }
        int best = 0;
        for (String term : terms) {
            String value = normalize(term);
            if (value.isEmpty()) {
                continue;
            }
            if (value.equals(needle)) {
                best = Math.max(best, 100);
            } else if (value.startsWith(needle)) {
                best = Math.max(best, 60);
            } else if (value.contains(needle)) {
                best = Math.max(best, 30);
            }
        }
        return best;
    }
}
