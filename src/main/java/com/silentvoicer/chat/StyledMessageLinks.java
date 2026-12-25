package com.silentvoicer.chat;

import com.silentvoicer.template.ColorCodes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Optional;

/** Explicit wire format for a complete styled chat message; styles are never decoded from plain chat. */
public final class StyledMessageLinks implements ChatLinkCodec {
    public static final StyledMessageLinks CODEC = new StyledMessageLinks();
    public static final String PREFIX = "[SVW:1:";
    private static final int MAX_PAYLOAD_CHARS = 512;
    private static final int MAX_TEXT_LENGTH = 1024;

    private StyledMessageLinks() {
    }

    @Override
    public String type() {
        return "SVW";
    }

    @Override
    public int version() {
        return 1;
    }

    /** Plain text is sent as-is; only messages carrying internal § styles need the marker. */
    public static String encodeIfStyled(String text) {
        if (text == null || text.indexOf('\u00A7') < 0) {
            return text == null ? "" : text;
        }
        return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(
                ItemShareLinks.deflate(text.getBytes(StandardCharsets.UTF_8))) + "]";
    }

    @Override
    public Optional<Component> decodeMarker(String payload, ChatLinkContext context, Style originalStyle) {
        if (payload.length() > MAX_PAYLOAD_CHARS) {
            return Optional.empty();
        }
        String text;
        try {
            byte[] json = ItemShareLinks.inflate(Base64.getUrlDecoder().decode(payload));
            text = new String(json, StandardCharsets.UTF_8);
        } catch (RuntimeException e) {
            return Optional.empty();
        }
        if (text.length() > MAX_TEXT_LENGTH) {
            return Optional.empty();
        }
        Component base = ColorCodes.toComponent(text, originalStyle);
        Optional<Component> linked = ChatLinkRegistry.replaceMarkers(base, context, false);
        return Optional.of(linked.orElse(base));
    }
}
