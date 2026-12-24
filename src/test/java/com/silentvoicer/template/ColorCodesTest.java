package com.silentvoicer.template;

import net.minecraft.network.chat.Style;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class ColorCodesTest {
    @Test
    void translatesNamedAndHexCodesAndEscapedAmpersand() {
        assertEquals("§a绿色§r白", ColorCodes.translateAmpersand("&a绿色&r白"));
        assertEquals("§x§f§f§0§0§0§0x", ColorCodes.translateAmpersand("&#FF0000x"));
        assertEquals("A&B and &c", ColorCodes.translateAmpersand("A&&B and &&c"));
        assertEquals("A&Z", ColorCodes.translateAmpersand("A&Z"));
    }

    @Test
    void styledSegmentsCarryColorsAndReset() {
        List<ColorCodes.Segment> segments = ColorCodes.styledSegments("§a绿§r白", Style.EMPTY);
        assertEquals("绿", segments.get(0).text());
        assertNotNull(segments.get(0).style().getColor());
        assertEquals("白", segments.get(1).text());
        assertNull(segments.get(1).style().getColor());
        List<ColorCodes.Segment> rgb = ColorCodes.styledSegments("§x§f§f§0§0§0§0红", Style.EMPTY);
        assertEquals(0xFF0000, rgb.getFirst().style().getColor().getValue());
    }
    @Test
    void wireEncodingAvoidsIllegalSectionSignsAndKeepsLength() {
        String internal = "\u00A7a绿\u00A7r白";
        String wire = ColorCodes.encodeForChat(internal);
        assertEquals(internal.length(), wire.length());
        assertEquals(-1, wire.indexOf('\u00A7'));
        assertEquals(internal, ColorCodes.decodeFromChat(wire));
        assertEquals("plain", ColorCodes.encodeForChat("plain"));
    }

}
