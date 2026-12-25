package com.silentvoicer.recipe;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TagLabelLocalizationTest {
    private static final List<String> TAGS = List.of(
            "acacia_logs",
            "bamboo_blocks",
            "banners",
            "birch_logs",
            "book_cloning_target",
            "bundles",
            "cherry_logs",
            "clonable_maps",
            "coals",
            "copper_tool_materials",
            "crimson_stems",
            "dark_oak_logs",
            "decorated_pot_ingredients",
            "diamond_tool_materials",
            "dyes",
            "eggs",
            "extendable_maps",
            "gold_tool_materials",
            "iron_tool_materials",
            "jungle_logs",
            "leaves",
            "logs",
            "logs_that_burn",
            "mangrove_logs",
            "metal_nuggets",
            "mushrooms",
            "netherite_tool_materials",
            "oak_logs",
            "pale_oak_logs",
            "planks",
            "poplar_logs",
            "shulker_boxes",
            "skulls",
            "smelts_to_glass",
            "soul_fire_base_blocks",
            "spruce_logs",
            "stone_crafting_materials",
            "stone_tool_materials",
            "trim_materials",
            "trimmable_armor",
            "warped_stems",
            "wooden_slabs",
            "wooden_tool_materials",
            "wool"
    );

    @Test
    void everyRecipeReferencedTagHasChineseAndEnglishLabel() throws Exception {
        assertEquals(44, TAGS.size());
        for (String lang : List.of("zh_cn", "en_us")) {
            try (InputStreamReader reader = new InputStreamReader(
                    TagLabelLocalizationTest.class.getResourceAsStream(
                            "/assets/silentvoicer/lang/" + lang + ".json"), StandardCharsets.UTF_8)) {
                assertNotNull(reader, lang);
                JsonObject labels = JsonParser.parseReader(reader).getAsJsonObject();
                for (String tag : TAGS) {
                    String key = RecipeCatalog.tagLabelKey("minecraft:" + tag);
                    assertTrue(labels.has(key), lang + " missing " + key);
                    assertFalse(labels.get(key).getAsString().isBlank(), key);
                }
            }
        }
    }

    @Test
    void tagKeyUsesDotsAfterTheNamespace() {
        assertEquals("tag.silentvoicer.item.minecraft.oak_logs",
                RecipeCatalog.tagLabelKey("minecraft:oak_logs"));
    }
}
