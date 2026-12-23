package com.silentvoicer.config;

import com.google.gson.Gson;
import java.util.Map;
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
    @Test
    void customsSurviveGsonRoundTrip() {
        Phrase phrase = new Phrase("x", "minecraft:paper", "{player.custom.help}", PhraseCategory.ALWAYS,
                Map.of("help", new CustomAction("帮助", "/help", "提示")));
        Gson gson = new Gson();
        String json = gson.toJson(phrase);
        assertTrue(json.contains("\"customs\""));
        Phrase decoded = gson.fromJson(json, Phrase.class);
        assertEquals(phrase.customs(), decoded.customs());
        assertEquals("提示", decoded.customs().get("help").hover());
    }

    @Test
    void inventoryAvailabilityUsesNewCategories() {
        assertTrue(PhraseCategory.ALWAYS.isAvailableInInventory(false, false));
        assertFalse(PhraseCategory.ITEM.isAvailableInInventory(false, false));
        assertTrue(PhraseCategory.ITEM.isAvailableInInventory(true, false));
        assertFalse(PhraseCategory.ITEM.isAvailableInInventory(false, true));
        assertTrue(PhraseCategory.RECIPE.isAvailableInInventory(false, true));
        assertFalse(PhraseCategory.TARGET.isAvailableInInventory(true, true));
    }

}
