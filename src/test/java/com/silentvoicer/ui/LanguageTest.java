package com.silentvoicer.ui;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class LanguageTest {
    private static JsonObject language(String locale) throws IOException {
        String path = "/assets/silentvoicer/lang/" + locale + ".json";
        try (var stream = Objects.requireNonNull(LanguageTest.class.getResourceAsStream(path), path);
             var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    @Test
    void bothLanguagesSupplyTheSameMessagesAndPlaceholders() throws IOException {
        var english = language("en_us");
        var chinese = language("zh_cn");
        assertEquals(english.keySet(), chinese.keySet());
        var tokens = Pattern.compile("%(?:%|(?:\\d+\\$)?s)|\\{[a-z0-9._:]+}");
        for (String key : english.keySet()) {
            String en = english.get(key).getAsString();
            String zh = chinese.get(key).getAsString();
            assertFalse(en.isBlank() || zh.isBlank(), key);
            assertEquals(tokens.matcher(en).results().map(m -> m.group()).sorted().toList(),
                    tokens.matcher(zh).results().map(m -> m.group()).sorted().toList(), key);
        }
    }
}
