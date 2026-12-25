package com.silentvoicer.chat;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import com.silentvoicer.template.ColorCodes;
import net.minecraft.network.chat.Style;

import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Single entry point for all chat-link marker formats. */
public final class ChatLinkRegistry {
    private static final List<ChatLinkCodec> CODECS = List.of(ItemShareLinks.CODEC, ItemShareLinks.LINK_ONLY, TargetShareLinks.CODEC, CustomShareLinks.CODEC, StyledMessageLinks.CODEC);
    private static final Pattern MARKER = Pattern.compile("\\[([A-Z]{2,8}):(\\d+):([A-Za-z0-9_-]+)]");

    private ChatLinkRegistry() {
    }

    /**
     * Rebuilds the message with every valid marker replaced by its link component. Text styles
     * are copied per flat component; marker text that cannot be decoded is left untouched.
     */
    public static Optional<Component> replaceMarkers(Component message, ChatLinkContext context) {
        return replaceMarkers(message, context, true);
    }

    static Optional<Component> replaceMarkers(Component message, ChatLinkContext context, boolean allowStyledMessages) {
        String originalText = message.getString();
        if (originalText.indexOf('[') < 0) {
            return Optional.empty();
        }
        MutableComponent rebuilt = Component.empty();
        boolean replaced = false;
        for (Component part : message.toFlatList(Style.EMPTY)) {
            for (ColorCodes.Segment segment : ColorCodes.styledSegments(part.getString(), part.getStyle())) {
                String text = segment.text();
                Style originalStyle = segment.style();
                Matcher matcher = MARKER.matcher(text);
                int last = 0;
                while (matcher.find()) {
                    if (matcher.start() > last) {
                        rebuilt.append(Component.literal(text.substring(last, matcher.start())).withStyle(originalStyle));
                    }
                    Component decoded = null;
                    Optional<ChatLinkCodec> codec = findCodec(matcher.group(1), matcher.group(2));
                    if (!allowStyledMessages && codec.isPresent() && codec.get() == StyledMessageLinks.CODEC) {
                        codec = Optional.empty();
                    }
                    if (codec.isPresent()) {
                        try {
                            decoded = codec.get().decodeMarker(matcher.group(3), context, originalStyle).orElse(null);
                        } catch (RuntimeException ignored) {
                            // A malformed payload must never break the rest of the chat.
                        }
                    }
                    if (decoded == null) {
                        rebuilt.append(Component.literal(matcher.group()).withStyle(originalStyle));
                    } else {
                        rebuilt.append(decoded);
                        replaced = true;
                    }
                    last = matcher.end();
                }
                if (last < text.length()) {
                    rebuilt.append(Component.literal(text.substring(last)).withStyle(originalStyle));
                }
            }
        }
        return replaced ? Optional.of(rebuilt) : Optional.empty();
    }

    private static Optional<ChatLinkCodec> findCodec(String type, String version) {
        for (ChatLinkCodec codec : CODECS) {
            if (codec.type().equals(type) && Integer.toString(codec.version()).equals(version)) {
                return Optional.of(codec);
            }
        }
        return Optional.empty();
    }
}
