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

/** Lightweight world-target snapshots shared in chat and rebuilt as vanilla text hover tooltips. */
public final class TargetShareLinks implements ChatLinkCodec {
    public static final TargetShareLinks CODEC = new TargetShareLinks();
    public static final String PREFIX = "[SVT:1:";
    private static final int MAX_PAYLOAD_CHARS = 512;
    private static final Logger LOGGER = LoggerFactory.getLogger("silentvoicer");

    private TargetShareLinks() {
    }

    @Override
    public String type() {
        return "SVT";
    }

    @Override
    public int version() {
        return 1;
    }

    @Override
    public Optional<Component> decodeMarker(String payload, ChatLinkContext context, Style originalStyle) {
        Snapshot snapshot = decode(payload);
        return snapshot == null ? Optional.empty() : Optional.of(link(snapshot, originalStyle));
    }

    public record Snapshot(String kind, String id, String name, Float health, Float maxHealth) {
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

    private static MutableComponent link(Snapshot snapshot, Style originalStyle) {
        HoverEvent hover = new HoverEvent.ShowText(tooltip(snapshot));
        return Component.literal("[" + snapshot.name() + "]")
                .withStyle(originalStyle.getColor() == null ? originalStyle.withColor(ChatFormatting.AQUA) : originalStyle)
                .withStyle(style -> style.withHoverEvent(hover));
    }

    private static Component tooltip(Snapshot snapshot) {
        MutableComponent lines = Component.empty();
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
            return new Snapshot(kind, ChatLinkSanitizer.plainLabel(id), ChatLinkSanitizer.plainLabel(name), health, maxHealth);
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
