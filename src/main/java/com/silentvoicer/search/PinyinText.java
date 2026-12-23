package com.silentvoicer.search;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Offline pinyin index generated into assets/silentvoicer/pinyin/chars.tsv. */
public final class PinyinText {
    private static final Map<Character, String> SYLLABLES = load();

    private PinyinText() {
    }

    private static Map<Character, String> load() {
        Map<Character, String> map = new HashMap<>(24000);
        try (InputStream in = PinyinText.class.getResourceAsStream("/assets/silentvoicer/pinyin/chars.tsv")) {
            if (in == null) {
                return Map.of();
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    int tab = line.indexOf('\t');
                    if (tab == 1 && line.length() > 2) {
                        map.put(line.charAt(0), line.substring(tab + 1));
                    }
                }
            }
        } catch (IOException ignored) {
            return Map.of();
        }
        return map;
    }

    /** Concatenated tone-less full pinyin for Chinese characters; other letters/digits are kept. */
    public static String full(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            String syllable = SYLLABLES.get(c);
            if (syllable != null) {
                result.append(syllable);
            } else if (Character.isLetterOrDigit(c)) {
                result.append(Character.toLowerCase(c));
            }
        }
        return result.toString();
    }

    /** First letter of each Chinese syllable (xmmb for 橡木木板). */
    public static String initials(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            String syllable = SYLLABLES.get(text.charAt(i));
            if (syllable != null && !syllable.isEmpty()) {
                result.append(syllable.charAt(0));
            }
        }
        return result.toString();
    }
}
