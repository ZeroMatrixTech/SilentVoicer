package com.silentvoicer.search;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SearchTextTest {
    @Test
    void builtInPinyinCoversFullAndInitials() {
        assertEquals("xiangmumuban", PinyinText.full("橡木木板"));
        assertEquals("xmmb", PinyinText.initials("橡木木板"));
    }

    @Test
    void separatorsAndCaseAreNormalized() {
        assertEquals("oakplanks", SearchText.normalize(" Oak_Planks "));
        assertEquals(100, SearchText.score("oak planks", "oak_planks"));
        assertTrue(SearchText.score("xiangmu", "橡木木板", "minecraft:oak_planks", PinyinText.full("橡木木板")) > 0);
        assertEquals(0, SearchText.score("notfound", "橡木木板"));
    }
}
