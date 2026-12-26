package com.silentvoicer.ui;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.silentvoicer.config.PhraseCategory;
import com.silentvoicer.config.WheelContext;
import com.silentvoicer.template.PhrasePreview;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PhraseChoicesTest {
    private static Set<String> variables;

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(VanillaRegistries.createWorldLookup())
                .forEach(pending -> pending.apply());
        variables = PhrasePreview.variables(null).keySet();
    }

    private static List<String> keys(WheelContext wheel, PhraseCategory category) {
        return PhraseChoices.variables(variables, wheel, category).stream()
                .map(PhraseChoices.Choice::value).toList();
    }

    @Test
    void allCategoriesOnlyOfferVariablesFromTheirSnapshot() {
        for (WheelContext wheel : WheelContext.values()) {
            for (PhraseCategory category : PhraseCategory.forWheel(wheel)) {
                List<String> options = keys(wheel, category);
                assertTrue(options.containsAll(List.of("player.x", "world.clock")));
                assertEquals(category == PhraseCategory.ITEM, options.contains("item.count"));
                assertEquals(category == PhraseCategory.RECIPE, options.contains("recipe.missing"));
                assertEquals(Set.of(PhraseCategory.TARGET, PhraseCategory.BLOCK, PhraseCategory.ENTITY)
                        .contains(category), options.contains("target.name"));
                long radii = options.stream().filter(key -> key.startsWith("target.same_kind:")).count();
                assertEquals(category == PhraseCategory.TARGET || category == PhraseCategory.ENTITY ? 16 : 0, radii);
            }
        }
    }

    @Test
    void everyPreviewKeyHasBothDescriptionsAndAppearsInSomePicker() throws IOException {
        for (String locale : List.of("zh_cn", "en_us")) {
            try (var reader = new InputStreamReader(getClass().getResourceAsStream(
                    "/assets/silentvoicer/lang/" + locale + ".json"), StandardCharsets.UTF_8)) {
                JsonObject labels = JsonParser.parseReader(reader).getAsJsonObject();
                for (String key : variables) {
                    assertFalse(labels.get(PhraseChoices.descriptionKey(key)).getAsString().isBlank(), key);
                    assertTrue(Arrays.stream(WheelContext.values()).anyMatch(wheel ->
                            Arrays.stream(PhraseCategory.forWheel(wheel))
                                    .anyMatch(category -> PhraseChoices.available(key, wheel, category))), key);
                }
            }
        }
    }

    @Test
    void searchRanksExactIdsFirstAndFindsTranslatedDescriptions() {
        var count = new PhraseChoices.Choice("item.count", "物品数量", null);
        var examples = List.of(new PhraseChoices.Choice("recipe.result.count", "每次合成产量", null), count);
        assertEquals(List.of(count), PhraseChoices.search(examples, "{item.count}"));
        assertEquals(List.of(count), PhraseChoices.search(examples, "数量"));
        assertTrue(PhraseChoices.search(examples, "notfound").isEmpty());
        assertEquals(examples, PhraseChoices.search(examples, " "));
        var icons = PhraseChoices.icons();
        assertTrue(icons.size() > 100);
        assertTrue(icons.stream().noneMatch(entry -> entry.icon().isEmpty()));
        assertEquals("minecraft:diamond", PhraseChoices.search(icons, "DIAMOND").getFirst().value());
        assertEquals("minecraft:oak_slab", PhraseChoices.search(icons, "oak slab").getFirst().value());
    }
}
