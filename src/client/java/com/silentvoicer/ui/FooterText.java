package com.silentvoicer.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Keep short status lines legible over the hotbar and health icons, even with no screen tint. */
public final class FooterText {
    private FooterText() {}

    public static void draw(GuiGraphicsExtractor graphics, Font font, String text, int centerX, int y, int color) {
        if (text.isEmpty()) return;
        int half = (font.width(text) + 1) / 2 + 4;
        graphics.fill(centerX - half, y - 2, centerX + half, y + font.lineHeight + 1, 0xDC101218);
        graphics.centeredText(font, text, centerX, y, color);
    }
}
