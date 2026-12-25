package com.silentvoicer.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsScreenLayoutTest {
    @Test
    void settingsRowsFitAtSmallWindowHeights() {
        for (int height : new int[]{240, 256, 300, 360}) {
            int top = SettingsScreen.contentTop(height);
            int step = SettingsScreen.rowStep(height);
            int bottom = top + 8 * step + 20;
            assertTrue(bottom <= height - 24, "height=" + height + " bottom=" + bottom);
            assertTrue(step >= 20 && step <= 24, "step=" + step);
        }
    }
}
