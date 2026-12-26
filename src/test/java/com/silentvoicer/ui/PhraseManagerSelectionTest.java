package com.silentvoicer.ui;

import org.junit.jupiter.api.Test;

import static com.silentvoicer.ui.PhraseManagerScreen.visibleSelection;
import static org.junit.jupiter.api.Assertions.assertEquals;

class PhraseManagerSelectionTest {
    @Test
    void changingPageCannotKeepAnOffscreenActionTarget() {
        int selected = visibleSelection(0, 0, 3, 4);
        assertEquals(0, selected);
        selected = visibleSelection(selected, 1, 3, 4);
        assertEquals(-1, selected);
        assertEquals(-1, visibleSelection(selected, 0, 3, 4));
    }

    @Test
    void resizeKeepsOnlyExistingVisibleRows() {
        assertEquals(2, visibleSelection(2, 1, 2, 5));
        assertEquals(-1, visibleSelection(3, 1, 2, 5));
        assertEquals(-1, visibleSelection(4, 0, 5, 4));
        assertEquals(-1, visibleSelection(0, 0, 3, 0));
    }
}
