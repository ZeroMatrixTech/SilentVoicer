package com.silentvoicer.companion;

import com.silentvoicer.template.ColorCodes;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/** Immutable server-owned phrases. Disk, commands and network snapshots share these bounds. */
public record PresetBook(long revision, List<Entry> entries) {
    public static final int MAX_ENTRIES = 32;
    public static final int MAX_ID = 32;
    public static final int MAX_NAME = 32;
    public static final int MAX_TEXT = 256;
    private static final Pattern ID = Pattern.compile("[a-z0-9_]{1," + MAX_ID + "}");
    private static final Pattern MARKER = Pattern.compile("\\[SV", Pattern.CASE_INSENSITIVE);

    public PresetBook {
        if (revision < 0 || entries == null || entries.size() > MAX_ENTRIES) {
            throw new IllegalArgumentException("Expected a non-negative revision and up to " + MAX_ENTRIES + " presets.");
        }
        Set<String> ids = new HashSet<>();
        for (Entry entry : entries) {
            if (entry == null || !ids.add(entry.id())) {
                throw new IllegalArgumentException("Each preset must have a unique ID.");
            }
        }
        entries = List.copyOf(entries);
    }

    public record Entry(String id, String wheel, String name, String text) {
        public Entry {
            if (id == null || !ID.matcher(id).matches()) {
                throw new IllegalArgumentException("Preset ID must match " + ID.pattern());
            }
            if (!"world".equals(wheel) && !"inventory".equals(wheel)) {
                throw new IllegalArgumentException("Expected world or inventory.");
            }
            requireLiteral(name, "name", MAX_NAME);
            requireLiteral(text, "text", MAX_TEXT);
        }
    }

    public static boolean containsMarker(String text) {
        return MARKER.matcher(text).find();
    }

    private static void requireLiteral(String value, String field, int maxLength) {
        if (value == null || value.length() > maxLength || blankOrCommand(value)
                || value.codePoints().anyMatch(PresetBook::forbidden)
                || containsMarker(value) || !ColorCodes.translateAmpersand(value).equals(value)) {
            throw new IllegalArgumentException("Preset " + field + " must be 1-" + maxLength
                    + " plain characters without commands, SV markers, variables or formatting.");
        }
    }

    private static boolean blankOrCommand(String value) {
        var first = value.codePoints().dropWhile(c -> Character.isWhitespace(c) || Character.isSpaceChar(c))
                .findFirst();
        return first.isEmpty() || first.getAsInt() == '/';
    }

    private static boolean forbidden(int c) {
        return switch (Character.getType(c)) {
            case Character.CONTROL, Character.FORMAT, Character.SURROGATE,
                    Character.LINE_SEPARATOR, Character.PARAGRAPH_SEPARATOR -> true;
            default -> c == '§' || c == '{' || c == '}';
        };
    }
}
