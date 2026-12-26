package com.silentvoicer.template;

import com.silentvoicer.chat.CustomShareLinks;
import com.silentvoicer.chat.StyledMessageLinks;
import com.silentvoicer.config.Phrase;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ChatMessageTest {
    @Test
    void styledPreviewIncludesTheWireOverhead() {
        String text = "大家先到北边的村庄集合，带上铁镐、干粮、火把和备用木材。穿过白桦林以后沿河向西走，"
                + "看到石桥就往右转，在山脚下的废弃矿井入口等我。有人掉队请发坐标，不要单独进入洞穴。";
        assertEquals(82, text.length());
        assertEquals(text, ChatMessage.prepare(text).wire());
        Phrase phrase = new Phrase("村庄", "minecraft:paper", "&a" + text);
        String rendered = PhraseRenderer.render(phrase, Map.of());
        ChatMessage message = ChatMessage.prepare(rendered);
        assertEquals(84, rendered.length());
        assertEquals(StyledMessageLinks.encodeIfStyled(rendered).length(), message.length());
        assertEquals(ChatMessage.Problem.ENCODED_TOO_LONG, message.problem());
        assertTrue(PhraseRenderer.exceedsStaticLimit(phrase));
        assertNull(message.wire());
    }

    @Test
    void styleCodesAndBlankSubstitutionsCannotProduceAChatMessage() {
        Phrase phrase = new Phrase("物品", "minecraft:paper", "&a{item.custom_name}");
        for (String value : new String[]{"", "  ", "　"}) {
            ChatMessage message = ChatMessage.prepare(PhraseRenderer.render(phrase, Map.of("item.custom_name", value)));
            assertEquals(ChatMessage.Problem.EMPTY, message.problem());
            assertFalse(message.canSend());
            assertNull(message.wire());
        }
    }

    @Test
    void bothLimitsAndStyledLinksArePreserved() {
        String exact = "a".repeat(256);
        assertEquals(exact, ChatMessage.prepare(exact).wire());
        assertEquals(ChatMessage.Problem.RENDERED_TOO_LONG, ChatMessage.prepare("§a" + exact).problem());
        String link = "§a" + CustomShareLinks.encode("材料", "木板", null);
        assertEquals(StyledMessageLinks.encodeIfStyled(link), ChatMessage.prepare(link).wire());
        assertTrue(ChatMessage.prepare(link).canSend());
    }
}
