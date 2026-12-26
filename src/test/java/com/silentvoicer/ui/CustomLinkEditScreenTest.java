package com.silentvoicer.ui;

import com.silentvoicer.config.CustomAction;
import com.silentvoicer.ui.CustomLinkEditScreen.Draft;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CustomLinkEditScreenTest {
    @Test
    void suggestedIdStartsCleanButClearingItIsAnEdit() {
        var initial = Draft.initial("link3", null);
        assertEquals(new Draft("link3", "", "", ""), initial);
        assertNotEquals(new Draft("", "", "", ""), initial);
        assertNotEquals(new Draft("link3", "", " ", ""), initial);
    }

    @Test
    void eachRawFieldCountsEvenIfSaveWouldRejectOrTrimIt() {
        var initial = Draft.initial("help", new CustomAction("帮助", "hello", "悬停"));
        assertNotEquals(initial, new Draft("Bad ID!", "帮助", "hello", "悬停"));
        assertNotEquals(initial, new Draft("help", " 帮助", "hello", "悬停"));
        assertNotEquals(initial, new Draft("help", "帮助", "", "悬停"));
        assertNotEquals(initial, new Draft("help", "帮助", "hello", "悬停 "));
        assertEquals(initial, new Draft("help", "帮助", "hello", "悬停"));
    }

    @Test
    void absentHoverMatchesTheEmptyWidgetAndRestoredValuesAreClean() {
        var action = new CustomAction("Name", " message ");
        var initial = Draft.initial("id", action);
        assertNotEquals(initial, new Draft("id", "Name", "message", ""));
        assertNotEquals(initial, new Draft("id", "Name", " message ", "hint"));
        assertEquals(initial, new Draft("id", "Name", " message ", ""));
        assertNull(action.hover());
    }
}
