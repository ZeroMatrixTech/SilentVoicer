package com.silentvoicer.chat;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import com.silentvoicer.template.ColorCodes;
import net.minecraft.network.chat.Style;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Optional;

/** Player-defined clickable links: show a name and suggest text into the chat box. */
public final class CustomShareLinks implements ChatLinkCodec {
    public static final CustomShareLinks CODEC = new CustomShareLinks();
    public static final String PREFIX = "[SVC:1:";
    public static final int MAX_NAME_LENGTH = 64;
    public static final int MAX_TEXT_LENGTH = 256;
    public static final int MAX_HOVER_LENGTH = 128;
    private static final int MAX_PAYLOAD_CHARS = 512;
    private static final Logger LOGGER = LoggerFactory.getLogger("silentvoicer");

    private CustomShareLinks() {
    }

    @Override
    public String type() {
        return "SVC";
    }

    @Override
    public int version() {
        return 1;
    }

    public record Snapshot(String name, String text, String hover) {
    }

    /** Returns a readable problem for the already-expanded fields, or null when they are encodable. */
    public static String validationProblem(String name, String text, String hover) {
        if (name == null || name.isBlank()) {
            return "custom link name is empty after variable expansion";
        }
        if (text == null || text.isBlank()) {
            return "custom link text is empty after variable expansion";
        }
        if (name.length() > MAX_NAME_LENGTH) {
            return "custom link name after variable expansion is longer than " + MAX_NAME_LENGTH + " characters";
        }
        if (text.length() > MAX_TEXT_LENGTH) {
            return "custom link text after variable expansion is longer than " + MAX_TEXT_LENGTH + " characters";
        }
        if (hover != null && !hover.isBlank() && hover.length() > MAX_HOVER_LENGTH) {
            return "custom link hover after variable expansion is longer than " + MAX_HOVER_LENGTH + " characters";
        }
        return null;
    }

    public static String encode(String name, String text, String hover) {
        if (name == null || name.isBlank() || text == null || text.isBlank()) {
            return "";
        }
        try {
            JsonObject json = new JsonObject();
            json.addProperty("name", name);
            json.addProperty("text", text);
            if (hover != null && !hover.isBlank()) {
                json.addProperty("hover", hover);
            }
            byte[] compressed = ItemShareLinks.deflate(json.toString().getBytes(StandardCharsets.UTF_8));
            return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(compressed) + "]";
        } catch (RuntimeException e) {
            LOGGER.warn("Could not encode custom share link", e);
            return "";
        }
    }

    @Override
    public Optional<Component> decodeMarker(String payload, ChatLinkContext context, Style originalStyle) {
        Snapshot snapshot = decode(payload);
        return snapshot == null ? Optional.empty() : Optional.of(link(snapshot, originalStyle));
    }

    private static MutableComponent link(Snapshot snapshot, Style originalStyle) {
        HoverEvent hover = new HoverEvent.ShowText(tooltip(snapshot));
        ClickEvent click = new ClickEvent.SuggestCommand(ColorCodes.toPlainText(snapshot.text()));
        Style base = originalStyle.getColor() == null ? originalStyle.withColor(ChatFormatting.AQUA) : originalStyle;
        return ColorCodes.toComponent("[" + snapshot.name() + "]", base)
                .withStyle(style -> style.withHoverEvent(hover).withClickEvent(click));
    }

    private static Component tooltip(Snapshot snapshot) {
        MutableComponent lines = Component.empty();
        if (snapshot.hover() != null) {
            lines.append(ColorCodes.toComponent(snapshot.hover()));
            lines.append(Component.literal("\n"));
        }
        lines.append(Component.translatable("screen.silentvoicer.custom_share.hint"));
        lines.append(Component.literal("\n"));
        lines.append(ColorCodes.toComponent(snapshot.text(), Style.EMPTY.withColor(ChatFormatting.GRAY)));
        lines.append(Component.literal("\n"));
        lines.append(Component.translatable("screen.silentvoicer.custom_share.no_auto_run"));
        return lines;
    }

    public static Snapshot decode(String payload) {
        if (payload.length() > MAX_PAYLOAD_CHARS) {
            return null;
        }
        try {
            byte[] compressed = Base64.getUrlDecoder().decode(payload);
            byte[] jsonBytes = ItemShareLinks.inflate(compressed);
            if (jsonBytes == null) {
                return null;
            }
            JsonElement root = JsonParser.parseString(new String(jsonBytes, StandardCharsets.UTF_8));
            if (!root.isJsonObject()) {
                return null;
            }
            JsonObject json = root.getAsJsonObject();
            String name = stringField(json, "name", MAX_NAME_LENGTH);
            String text = stringField(json, "text", MAX_TEXT_LENGTH);
            if (name == null || name.isBlank() || text == null || text.isBlank()) {
                return null;
            }
            String hover = null;
            if (json.has("hover") && !json.get("hover").isJsonNull()) {
                hover = stringField(json, "hover", MAX_HOVER_LENGTH);
                if (hover == null) {
                    return null;
                }
                if (hover.isBlank()) {
                    hover = null;
                }
            }
            return new Snapshot(ChatLinkSanitizer.customName(name), ChatLinkSanitizer.singleLine(text),
                    hover == null ? null : ChatLinkSanitizer.singleLine(hover));
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static String stringField(JsonObject json, String name, int maxLength) {
        JsonElement element = json.get(name);
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
            return null;
        }
        String value = element.getAsString();
        return value.length() <= maxLength ? value : null;
    }
}
