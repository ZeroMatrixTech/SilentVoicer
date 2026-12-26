package com.silentvoicer.template;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TemplatePlaceholdersTest {
    @Test
    void warnsOnlyForUnknownVariablesAndLeavesTheirTextIntact() {
        Set<String> keys = Set.of("player.x", "target.same_kind:16");
        Set<String> custom = Set.of("help");
        String known = "{player.x} {target.same_kind:16} {player.custom.help}";
        assertNull(TemplatePlaceholders.firstUnknown(known, keys, custom));
        assertEquals("{future.name}", TemplatePlaceholders.firstUnknown(
                known + " {future.name} {other}", keys, custom));
        assertEquals("{item.custom.absent}", TemplatePlaceholders.firstUnknown(
                "{item.custom.absent}", keys, custom));
        assertEquals("{future.name}", TemplateRenderer.render("{future.name}", java.util.Map.of()));
    }

    @Test
    void boundaryAndInsideCaret() {
        String template = "看 {player.custom.help} 的尾巴";
        int open = template.indexOf('{');
        int close = template.indexOf('}');
        assertFalse(TemplatePlaceholders.isCaretInsidePlaceholder(template, open));
        assertTrue(TemplatePlaceholders.isCaretInsidePlaceholder(template, open + 1));
        assertTrue(TemplatePlaceholders.isCaretInsidePlaceholder(template, close));
        assertFalse(TemplatePlaceholders.isCaretInsidePlaceholder(template, close + 1));
        assertFalse(TemplatePlaceholders.isCaretInsidePlaceholder("no braces", 3));
    }

    @Test
    void unclosedAndNestedBracesCountAsInside() {
        assertTrue(TemplatePlaceholders.isCaretInsidePlaceholder("x {player.custom.help", 5));
        assertFalse(TemplatePlaceholders.isCaretInsidePlaceholder("x {player.custom.help", 1));
        String broken = "{player.custom.h{player.custom.help}ello}";
        assertTrue(TemplatePlaceholders.isCaretInsidePlaceholder(broken, broken.indexOf("help")));
        assertFalse(TemplatePlaceholders.isCaretInsidePlaceholder(broken, broken.length()));
    }
}
