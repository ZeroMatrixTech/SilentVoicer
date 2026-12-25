package com.silentvoicer.template;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

import java.util.ArrayList;
import java.util.List;

/** Literal-field color codes. Substituted variable values never pass through this parser. */
public final class ColorCodes {
    /** Private-use sentinel used on the wire because vanilla rejects literal section signs in player chat. */
    public static final char WIRE_SECTION = '\uE000';

    private ColorCodes() {
    }

    /** Turns internal legacy styles into a chat-safe wire string without changing its length. */
    public static String encodeForChat(String rendered) {
        return rendered == null || rendered.indexOf('\u00A7') < 0 ? rendered : rendered.replace('\u00A7', WIRE_SECTION);
    }

    public static String decodeFromChat(String wireText) {
        return wireText == null || wireText.indexOf(WIRE_SECTION) < 0 ? wireText : wireText.replace(WIRE_SECTION, '\u00A7');
    }

    public record Segment(String text, Style style) {
    }

    /** Converts author-written &a / &#RRGGBB codes to section-sign codes; && is a literal ampersand. */
    public static String translateAmpersand(String text) {
        if (text == null || text.indexOf('&') < 0) {
            return text == null ? "" : text;
        }
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c != '&' || i + 1 >= text.length()) {
                out.append(c);
                continue;
            }
            char next = text.charAt(i + 1);
            if (next == '&') {
                out.append('&');
                i++;
                continue;
            }
            if (next == '#' && i + 8 <= text.length() && isHex(text, i + 2, i + 8)) {
                out.append("\u00A7x");
                for (int p = i + 2; p < i + 8; p++) {
                    out.append('\u00A7').append(Character.toLowerCase(text.charAt(p)));
                }
                i += 7;
                continue;
            }
            char code = Character.toLowerCase(next);
            if (ChatFormatting.getByCode(code) != null && code != 'x') {
                out.append('\u00A7').append(code);
                i++;
                continue;
            }
            out.append(c);
        }
        return out.toString();
    }

    private static boolean isHex(String text, int from, int to) {
        for (int i = from; i < to; i++) {
            if (Character.digit(text.charAt(i), 16) < 0) {
                return false;
            }
        }
        return true;
    }

    /** Splits text into runs whose style includes legacy formatting, starting from base. */
    public static List<Segment> styledSegments(String text, Style base) {
        List<Segment> result = new ArrayList<>();
        StringBuilder run = new StringBuilder();
        Style style = base == null ? Style.EMPTY : base;
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c != '\u00A7' || i + 1 >= text.length()) {
                run.append(c);
                i++;
                continue;
            }
            char code = Character.toLowerCase(text.charAt(i + 1));
            int consumed = 2;
            Style nextStyle = null;
            if (code == 'x' && i + 14 <= text.length() && hexSequence(text, i + 2)) {
                int rgb = 0;
                for (int p = 0; p < 6; p++) {
                    rgb = (rgb << 4) | Character.digit(text.charAt(i + 3 + p * 2), 16);
                }
                nextStyle = style.withColor(TextColor.fromRgb(rgb));
                consumed = 14;
            } else {
                ChatFormatting format = ChatFormatting.getByCode(code);
                if (format != null) {
                    if (format == ChatFormatting.RESET) {
                        nextStyle = Style.EMPTY;
                    } else if (format.ordinal() <= ChatFormatting.WHITE.ordinal()) {
                        nextStyle = style.withColor(format);
                    } else {
                        nextStyle = style.applyFormat(format);
                    }
                }
            }
            if (nextStyle == null) {
                run.append(c);
                i++;
                continue;
            }
            if (!run.isEmpty()) {
                result.add(new Segment(run.toString(), style));
                run.setLength(0);
            }
            style = nextStyle;
            i += consumed;
        }
        if (!run.isEmpty()) {
            result.add(new Segment(run.toString(), style));
        }
        return result;
    }

    private static boolean hexSequence(String text, int start) {
        for (int p = 0; p < 6; p++) {
            int pos = start + p * 2;
            if (text.charAt(pos) != '\u00A7' || Character.digit(text.charAt(pos + 1), 16) < 0) {
                return false;
            }
        }
        return true;
    }

    /** Returns text with recognized formatting codes removed (no styling left behind). */
    public static String toPlainText(String text) {
        StringBuilder result = new StringBuilder();
        for (Segment segment : styledSegments(text == null ? "" : text, Style.EMPTY)) {
            result.append(segment.text());
        }
        return result.toString();
    }

    public static MutableComponent toComponent(String text) {
        return toComponent(text, Style.EMPTY);
    }

    public static MutableComponent toComponent(String text, Style base) {
        MutableComponent result = Component.empty();
        for (Segment segment : styledSegments(text == null ? "" : text, base)) {
            result.append(Component.literal(segment.text()).withStyle(segment.style()));
        }
        return result;
    }
}
