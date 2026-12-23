package com.silentvoicer.input;

import com.silentvoicer.config.Phrase;
import com.silentvoicer.config.PhraseCategory;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WheelControllerFilterTest {
    private static Phrase phrase(String name, PhraseCategory category) {
        return new Phrase(name, "minecraft:paper", "template", category);
    }

    @Test
    void noTargetShowsOnlyAlways() {
        List<Phrase> source = List.of(
                phrase("general", PhraseCategory.ALWAYS),
                phrase("any", PhraseCategory.TARGET),
                phrase("block", PhraseCategory.BLOCK),
                phrase("entity", PhraseCategory.ENTITY));
        assertEquals(List.of("general"), names(WheelController.filterPhrases(source, false, false)));
    }

    @Test
    void blockTargetShowsAlwaysTargetAndBlockOnly() {
        List<Phrase> source = List.of(
                phrase("general", PhraseCategory.ALWAYS),
                phrase("any", PhraseCategory.TARGET),
                phrase("block", PhraseCategory.BLOCK),
                phrase("entity", PhraseCategory.ENTITY));
        assertEquals(List.of("general", "any", "block"), names(WheelController.filterPhrases(source, true, false)));
    }

    @Test
    void entityTargetShowsAlwaysTargetAndEntityOnly() {
        List<Phrase> source = List.of(
                phrase("general", PhraseCategory.ALWAYS),
                phrase("any", PhraseCategory.TARGET),
                phrase("block", PhraseCategory.BLOCK),
                phrase("entity", PhraseCategory.ENTITY));
        assertEquals(List.of("general", "any", "entity"), names(WheelController.filterPhrases(source, false, true)));
    }

    private static List<String> names(List<Phrase> phrases) {
        return phrases.stream().map(Phrase::displayName).toList();
    }
    @Test
    void inventoryWheelShowsGeneralAndItemOnly() {
        List<Phrase> source = List.of(
                phrase("general", PhraseCategory.ALWAYS),
                phrase("item", PhraseCategory.ITEM),
                phrase("recipe", PhraseCategory.RECIPE),
                phrase("target", PhraseCategory.TARGET));
        assertEquals(List.of("general", "item"), names(WheelController.filterInventoryPhrases(source, true, false)));
    }

    @Test
    void recipeWheelShowsGeneralAndRecipeOnly() {
        List<Phrase> source = List.of(
                phrase("general", PhraseCategory.ALWAYS),
                phrase("item", PhraseCategory.ITEM),
                phrase("recipe", PhraseCategory.RECIPE),
                phrase("target", PhraseCategory.TARGET));
        assertEquals(List.of("general", "recipe"), names(WheelController.filterInventoryPhrases(source, false, true)));
    }

}
