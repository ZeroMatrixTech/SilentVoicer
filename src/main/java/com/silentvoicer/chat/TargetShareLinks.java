package com.silentvoicer.chat;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Lightweight world-target snapshots shared in chat and rebuilt as vanilla text hover tooltips. */
public final class TargetShareLinks {
    public static final String PREFIX = "[SVT:1:";
    private static final Pattern MARKER = Pattern.compile("\\[SVT:1:([A-Za-z0-9_-]+)]");
    private static final int MAX_PAYLOAD_CHARS = 512;
    private static final Logger LOGGER = LoggerFactory.getLogger("silentvoicer");

    private TargetShareLinks() {
    }

    public record Snapshot(String kind, String id, String name, Float health, Float maxHealth) {
    }

    /** Optional client-only icon lookup; missing or failing icon providers simply omit the icon. */
    @FunctionalInterface
    public interface IconProvider {
        Component iconFor(Snapshot snapshot);
    }

    public static String encodeBlock(String id, String name) {
        return encode(new Snapshot("block", id, name, null, null));
    }

    public static String encodeEntity(String id, String name, Float health, Float maxHealth) {
        boolean hasHealth = health != null && maxHealth != null
                && Float.isFinite(health) && Float.isFinite(maxHealth) && maxHealth > 0.0F;
        return encode(new Snapshot("entity", id, name, hasHealth ? health : null, hasHealth ? maxHealth : null));
    }

    static String encode(Snapshot snapshot) {
        try {
            JsonObject json = new JsonObject();
            json.addProperty("kind", snapshot.kind());
            json.addProperty("id", snapshot.id());
            json.addProperty("name", snapshot.name());
            if (snapshot.health() != null) {
                json.addProperty("health", snapshot.health());
                json.addProperty("max_health", snapshot.maxHealth());
            }
            byte[] compressed = ItemShareLinks.deflate(json.toString().getBytes(StandardCharsets.UTF_8));
            return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(compressed) + "]";
        } catch (RuntimeException e) {
            LOGGER.warn("Could not encode shared target", e);
            return "";
        }
    }

    public static Optional<Component> replaceMarkers(Component message, IconProvider icons) {
        if (!message.getString().contains(PREFIX)) {
            return Optional.empty();
        }
        MutableComponent rebuilt = Component.empty();
        boolean replaced = false;
        for (Component part : message.toFlatList(Style.EMPTY)) {
            String text = part.getString();
            Matcher matcher = MARKER.matcher(text);
            int last = 0;
            while (matcher.find()) {
                if (matcher.start() > last) {
                    rebuilt.append(Component.literal(text.substring(last, matcher.start())).withStyle(part.getStyle()));
                }
                Snapshot snapshot = decode(matcher.group(1));
                if (snapshot == null) {
                    rebuilt.append(Component.literal(matcher.group()).withStyle(part.getStyle()));
                } else {
                    rebuilt.append(link(snapshot, part.getStyle(), icons));
                    replaced = true;
                }
                last = matcher.end();
            }
            if (last < text.length()) {
                rebuilt.append(Component.literal(text.substring(last)).withStyle(part.getStyle()));
            }
        }
        return replaced ? Optional.of(rebuilt) : Optional.empty();
    }

    private static MutableComponent link(Snapshot snapshot, Style originalStyle, IconProvider icons) {
        HoverEvent hover = new HoverEvent.ShowText(tooltip(snapshot, icons));
        return Component.literal("[" + snapshot.name() + "]")
                .withStyle(originalStyle)
                .withStyle(ChatFormatting.AQUA)
                .withStyle(style -> style.withHoverEvent(hover));
    }

    private static Component tooltip(Snapshot snapshot, IconProvider icons) {
        MutableComponent lines = Component.empty();
        if (icons != null) {
            try {
                Component icon = icons.iconFor(snapshot);
                if (icon != null) {
                    lines.append(icon).append(Component.literal(" "));
                }
            } catch (RuntimeException ignored) {
                // A missing icon must never prevent the rest of the tooltip from rendering.
            }
        }
        lines.append(Component.literal(snapshot.name()));
        if (snapshot.health() != null) {
            lines.append(Component.literal("\n"));
            lines.append(Component.translatable("screen.silentvoicer.target_share.health",
                    formatHealth(snapshot.health()), formatHealth(snapshot.maxHealth())));
        }
        lines.append(Component.literal("\n"));
        lines.append(Component.literal(snapshot.id()).withStyle(ChatFormatting.GRAY));
        return lines;
    }

    private static String formatHealth(float value) {
        if (value == Math.rint(value)) {
            return Integer.toString((int) value);
        }
        return String.format(Locale.ROOT, "%.1f", value);
    }

    static Snapshot decode(String payload) {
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
            String kind = stringField(json, "kind", 16);
            String id = stringField(json, "id", 256);
            String name = stringField(json, "name", 256);
            if (name == null || name.isBlank() || id == null || id.isBlank()
                    || !("block".equals(kind) || "entity".equals(kind))) {
                return null;
            }
            Float health = null;
            Float maxHealth = null;
            if (json.has("health") && json.has("max_health")) {
                float h = json.get("health").getAsFloat();
                float max = json.get("max_health").getAsFloat();
                if (Float.isFinite(h) && Float.isFinite(max) && max > 0.0F) {
                    health = h;
                    maxHealth = max;
                }
            }
            return new Snapshot(kind, id, name, health, maxHealth);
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
