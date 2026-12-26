package com.silentvoicer.recipe;

import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import com.silentvoicer.recipe.RecipeSearchScreen.Shortcut;
import net.minecraft.client.StringSplitter;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RecipeScreenTest {
    @Test
    void enterSearchesOnlyFromTheFieldAndKeepsImeAndButtonInputNative() {
        for (int key : List.of(InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER)) {
            KeyEvent enter = new KeyEvent(key, 0, 0);
            assertEquals(Shortcut.SEARCH, Shortcut.resolve(enter, true, false));
            assertEquals(Shortcut.PASS, Shortcut.resolve(enter, true, true));
            assertEquals(Shortcut.PASS, Shortcut.resolve(enter, false, false));
        }
        for (int key : List.of(InputConstants.KEY_SPACE, InputConstants.KEY_ESCAPE, InputConstants.KEY_TAB)) {
            assertEquals(Shortcut.PASS, Shortcut.resolve(new KeyEvent(key, 0, 0), true, false));
        }
        KeyEvent down = new KeyEvent(InputConstants.KEY_PAGEDOWN, 0, 0);
        KeyEvent up = new KeyEvent(InputConstants.KEY_PAGEUP, 0, 0);
        assertEquals(Shortcut.PASS, Shortcut.resolve(down, true, true));
        assertEquals(Shortcut.PASS, Shortcut.resolve(up, true, true));
        assertEquals(Shortcut.NEXT, Shortcut.resolve(down, false, false));
        assertEquals(Shortcut.PREVIOUS, Shortcut.resolve(up, true, false));
    }

    @Test
    void searchRetainsEachRecipeForTheSameItemIncludingUnknownDisplays() {
        List<String> terms = List.of("oak_planks", "橡木木板", "xmmb");
        var first = new RecipeCandidate(1, "橡木木板", "minecraft:oak_planks", 4, "A", List.of(), terms);
        var second = new RecipeCandidate(2, "橡木木板", "minecraft:oak_planks", 4, "B", null, terms);
        var catalog = List.of(second, first);
        for (String query : List.of("", "oak planks", "oak_planks", "橡木", "XMMB")) {
            assertEquals(List.of(first, second), RecipeSearchScreen.computeMatches(catalog, query));
        }
        assertTrue(RecipeSearchScreen.computeMatches(catalog, "unknown").isEmpty());
        assertTrue(RecipeSearchScreen.computeMatches(null, "").isEmpty());
    }

    @Test
    void fiveRowsFitAtMinimumSizeAndPagingCanReachTheLastRecipe() {
        int rows = RecipeSearchScreen.visibleRows(240);
        assertEquals(5, rows);
        assertEquals(0, RecipeSearchScreen.clampOffset(5, 0, rows));
        assertEquals(0, RecipeSearchScreen.clampOffset(-5, 11, rows));
        assertEquals(5, RecipeSearchScreen.clampOffset(5, 11, rows));
        assertEquals(6, RecipeSearchScreen.clampOffset(10, 11, rows));
        assertEquals(1, RecipeSearchScreen.clampOffset(6, 6, rows));
        for (int height = 240; height < 900; height++) {
            int lastRow = RecipeSearchScreen.LIST_TOP
                    + (RecipeSearchScreen.visibleRows(height) - 1) * RecipeSearchScreen.ROW_HEIGHT;
            assertTrue(lastRow + 20 < height - 43);
        }
    }

    @Test
    void minimumSizeFitsBothLanguagesWithRecursiveWarningAndErrors() throws Exception {
        int available = RecipeAmountScreen.statusLines(240, 9);
        assertEquals(10, available);
        assertTrue(RecipeAmountScreen.FULL_Y + 20 < RecipeAmountScreen.STATUS_Y);
        assertTrue(RecipeAmountScreen.STATUS_Y + available * 9 < 240 - 28);
        // Approximate default glyph advances without starting the game or loading a font atlas.
        var splitter = new StringSplitter((codepoint, style) -> codepoint < 128 ? 6 : 9);
        for (String language : List.of("en_us", "zh_cn")) {
            var in = getClass().getResourceAsStream("/assets/silentvoicer/lang/" + language + ".json");
            assertNotNull(in);
            try (var reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                var lang = JsonParser.parseReader(reader).getAsJsonObject();
                String prefix = "screen.silentvoicer.recipe_amount.";
                var warning = Component.literal(lang.get(prefix + "full_search_warning").getAsString());
                int warningLines = splitter.splitLines(warning, 300, Style.EMPTY).size();
                for (String key : List.of("invalid", "truncated", "cannot_open_wheel", "cannot_calculate")) {
                    var error = Component.literal(lang.get(prefix + key).getAsString().replace("%s", "1000000"));
                    int errorLines = splitter.splitLines(error, 300, Style.EMPTY).size();
                    assertTrue(warningLines + errorLines <= available,
                            language + " " + key + " needs " + warningLines + " + " + errorLines + " lines");
                }
            }
        }
    }
}
