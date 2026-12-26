package com.silentvoicer.ui;

import com.silentvoicer.config.CustomAction;
import com.silentvoicer.ui.CustomLinkListScreen.LinkPage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CustomLinkListScreenTest {
    private final LinkedHashMap<String, CustomAction> draft = new LinkedHashMap<>();
    private final LinkPage page = new LinkPage(this.draft);

    @BeforeEach
    void smallWindow() {
        for (String id : List.of("a", "b", "c", "d", "e", "f", "g")) {
            this.draft.put(id, new CustomAction("Same label", "Same text"));
        }
        this.page.resize(3);
    }

    @Test
    void pageDownClearsHiddenSelectionAndReturningDoesNotReselectIt() {
        this.page.select("a");
        assertTrue(this.page.scroll(3));
        assertEquals(List.of("d", "e", "f"), this.page.visibleIds());
        assertNull(this.page.selectedId());
        this.page.select("a");
        this.page.delete("a", true, id -> false);
        assertEquals(7, this.draft.size());
        assertTrue(this.page.scroll(-3));
        assertNull(this.page.selectedId());
    }

    @Test
    void scrollingKeepsTheSameIdOnlyWhileStillVisible() {
        this.page.select("b");
        assertFalse(this.page.scroll(-1));
        assertTrue(this.page.scroll(1));
        assertEquals("b", this.page.selectedId());
        assertTrue(this.page.scroll(1));
        assertNull(this.page.selectedId());
        this.page.scroll(-1);
        assertNull(this.page.selectedId());
    }

    @Test
    void shrinkingTheWindowClearsTheHiddenSelection() {
        this.page.resize(7);
        this.page.select("g");
        this.page.resize(3);
        assertNull(this.page.selectedId());
        this.page.delete("g", true, id -> false);
        assertTrue(this.draft.containsKey("g"));
        this.page.resize(7);
        assertNull(this.page.selectedId());
    }

    @Test
    void renamingOrMovingAnEntryCannotRetargetSelection() {
        this.page.select("b");
        this.draft.putFirst("c", this.draft.get("c"));
        this.page.resize(3);
        assertEquals("b", this.page.selectedId());
        this.draft.putFirst("renamed", this.draft.remove("b"));
        this.page.resize(3);
        assertNull(this.page.selectedId());
        this.page.delete("b", true, id -> false);
        assertTrue(this.draft.containsKey("renamed"));
        assertEquals(7, this.draft.size());
    }

    @Test
    void savingANewLinkRevealsItInsteadOfTargetingThePreviousSelection() {
        this.page.select("a");
        this.draft.put("new", new CustomAction("new name", "new text"));
        this.page.revealOnReturn("new");
        this.page.resize(2);
        assertEquals(List.of("g", "new"), this.page.visibleIds());
        assertEquals("new", this.page.selectedId());
        this.page.scroll(-2);
        this.page.resize(2);
        assertNull(this.page.selectedId());
    }

    @Test
    void savingWithoutAPriorSelectionAndCancellingAnotherEditKeepTheSavedId() {
        this.draft.put("new", new CustomAction("new name", "new text"));
        this.page.revealOnReturn("new");
        this.page.resize(3);
        assertEquals("new", this.page.selectedId());
        this.page.resize(3);
        assertEquals("new", this.page.selectedId());
    }

    @Test
    void cancelOrTemplateReferencePreservesDraftAndSelection() {
        this.page.select("c");
        var before = new LinkedHashMap<>(this.draft);
        this.page.delete("c", false, id -> fail("Cancellation must not run a deletion"));
        assertEquals(before, this.draft);
        assertEquals("c", this.page.selectedId());
        this.page.delete("c", true, "c"::equals);
        assertEquals(before, this.draft);
        assertEquals("c", this.page.selectedId());
    }

    @Test
    void staleConfirmationCannotDeleteAnotherId() {
        this.page.select("a");
        String target = this.page.selectedId();
        this.page.select("b");
        this.page.delete(target, true, id -> false);
        assertEquals(7, this.draft.size());
        assertEquals("b", this.page.selectedId());
    }

    @Test
    void confirmedDeletionReclampsLastPageAndDoesNotSelectTheNextId() {
        this.page.scroll(6);
        assertEquals(List.of("e", "f", "g"), this.page.visibleIds());
        this.page.select("f");
        this.page.delete("f", true, id -> false);
        assertFalse(this.draft.containsKey("f"));
        assertEquals(6, this.draft.size());
        assertEquals(List.of("d", "e", "g"), this.page.visibleIds());
        assertNull(this.page.selectedId());
    }
}
