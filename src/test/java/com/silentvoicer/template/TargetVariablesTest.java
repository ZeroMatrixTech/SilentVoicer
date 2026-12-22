package com.silentvoicer.template;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TargetVariablesTest {
    @Test
    void aboveCoordinatesRaiseOnlyYByOne() {
        assertEquals("10 65 -3", TargetVariables.aboveCoordinates(new BlockPos(10, 64, -3)));
        assertEquals("-20 320 7", TargetVariables.aboveCoordinates(new BlockPos(-20, 319, 7)));
    }
}
