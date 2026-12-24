package com.silentvoicer.template;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WorldVariablesTest {
    @Test
    void clockUsesMinecraftsSixAmOffset() {
        assertEquals("06:00", WorldVariables.clock(0));
        assertEquals("12:00", WorldVariables.clock(6000));
        assertEquals("18:00", WorldVariables.clock(12000));
        assertEquals("00:00", WorldVariables.clock(18000));
        assertEquals("08:30", WorldVariables.clock(2500));
    }

    @Test
    void numberFormatsWholeAndFractionalValues() {
        assertEquals("18", PlayerVariables.number(18.0f));
        assertEquals("18.5", PlayerVariables.number(18.5f));
    }
}
