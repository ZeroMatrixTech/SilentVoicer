package com.silentvoicer.template;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TargetVariablesTest {
    @Test
    void landingCoordinatesRaiseYOnlyForCollidableBlocks() {
        assertEquals("10 65 -3", TargetVariables.landingCoordinates(new BlockPos(10, 64, -3), true));
        assertEquals("10 64 -3", TargetVariables.landingCoordinates(new BlockPos(10, 64, -3), false));
        assertEquals("-20 320 7", TargetVariables.landingCoordinates(new BlockPos(-20, 319, 7), true));
        assertEquals("-20 319 7", TargetVariables.landingCoordinates(new BlockPos(-20, 319, 7), false));
    }
}
