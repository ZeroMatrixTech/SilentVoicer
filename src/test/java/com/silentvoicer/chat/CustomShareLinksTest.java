package com.silentvoicer.chat;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CustomShareLinksTest {
    private static String payload(String marker) {
        return marker.substring(CustomShareLinks.PREFIX.length(), marker.length() - 1);
    }

    @Test
    void snapshotRoundTripsWithAndWithoutHover() {
        String withHover = CustomShareLinks.encode("帮助", "/tp @s 1 2 3", "左键点击填入命令");
        assertEquals(new CustomShareLinks.Snapshot("帮助", "/tp @s 1 2 3", "左键点击填入命令"),
                CustomShareLinks.decode(payload(withHover)));
        String withoutHover = CustomShareLinks.encode("帮助", "/help", null);
        assertNull(CustomShareLinks.decode(payload(withoutHover)).hover());
    }

    @Test
    void markerBecomesAquaTextWithSuggestCommandAndHover() {
        String marker = CustomShareLinks.encode("帮助", "/tp @s 1 2 3", "自定义提示");
        Component message = ChatLinkRegistry.replaceMarkers(
                Component.literal("点 " + marker + " 看"), new ChatLinkContext(null)).orElseThrow();
        assertEquals("点 [帮助] 看", message.getString());
        Component link = message.toFlatList(Style.EMPTY).stream()
                .filter(part -> part.getString().equals("[帮助]")).findFirst().orElseThrow();
        assertEquals(0x55FFFF, link.getStyle().getColor().getValue());
        ClickEvent.SuggestCommand click = assertInstanceOf(ClickEvent.SuggestCommand.class, link.getStyle().getClickEvent());
        assertEquals("/tp @s 1 2 3", click.command());
        HoverEvent.ShowText hover = assertInstanceOf(HoverEvent.ShowText.class, link.getStyle().getHoverEvent());
        Component tooltip = hover.value();
        assertTrue(tooltip.getString().contains("自定义提示"));
        assertTrue(tooltip.getString().contains("/tp @s 1 2 3"));
        var keys = tooltip.getSiblings().stream()
                .filter(part -> part.getContents() instanceof TranslatableContents).map(part -> (TranslatableContents) part.getContents())
                .map(TranslatableContents::getKey).toList();
        assertTrue(keys.contains("screen.silentvoicer.custom_share.hint"));
        assertTrue(keys.contains("screen.silentvoicer.custom_share.no_auto_run"));
    }

    @Test
    void malformedOrBlankCustomPayloadsAreIgnored() {
        assertFalse(ChatLinkRegistry.replaceMarkers(
                Component.literal("[SVC:1:AAAA]"), new ChatLinkContext(null)).isPresent());
        assertNull(CustomShareLinks.decode(payload(markerFromJson("{\"name\":\"x\"}"))));
        assertNull(CustomShareLinks.decode(payload(markerFromJson(
                "{\"name\":\" \",\"text\":\"/help\"}"))));
        assertNull(CustomShareLinks.decode(payload(markerFromJson(
                "{\"name\":\"x\",\"text\":\"/help\",\"hover\":3}"))));
    }

    @Test
    void blankCustomNameIsNotEncoded() {
        assertEquals("", CustomShareLinks.encode(" ", "/help", null));
        assertNotNull(CustomShareLinks.encode("帮助", "/help", ""));
    }

    private static String markerFromJson(String json) {
        byte[] compressed = ItemShareLinks.deflate(json.getBytes(StandardCharsets.UTF_8));
        return CustomShareLinks.PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(compressed) + "]";
    }
    @Test
    void remoteControlCharactersAreSanitizedWithoutChangingBrackets() {
        String marker = CustomShareLinks.encode("名\n字]\n[Server]", "/help\n我", "悬停\n§c红");
        String payload = payload(marker);
        CustomShareLinks.Snapshot snapshot = CustomShareLinks.decode(payload);
        assertNotNull(snapshot);
        assertFalse(snapshot.name().contains("\n"));
        assertEquals("名 字] [Server]", snapshot.name());
        assertTrue(snapshot.name().contains("[Server]"), "ordinary brackets stay unchanged for international names");
        assertFalse(snapshot.text().contains("\n"));
        assertTrue(snapshot.hover().contains("§c红"), "custom colors stay available to our style parser");
        Component rebuilt = ChatLinkRegistry.replaceMarkers(Component.literal(marker), new ChatLinkContext(null)).orElseThrow();
        assertFalse(rebuilt.getString().contains("\n"));
    }

    @Test
    void renderedCustomFieldProblemsAreDetectedBeforeEncoding() {
        assertNotNull(CustomShareLinks.validationProblem(" ".repeat(1), "/help", null));
        assertNotNull(CustomShareLinks.validationProblem("x".repeat(65), "/help", null));
        assertNotNull(CustomShareLinks.validationProblem("ok", "x".repeat(257), null));
        assertNotNull(CustomShareLinks.validationProblem("ok", "/help", "x".repeat(129)));
        assertNull(CustomShareLinks.validationProblem("ok", "/help", null));
    }

}
