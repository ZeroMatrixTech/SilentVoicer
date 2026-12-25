package com.silentvoicer.chat;

import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemShareLinksTest {
    private static HolderLookup.Provider registries;

    @BeforeAll
    static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        registries = VanillaRegistries.createWorldLookup();
    }

    private static Holder<Item> itemHolder(Item item) {
        return registries.lookupOrThrow(Registries.ITEM).getOrThrow(BuiltInRegistries.ITEM.getResourceKey(item).orElseThrow());
    }

    private static ItemStackTemplate template(DataComponentPatch patch, int count) {
        return new ItemStackTemplate(itemHolder(Items.DIAMOND_SWORD), count, patch);
    }

    @Test
    void itemStackTemplateSurvivesEncodeAndDecodeWithComponents() {
        DataComponentPatch patch = DataComponentPatch.builder()
                .set(DataComponents.CUSTOM_NAME, Component.literal("测试剑"))
                .build();
        ItemStackTemplate original = template(patch, 68);
        String marker = ItemShareLinks.encodeTemplate(original, registries);
        System.out.println("SV_MARKER_LENGTH=" + marker.length() + " " + marker);
        assertTrue(marker.startsWith(ItemShareLinks.PREFIX));
        assertTrue(marker.endsWith("]"));
        String payload = marker.substring(ItemShareLinks.PREFIX.length(), marker.length() - 1);
        ItemStackTemplate decoded = ItemShareLinks.decodeTemplate(payload, registries);
        assertEquals(original, decoded);
    }

    @Test
    void stackableLabelsShowCountAndUnstackableOnesDoNot() {
        assertEquals("[橡木原木]", ItemShareLinks.linkLabel("橡木原木"));
        assertEquals("x64", ItemShareLinks.countSuffix(true, 64));
        assertEquals("x1", ItemShareLinks.countSuffix(true, 1));
        assertEquals("", ItemShareLinks.countSuffix(false, 1));
        assertEquals("[钻石剑]", ItemShareLinks.linkLabel("钻石剑"));
        assertEquals("[潜影箱]", ItemShareLinks.linkLabel("潜影箱"));
        assertEquals("[收纳袋]", ItemShareLinks.linkLabel("收纳袋"));
    }

    @Test
    void multiEnchantSwordAndStoredBookStayWithinChatBudget() {
        var enchantments = registries.lookupOrThrow(Registries.ENCHANTMENT);
        Holder<Enchantment> sharpness = enchantments.getOrThrow(Enchantments.SHARPNESS);
        Holder<Enchantment> unbreaking = enchantments.getOrThrow(Enchantments.UNBREAKING);
        Holder<Enchantment> looting = enchantments.getOrThrow(Enchantments.LOOTING);
        ItemEnchantments.Mutable ench = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        ench.set(sharpness, 5);
        ench.set(unbreaking, 3);
        ench.set(looting, 3);
        ItemStackTemplate sword = new ItemStackTemplate(itemHolder(Items.NETHERITE_SWORD), 1, DataComponentPatch.builder()
                .set(DataComponents.CUSTOM_NAME, Component.literal("🗡"))
                .set(DataComponents.DAMAGE, 6)
                .set(DataComponents.ENCHANTMENTS, ench.toImmutable())
                .build());
        String swordMarker = ItemShareLinks.encodeTemplate(sword, registries);
        System.out.println("SV_SWORD_MARKER_LENGTH=" + swordMarker.length());
        assertTrue(swordMarker.length() < SharedConstants.MAX_CHAT_LENGTH);
        String swordPayload = swordMarker.substring(ItemShareLinks.PREFIX.length(), swordMarker.length() - 1);
        ItemStackTemplate decodedSword = ItemShareLinks.decodeTemplate(swordPayload, registries);
        assertNotNull(decodedSword);
        assertEquals(sword, decodedSword);
        assertEquals(swordMarker, ItemShareLinks.encodeTemplate(decodedSword, registries));

        ItemEnchantments.Mutable stored = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        stored.set(sharpness, 5);
        stored.set(unbreaking, 3);
        stored.set(looting, 3);
        ItemStackTemplate book = new ItemStackTemplate(itemHolder(Items.ENCHANTED_BOOK), 1,
                DataComponentPatch.builder().set(DataComponents.STORED_ENCHANTMENTS, stored.toImmutable()).build());
        String bookMarker = ItemShareLinks.encodeTemplate(book, registries);
        System.out.println("SV_BOOK_MARKER_LENGTH=" + bookMarker.length());
        assertTrue(bookMarker.length() < SharedConstants.MAX_CHAT_LENGTH);
        String bookPayload = bookMarker.substring(ItemShareLinks.PREFIX.length(), bookMarker.length() - 1);
        ItemStackTemplate decodedBook = ItemShareLinks.decodeTemplate(bookPayload, registries);
        assertNotNull(decodedBook);
        assertEquals(book, decodedBook);
        assertEquals(bookMarker, ItemShareLinks.encodeTemplate(decodedBook, registries));
    }

    @Test
    void brokenOrUnknownPayloadIsIgnored() {
        assertNull(ItemShareLinks.decodeTemplate("not-base64!", registries));
        assertNull(ItemShareLinks.decodeTemplate("AAAA", registries));
        assertNull(ItemShareLinks.decodeTemplate("A".repeat(513), registries));
    }

    @Test
    void messageWithoutValidMarkersIsNotRebuilt() {
        Component message = Component.literal("plain [SV:1:not-valid-b64]");
        assertTrue(ChatLinkRegistry.replaceMarkers(message, new ChatLinkContext(registries)).isEmpty());
    }
    @Test
    void linkOnlyUsesItsOwnCodecPrefixWithTheSamePayload() {
        ItemStackTemplate original = template(DataComponentPatch.EMPTY, 68);
        String full = ItemShareLinks.encodeTemplate(original, registries);
        String linkOnly = ItemShareLinks.encodeTemplate(original, registries, ItemShareLinks.LINK_ONLY_PREFIX);
        assertTrue(full.startsWith("[SV:1:"));
        assertTrue(linkOnly.startsWith("[SVL:1:"));
        assertEquals("SV", ItemShareLinks.CODEC.type());
        assertEquals("SVL", ItemShareLinks.LINK_ONLY.type());
        assertEquals(full.substring(ItemShareLinks.PREFIX.length()),
                linkOnly.substring(ItemShareLinks.LINK_ONLY_PREFIX.length()));
    }

    @Test
    void precedingLegacyColorIsPassedToTheDecodedLink() {
        String marker = com.silentvoicer.chat.TargetShareLinks.encodeBlock("minecraft:grass_block", "草方块");
        Component colored = ChatLinkRegistry.replaceMarkers(Component.literal("\u00A7a" + marker),
                new ChatLinkContext(registries)).orElseThrow();
        assertTrue(colored.getString().contains("草方块"));
        var color = colored.toFlatList(net.minecraft.network.chat.Style.EMPTY).stream()
                .filter(part -> part.getString().contains("草方块"))
                .map(part -> part.getStyle().getColor()).filter(java.util.Objects::nonNull).findFirst();
        assertTrue(color.isPresent());
        assertEquals(0x55FF55, color.get().getValue());
    }

    @Test
    void styledMarkerCarriesColorsAndStillDecodesInnerLinks() {
        String inner = CustomShareLinks.encode("帮助", "/help", null);
        String marker = StyledMessageLinks.encodeIfStyled("\u00A7a绿色 " + inner);
        Component rebuilt = ChatLinkRegistry.replaceMarkers(Component.literal(marker),
                new ChatLinkContext(registries)).orElseThrow();
        assertTrue(rebuilt.getString().contains("绿色"));
        assertTrue(rebuilt.getString().contains("[帮助]"));
        var color = rebuilt.toFlatList(net.minecraft.network.chat.Style.EMPTY).stream()
                .map(part -> part.getStyle().getColor()).filter(java.util.Objects::nonNull).findFirst();
        assertTrue(color.isPresent());
        assertEquals(0x55FF55, color.get().getValue());
    }

    @Test
    void rawUe000InPlainChatIsNoLongerRestoredAsFormatting() {
        String forged = "x\uE000cRED [plain]";
        assertTrue(ChatLinkRegistry.replaceMarkers(Component.literal(forged),
                new ChatLinkContext(registries)).isEmpty());
    }

}
