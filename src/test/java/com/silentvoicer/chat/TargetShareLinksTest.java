package com.silentvoicer.chat;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TargetShareLinksTest {
    private static String payload(String marker) {
        return marker.substring(TargetShareLinks.PREFIX.length(), marker.length() - 1);
    }

    @Test
    void blockSnapshotRoundTripsWithoutHealth() {
        var snapshot = new TargetShareLinks.Snapshot("block", "minecraft:oak_log", "橡木原木", null, null);
        String marker = TargetShareLinks.encode(snapshot);
        assertTrue(marker.startsWith(TargetShareLinks.PREFIX));
        assertEquals(snapshot, TargetShareLinks.decode(payload(marker)));
    }

    @Test
    void entitySnapshotRoundTripsWithHealth() {
        var snapshot = new TargetShareLinks.Snapshot("entity", "minecraft:zombie", "僵尸", 15.5F, 20.0F);
        String marker = TargetShareLinks.encode(snapshot);
        assertEquals(snapshot, TargetShareLinks.decode(payload(marker)));
    }

    @Test
    void targetMarkerBecomesHoverableNameWithVanillaStyleTooltip() {
        var snapshot = new TargetShareLinks.Snapshot("entity", "minecraft:zombie", "僵尸", 15.5F, 20.0F);
        String marker = TargetShareLinks.encode(snapshot);
        Optional<Component> replaced = TargetShareLinks.replaceMarkers(Component.literal("看这个 " + marker + "！"), null);
        assertTrue(replaced.isPresent());
        assertEquals("看这个 [僵尸]！", replaced.get().getString());

        var link = replaced.get().toFlatList(Style.EMPTY).stream()
                .filter(part -> part.getString().equals("[僵尸]")).findFirst().orElseThrow();
        assertEquals(0x55FFFF, link.getStyle().getColor().getValue());
        assertTrue(link.getStyle().getHoverEvent() instanceof HoverEvent.ShowText);
        Component tooltip = ((HoverEvent.ShowText) link.getStyle().getHoverEvent()).value();
        assertTrue(tooltip.getString().contains("僵尸"));
        assertTrue(tooltip.getString().contains("minecraft:zombie"));
        var healthPart = tooltip.getSiblings().stream()
                .filter(part -> part.getContents() instanceof TranslatableContents).findFirst().orElseThrow();
        var healthText = (TranslatableContents) healthPart.getContents();
        assertEquals("screen.silentvoicer.target_share.health", healthText.getKey());
        assertArrayEquals(new Object[]{"15.5", "20"}, healthText.getArgs());
        var idPart = tooltip.toFlatList(Style.EMPTY).stream()
                .filter(part -> part.getString().equals("minecraft:zombie")).findFirst().orElseThrow();
        assertNotNull(idPart.getStyle().getColor());
        assertEquals(0xAAAAAA, idPart.getStyle().getColor().getValue());
    }

    @Test
    void blockTooltipHasNoHealthLine() {
        var snapshot = new TargetShareLinks.Snapshot("block", "minecraft:oak_log", "橡木原木", null, null);
        String marker = TargetShareLinks.encode(snapshot);
        Component result = TargetShareLinks.replaceMarkers(Component.literal(marker), null).orElseThrow();
        Component tooltip = ((HoverEvent.ShowText) result.toFlatList(Style.EMPTY).getFirst().getStyle().getHoverEvent()).value();
        assertEquals("橡木原木\nminecraft:oak_log", tooltip.getString());
    }

    @Test
    void atlasLocationsAreConvertedToObjectComponentAtlasKeys() {
        assertEquals(net.minecraft.data.AtlasIds.BLOCKS,
                TargetShareIcons.toAtlasId(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS));
        assertEquals(net.minecraft.data.AtlasIds.ITEMS,
                TargetShareIcons.toAtlasId(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_ITEMS));
    }

    @Test
    void optionalIconProviderIsPrependedAndInvalidMarkerIsUntouched() {
        var snapshot = new TargetShareLinks.Snapshot("block", "minecraft:oak_log", "橡木原木", null, null);
        String marker = TargetShareLinks.encode(snapshot);
        Component result = TargetShareLinks.replaceMarkers(Component.literal(marker),
                ignored -> Component.literal("ICON")).orElseThrow();
        Component tooltip = ((HoverEvent.ShowText) result.toFlatList(Style.EMPTY).getFirst().getStyle().getHoverEvent()).value();
        assertTrue(tooltip.getString().startsWith("ICON 橡木原木\n"));

        assertFalse(TargetShareLinks.replaceMarkers(Component.literal("bad [SVT:1:AAAA]"), null).isPresent());
    }
}