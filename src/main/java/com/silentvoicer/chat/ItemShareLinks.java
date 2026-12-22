package com.silentvoicer.chat;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/** Client-side item links shared as plain chat text and rebuilt as vanilla ShowItem components. */
public final class ItemShareLinks {
    public static final String PREFIX = "[SV:1:";
    private static final Pattern MARKER = Pattern.compile("\\[SV:1:([A-Za-z0-9_-]+)]");
    private static final int MAX_PAYLOAD_CHARS = 512;
    private static final int MAX_JSON_BYTES = 32 * 1024;
    private static final Logger LOGGER = LoggerFactory.getLogger("silentvoicer");

    private ItemShareLinks() {
    }

    /** Encodes the complete item snapshot (count and components) as a chat-safe marker. */
    public static String encode(ItemStack stack, HolderLookup.Provider registries) {
        if (stack.isEmpty()) {
            return "";
        }
        try {
            return encodeTemplate(ItemStackTemplate.fromNonEmptyStack(stack.copy()), registries);
        } catch (RuntimeException e) {
            LOGGER.warn("Could not encode shared item", e);
            return "";
        }
    }

    static String encodeTemplate(ItemStackTemplate template, HolderLookup.Provider registries) {
        try {
            RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, registries);
            DataResult<JsonElement> encoded = ItemStackTemplate.CODEC.encodeStart(ops, template);
            JsonElement json = encoded.result().orElse(null);
            if (json == null) {
                LOGGER.warn("Could not encode shared item: {}", encoded);
                return "";
            }
            byte[] compressed = deflate(json.toString().getBytes(StandardCharsets.UTF_8));
            String payload = Base64.getUrlEncoder().withoutPadding().encodeToString(compressed);
            return PREFIX + payload + "]";
        } catch (RuntimeException e) {
            LOGGER.warn("Could not encode shared item", e);
            return "";
        }
    }

    /**
     * Rebuilds the message with every valid marker replaced by [hoverable name]. Original styles
     * are copied per flat component, so the sender name and chat colours stay intact.
     */
    public static Optional<Component> replaceMarkers(Component message, HolderLookup.Provider registries) {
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
                ItemStack stack = decode(matcher.group(1), registries);
                if (stack == null) {
                    rebuilt.append(Component.literal(matcher.group()).withStyle(part.getStyle()));
                } else {
                    rebuilt.append(link(stack, part.getStyle()));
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

    static String linkLabel(String hoverName) {
        return "[" + hoverName + "]";
    }

    static String countSuffix(boolean stackable, int count) {
        return stackable ? "x" + count : "";
    }

    private static Component link(ItemStack stack, Style originalStyle) {
        HoverEvent hover = new HoverEvent.ShowItem(ItemStackTemplate.fromNonEmptyStack(stack));
        MutableComponent link = Component.empty();
        link.append(Component.literal(linkLabel(stack.getHoverName().getString()))
                .withStyle(originalStyle)
                .withStyle(ChatFormatting.AQUA)
                .withStyle(style -> style.withHoverEvent(hover)));
        String suffix = countSuffix(stack.isStackable(), stack.getCount());
        if (!suffix.isEmpty()) {
            link.append(Component.literal(suffix).withStyle(originalStyle));
        }
        return link;
    }

    private static ItemStack decode(String payload, HolderLookup.Provider registries) {
        ItemStackTemplate template = decodeTemplate(payload, registries);
        if (template == null) {
            return null;
        }
        try {
            ItemStack stack = template.create();
            return stack.isEmpty() ? null : stack;
        } catch (RuntimeException e) {
            return null;
        }
    }

    static ItemStackTemplate decodeTemplate(String payload, HolderLookup.Provider registries) {
        if (payload.length() > MAX_PAYLOAD_CHARS) {
            return null;
        }
        try {
            byte[] compressed = Base64.getUrlDecoder().decode(payload);
            byte[] jsonBytes = inflate(compressed);
            if (jsonBytes == null) {
                return null;
            }
            JsonElement json = JsonParser.parseString(new String(jsonBytes, StandardCharsets.UTF_8));
            RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, registries);
            DataResult<ItemStackTemplate> parsed = ItemStackTemplate.CODEC.parse(ops, json);
            return parsed.result().orElse(null);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static byte[] deflate(byte[] input) {
        Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION, true);
        try {
            deflater.setInput(input);
            deflater.finish();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[256];
            while (!deflater.finished()) {
                int count = deflater.deflate(buffer);
                if (count == 0) {
                    throw new IllegalStateException("Could not finish item link compression");
                }
                out.write(buffer, 0, count);
            }
            return out.toByteArray();
        } finally {
            deflater.end();
        }
    }

    private static byte[] inflate(byte[] input) {
        Inflater inflater = new Inflater(true);
        try {
            inflater.setInput(input);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[512];
            while (!inflater.finished()) {
                int count = inflater.inflate(buffer);
                if (count > 0) {
                    out.write(buffer, 0, count);
                    if (out.size() > MAX_JSON_BYTES) {
                        return null;
                    }
                } else if (inflater.needsInput() || inflater.needsDictionary()) {
                    return null;
                }
            }
            return out.toByteArray();
        } catch (DataFormatException e) {
            return null;
        } finally {
            inflater.end();
        }
    }
}
