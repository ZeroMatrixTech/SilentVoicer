package com.silentvoicer.ui;

import com.silentvoicer.ui.PhraseEditScreen.Input;
import com.silentvoicer.ui.PhraseEditScreen.Layout;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PhraseEditScreenTest {
    @Test
    void editorLeavesRoomForInputsSampleAndThreeStatusLines() {
        for (int height = 240; height <= 1080; height++) {
            Layout layout = Layout.at(height);
            String at = "height=" + height;
            assertTrue(layout.top() >= 0, at);
            assertTrue(layout.step() >= 34, at);
            assertTrue(layout.top() + 2 * layout.step() + 32 < layout.category(), at);
            int afterCategoryDescription = layout.category() + 34;
            assertTrue(layout.preview() >= afterCategoryDescription, at);
            assertTrue(layout.buttons() >= afterCategoryDescription, at);
            // Preview title, warning and at least one sample line.
            assertTrue(layout.previewBottom() - layout.preview() >= 33, at);
            assertTrue(layout.previewBottom() <= layout.buttons()
                    || layout.buttons() + 20 <= layout.preview(), at);
            assertTrue(layout.buttons() + 20 <= layout.status(), at);
            assertTrue(layout.previewBottom() <= layout.status(), at);
            assertTrue(layout.status() + 30 <= height, at);
        }
    }

    @Test
    void sequentialInsertsAdvanceTheCaretAndLeaveSuffixIntact() {
        String prefix = "坐标🐉 ";
        var before = new Input(prefix + " END", prefix.length());
        var first = before.insert("{player.x}");
        var second = first.insert("{player.custom.help}");
        assertEquals(prefix + "{player.x}{player.custom.help} END", second.text());
        assertEquals(second.text().indexOf(" END"), second.cursor());
        assertEquals(prefix + " END", before.text());
    }

    @Test
    void initialDraftStartsAtEndAndInsertionAtStartRetainsAllText() {
        assertEquals(new Input("abc", 3), Input.capture(null, "abc"));
        assertEquals(new Input("{player.x}abc", 10), new Input("abc", 0).insert("{player.x}"));
    }
}
