package com.silentvoicer.template;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TemplateRendererTest {
    @Test
    void replacesKnownVariables() {
        Map<String, String> variables = Map.of(
                "player.x", "12", "player.y", "64", "player.z", "-5",
                "target.name", "橡木原木", "target.id", "minecraft:oak_log", "target.kind", "方块");
        assertEquals("我在 12, 64, -5，看到 橡木原木（minecraft:oak_log，方块）。",
                TemplateRenderer.render("我在 {player.x}, {player.y}, {player.z}，看到 {target.name}（{target.id}，{target.kind}）。", variables));
    }

    @Test
    void knownVariableWithoutValueBecomesEmpty() {
        assertEquals("看到：[]", TemplateRenderer.render("看到：[{target.name}]", Map.of("target.name", "")));
    }

    @Test
    void leavesUnknownAndMalformedPlaceholdersUntouched() {
        String template = "{target.foo} {Unknown} {x} {} {name {a:b} {target.name}";
        assertEquals(template, TemplateRenderer.render(template, Map.of("player.x", "12")));
    }

    @Test
    void doesNotExpandPlaceholdersInsideReplacementValues() {
        assertEquals("{b} X", TemplateRenderer.render("{a} {b}", Map.of("a", "{b}", "b", "X")));
    }

    @Test
    void sanitizesControlCharactersAndFormattingMarker() {
        assertEquals("one two ", TemplateRenderer.render("{v}", Map.of("v", "one\ntwo\t")));
        assertEquals(" cX", TemplateRenderer.render("{v}", Map.of("v", "\u00A7cX")));
        assertEquals(" cX", TemplateRenderer.render("{v}", Map.of("v", "\uE000cX")));
    }

    @Test
    void replacementValuesWithDollarAndBackslashAreSafe() {
        assertEquals("x$1\\pathy", TemplateRenderer.render("x{v}y", Map.of("v", "$1\\path")));
    }
    @Test
    void numericParameterIsPartOfTheVariableKey() {
        assertEquals("5", TemplateRenderer.render("{target.same_kind:16}",
                Map.of("target.same_kind:16", "5")));
        assertEquals("{target.same_kind:17}", TemplateRenderer.render("{target.same_kind:17}",
                Map.of("target.same_kind:16", "5")));
    }

}
