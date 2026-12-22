package com.silentvoicer.template;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TemplatePlaceholdersTest {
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
