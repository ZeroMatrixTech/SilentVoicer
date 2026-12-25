package com.silentvoicer.recipe;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class MissingSeparatorLocalizationTest {
    private static JsonObject lang(String code) throws Exception {
        var in = MissingSeparatorLocalizationTest.class.getResourceAsStream("/assets/silentvoicer/lang/" + code + ".json");
        assertNotNull(in);
        try (var reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    @Test
    void missingSeparatorFollowsTheSelectedLanguage() throws Exception {
        assertEquals(", ", lang("en_us").get("screen.silentvoicer.recipe.missing_separator").getAsString());
        assertEquals("、", lang("zh_cn").get("screen.silentvoicer.recipe.missing_separator").getAsString());
    }
}
