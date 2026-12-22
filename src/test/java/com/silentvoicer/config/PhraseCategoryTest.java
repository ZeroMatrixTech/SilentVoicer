package com.silentvoicer.config;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PhraseCategoryTest {
    @Test
    void availabilityFollowsCurrentTarget() {
        assertTrue(PhraseCategory.ALWAYS.isAvailable(false, false));
        assertFalse(PhraseCategory.TARGET.isAvailable(false, false));
        assertTrue(PhraseCategory.TARGET.isAvailable(true, false));
        assertTrue(PhraseCategory.TARGET.isAvailable(false, true));
        assertTrue(PhraseCategory.BLOCK.isAvailable(true, false));
        assertFalse(PhraseCategory.BLOCK.isAvailable(false, true));
        assertTrue(PhraseCategory.ENTITY.isAvailable(false, true));
        assertFalse(PhraseCategory.ENTITY.isAvailable(true, false));
    }

    @Test
    void oldConfigWithoutCategoryIsInferredSafely() {
        Gson gson = new Gson();
        Phrase targetPhrase = gson.fromJson(
                "{\"displayName\":\"target\",\"icon\":\"minecraft:paper\",\"template\":\"看到 {target.name}\"}",
                Phrase.class);
        Phrase plainPhrase = gson.fromJson(
                "{\"displayName\":\"plain\",\"icon\":\"minecraft:paper\",\"template\":\"我在这里。\"}",
                Phrase.class);
        assertEquals(PhraseCategory.TARGET, targetPhrase.category());
        assertEquals(PhraseCategory.ALWAYS, plainPhrase.category());
    }

    @Test
    void explicitCategoryIsSerializedWithLowercaseName() {
        Phrase phrase = new Phrase("x", "minecraft:paper", "{target.name}", PhraseCategory.BLOCK);
        assertTrue(new Gson().toJson(phrase).contains("\"category\":\"block\""));
    }
}
