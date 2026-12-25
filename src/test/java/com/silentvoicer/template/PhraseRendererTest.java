package com.silentvoicer.template;

import com.silentvoicer.chat.CustomShareLinks;
import com.silentvoicer.config.CustomAction;
import com.silentvoicer.config.Phrase;
import com.silentvoicer.config.PhraseCategory;
import net.minecraft.SharedConstants;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PhraseRendererTest {
    private static final Pattern MARKER = Pattern.compile("\\[SVC:1:([A-Za-z0-9_-]+)]");

    @Test
    void resolvesMultipleCustomActionsWithContextVariables() {
        Map<String, CustomAction> customs = new LinkedHashMap<>();
        customs.put("help", new CustomAction("帮助", "/help", "玩家帮助"));
        customs.put("tp", new CustomAction("传送到{target.name}", "/tp @s {target.x} {target.y} {target.z}", "去{target.name}"));
        Phrase phrase = new Phrase("快捷动作", "minecraft:paper", "{player.custom.help} / {target.custom.tp}",
                PhraseCategory.TARGET, customs);
        Map<String, String> vars = Map.of(
                "target.name", "猪", "target.x", "5", "target.y", "65", "target.z", "6");
        String rendered = PhraseRenderer.render(phrase, vars);
        List<CustomShareLinks.Snapshot> snapshots = snapshots(rendered);
        assertEquals(2, snapshots.size());
        assertEquals(new CustomShareLinks.Snapshot("帮助", "/help", "玩家帮助"), snapshots.get(0));
        assertEquals(new CustomShareLinks.Snapshot("传送到猪", "/tp @s 5 65 6", "去猪"), snapshots.get(1));
        assertTrue(rendered.length() <= SharedConstants.MAX_CHAT_LENGTH,
                "rendered length exceeds chat limit: " + rendered.length());
        int staticPreview = PhraseRenderer.staticPreviewLength(phrase);
        assertTrue(staticPreview <= SharedConstants.MAX_CHAT_LENGTH,
                "static preview length exceeds chat limit: " + staticPreview);
    }

    @Test
    void ordinaryTemplateWithoutCustomsIsUnchanged() {
        Phrase phrase = new Phrase("x", "minecraft:paper", "看到{target.name}。", PhraseCategory.TARGET);
        assertEquals("看到牛。", PhraseRenderer.render(phrase, Map.of("target.name", "牛")));
        assertEquals("看到{target.name}。", PhraseRenderer.render(phrase, Map.of()));
    }

    private static List<CustomShareLinks.Snapshot> snapshots(String rendered) {
        List<CustomShareLinks.Snapshot> result = new ArrayList<>();
        Matcher matcher = MARKER.matcher(rendered);
        while (matcher.find()) {
            result.add(CustomShareLinks.decode(matcher.group(1)));
        }
        assertTrue(rendered.contains("[SVC:1:"));
        return result;
    }
    @Test
    void staticPreviewCatchesOverlongTemplateBeforeSend() {
        Phrase tooLong = new Phrase("x", "minecraft:paper", "x".repeat(SharedConstants.MAX_CHAT_LENGTH + 1),
                PhraseCategory.ALWAYS);
        assertTrue(PhraseRenderer.exceedsStaticLimit(tooLong));
        Phrase fine = new Phrase("x", "minecraft:paper", "普通文字。", PhraseCategory.ALWAYS);
        assertFalse(PhraseRenderer.exceedsStaticLimit(fine));
        assertEquals(5, PhraseRenderer.staticPreviewLength(fine));
    }

    @Test
    void landingCoordinatesCanBeUsedDirectlyInATeleportCommand() {
        Phrase phrase = new Phrase("传送到上方", "minecraft:paper", "{target.custom.tp}", PhraseCategory.TARGET,
                Map.of("tp", new CustomAction("传送到{target.name}", "/tp @s {target.landing}", null)));
        String rendered = PhraseRenderer.render(phrase, Map.of("target.name", "草方块",
                "target.landing", TargetVariables.landingCoordinates(new net.minecraft.core.BlockPos(-23, 68, 20), true)));
        List<CustomShareLinks.Snapshot> snapshots = snapshots(rendered);
        assertEquals(1, snapshots.size());
        assertEquals("/tp @s -23 69 20", snapshots.getFirst().text());
    }

    @Test
    void itemCustomLinkUsesItemSnapshotVariables() {
        Phrase phrase = new Phrase("物品链接", "minecraft:paper", "{item.custom.info}", PhraseCategory.ALWAYS,
                Map.of("info", new CustomAction("查看{item.name}", "/say 我有 {item.name} x{item.count}", "物品信息")));
        String rendered = PhraseRenderer.render(phrase,
                Map.of("item.name", "橡木原木", "item.count", "64"));
        List<CustomShareLinks.Snapshot> snapshots = snapshots(rendered);
        assertEquals(1, snapshots.size());
        assertEquals(new CustomShareLinks.Snapshot("查看橡木原木", "/say 我有 橡木原木 x64", "物品信息"), snapshots.get(0));
    }

    @Test
    void ampCodesApplyToLiteralTemplateButNotToSubstitutedValues() {
        Phrase phrase = new Phrase("x", "minecraft:paper", "&a绿 {player.x}", PhraseCategory.ALWAYS);
        assertEquals("\u00A7a绿 12", PhraseRenderer.render(phrase, Map.of("player.x", "12")));
        Phrase value = new Phrase("x", "minecraft:paper", "{player.x}", PhraseCategory.ALWAYS);
        assertEquals("&aX", PhraseRenderer.render(value, Map.of("player.x", "&aX")));
    }

    @Test
    void renderedCustomFieldsThatOverflowAfterSubstitutionThrow() {
        Phrase phrase = new Phrase("x", "minecraft:paper", "{target.custom.long}", PhraseCategory.TARGET,
                Map.of("long", new CustomAction("A".repeat(60) + "{target.name}", "/say hi", null)));
        assertThrows(IllegalArgumentException.class,
                () -> PhraseRenderer.render(phrase, Map.of("target.name", "B".repeat(30))));
        Phrase blank = new Phrase("x", "minecraft:paper", "{target.custom.blank}", PhraseCategory.TARGET,
                Map.of("blank", new CustomAction("{target.name}", "/say hi", null)));
        assertThrows(IllegalArgumentException.class, () -> PhraseRenderer.render(blank, Map.of("target.name", "")));
    }

    @Test
    void unreferencedCustomDoesNotRenderOrBlock() {
        Phrase unreferenced = new Phrase("你好", "minecraft:paper", "你好", PhraseCategory.ALWAYS,
                Map.of("unused", new CustomAction("{item.custom_name}", "/help", null)));
        assertTrue(unreferenced.referencedCustomIds().isEmpty());
        assertEquals("你好", PhraseRenderer.render(unreferenced, Map.of("item.custom_name", "")));
        assertEquals("你好", PhraseRenderer.render(unreferenced, Map.of()));
        Phrase used = new Phrase("你好", "minecraft:paper", "{item.custom.unused}", PhraseCategory.ALWAYS,
                Map.of("unused", new CustomAction("{item.custom_name}", "/help", null)));
        assertEquals(java.util.Set.of("unused"), used.referencedCustomIds());
        assertThrows(IllegalArgumentException.class,
                () -> PhraseRenderer.render(used, Map.of("item.custom_name", "")));
    }


}
