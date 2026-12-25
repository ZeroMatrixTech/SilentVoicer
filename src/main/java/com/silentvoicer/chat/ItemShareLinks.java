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
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/** Client-side item links shared as plain chat text and rebuilt as vanilla ShowItem components. */
public final class ItemShareLinks implements ChatLinkCodec {
    public static final ItemShareLinks CODEC = new ItemShareLinks("SV", true);
    public static final ItemShareLinks LINK_ONLY = new ItemShareLinks("SVL", false);
    public static final String PREFIX = "[SV:1:";
    public static final String LINK_ONLY_PREFIX = "[SVL:1:";
    private static final int MAX_PAYLOAD_CHARS = 512;
    private static final int MAX_JSON_BYTES = 32 * 1024;
    private static final Logger LOGGER = LoggerFactory.getLogger("silentvoicer");

    private final String type;
    private final boolean includeCount;

    private ItemShareLinks(String type, boolean includeCount) {
        this.type = type;
        this.includeCount = includeCount;
    }

    @Override
    public String type() {
        return this.type;
    }

    @Override
    public int version() {
        return 1;
    }

    @Override
    public Optional<Component> decodeMarker(String payload, ChatLinkContext context, Style originalStyle) {
        ItemStack stack = decodeItem(payload, context.registries());
        return stack == null ? Optional.empty() : Optional.of(link(stack, originalStyle, this.includeCount));
    }

    /** Encodes the complete item snapshot (count and components) as a chat-safe marker. */
    public static String encode(ItemStack stack, HolderLookup.Provider registries) {
        return encodeWithPrefix(stack, registries, PREFIX);
    }

    /** Encodes a link-only marker; the decoder does not append the stack count suffix. */
    public static String encodeLink(ItemStack stack, HolderLookup.Provider registries) {
        return encodeWithPrefix(stack, registries, LINK_ONLY_PREFIX);
    }

    private static String encodeWithPrefix(ItemStack stack, HolderLookup.Provider registries, String prefix) {
        if (stack.isEmpty()) {
            return "";
        }
        try {
            return encodeTemplate(ItemStackTemplate.fromNonEmptyStack(stack.copy()), registries, prefix);
        } catch (RuntimeException e) {
            LOGGER.warn("Could not encode shared item", e);
            return "";
        }
    }

    static String encodeTemplate(ItemStackTemplate template, HolderLookup.Provider registries) {
        return encodeTemplate(template, registries, PREFIX);
    }

    static String encodeTemplate(ItemStackTemplate template, HolderLookup.Provider registries, String prefix) {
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
            return prefix + payload + "]";
        } catch (RuntimeException e) {
            LOGGER.warn("Could not encode shared item", e);
            return "";
        }
    }

    static String linkLabel(String hoverName) {
        return "[" + hoverName + "]";
    }

    static String countSuffix(boolean stackable, int count) {
        return stackable ? "x" + count : "";
    }

    private static Component link(ItemStack stack, Style originalStyle, boolean includeCount) {
        HoverEvent hover = new HoverEvent.ShowItem(ItemStackTemplate.fromNonEmptyStack(stack));
        MutableComponent link = Component.empty();
        link.append(Component.literal(linkLabel(ChatLinkSanitizer.plainLabel(stack.getHoverName().getString())))
                .withStyle(originalStyle.getColor() == null ? originalStyle.withColor(ChatFormatting.AQUA) : originalStyle)
                .withStyle(style -> style.withHoverEvent(hover)));
        String suffix = includeCount ? countSuffix(stack.isStackable(), stack.getCount()) : "";
        if (!suffix.isEmpty()) {
            link.append(Component.literal(suffix).withStyle(originalStyle));
        }
        return link;
    }

    private static ItemStack decodeItem(String payload, HolderLookup.Provider registries) {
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

    static byte[] deflate(byte[] input) {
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

    static byte[] inflate(byte[] input) {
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
