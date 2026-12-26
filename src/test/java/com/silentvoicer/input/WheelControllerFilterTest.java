package com.silentvoicer.input;

import com.google.gson.Gson;
import com.silentvoicer.config.SilentVoicerConfig;
import com.silentvoicer.template.PhraseRenderer;
import com.silentvoicer.config.Phrase;
import com.silentvoicer.config.PhraseCategory;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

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
    void bundledRecipePhraseIsDirectlySelectableOnlyOnRecipeWheel() throws IOException {
        SilentVoicerConfig defaults;
        try (var reader = new InputStreamReader(getClass().getResourceAsStream(
                "/assets/silentvoicer/default_config.json"), StandardCharsets.UTF_8)) {
            defaults = new Gson().fromJson(reader, SilentVoicerConfig.class);
        }
        var inventory = defaults.wheels.inventory;
        var items = WheelController.filterInventoryPhrases(inventory, true, false);
        var recipes = WheelController.filterInventoryPhrases(inventory, false, true);
        assertEquals(8, items.size());
        assertEquals(items, recipes.subList(1, recipes.size()));
        Phrase report = recipes.getFirst();
        assertEquals(PhraseCategory.RECIPE, report.category());
        assertEquals("我要做橡木台阶x4，还差 橡木木板x2。", PhraseRenderer.render(report, Map.of(
                "recipe.result.name", "橡木台阶", "recipe.wanted", "4", "recipe.missing", "还差 橡木木板x2")));
        assertEquals("我要做橡木台阶x5，材料齐全。", PhraseRenderer.render(report, Map.of(
                "recipe.result.name", "橡木台阶", "recipe.wanted", "5", "recipe.missing", "材料齐全")));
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
