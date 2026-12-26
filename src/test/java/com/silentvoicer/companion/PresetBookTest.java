package com.silentvoicer.companion;

import com.silentvoicer.companion.PresetBook.Entry;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class PresetBookTest {
    private static final Entry SAMPLE = new Entry("hello_1", "world", "问候", "大家好！ A & B");

    @Test
    void snapshotIsImmutableAndIdsAreGloballyUnique() {
        var entries = new ArrayList<>(List.of(SAMPLE));
        var book = new PresetBook(0, entries);
        entries.clear();
        assertEquals(List.of(SAMPLE), book.entries());
        assertThrows(UnsupportedOperationException.class, () -> book.entries().clear());
        Entry duplicate = new Entry(SAMPLE.id(), "inventory", "另一项", "看看这个");
        assertThrows(IllegalArgumentException.class, () -> new PresetBook(0, List.of(SAMPLE, duplicate)));
        assertThrows(IllegalArgumentException.class, () -> new PresetBook(-1, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new PresetBook(0, null));
    }

    @Test
    void inclusiveLimitsAndContexts() {
        String id = "a".repeat(32);
        String name = "名".repeat(32);
        String text = "🐉".repeat(128);
        assertDoesNotThrow(() -> new Entry(id, "inventory", name, text));
        for (String bad : List.of("", "Hello", "a-b", "a.b", "a b", id + "a")) {
            assertThrows(IllegalArgumentException.class, () -> new Entry(bad, "world", name, text));
        }
        assertThrows(IllegalArgumentException.class, () -> new Entry(id, "WORLD", name, text));
        assertThrows(IllegalArgumentException.class, () -> new Entry(id, "world", name + "a", text));
        assertThrows(IllegalArgumentException.class, () -> new Entry(id, "world", name, text + "a"));
        var many = IntStream.range(0, 33).mapToObj(i -> new Entry("id" + i, "world", name, text)).toList();
        assertDoesNotThrow(() -> new PresetBook(1, many.subList(0, 32)));
        assertThrows(IllegalArgumentException.class, () -> new PresetBook(1, many));
    }

    @Test
    void onlyPlainSingleLineLiterals() {
        assertFalse(PresetBook.containsMarker("示例[ſv]"));
        assertTrue(PresetBook.containsMarker("示例[sv]"));
        for (String bad : List.of("", " ", "\u00a0", "/op", "  /op", "\u3000 /op", "\u00a0/op",
                "a\nb", "a\rb", "a\tb", "a\u007fb", "a\u200fb", "a\u2028b", "a\u2029b", "\ud800",
                "§a", "&A", "&#ff00aa", "&&", "{player.name}", "{unclosed", "x[SV:1:abc]", "[SV", "abc[svX",
                "[SVT:1:any]", "[SVC:1:any]", "[SVW:1:any]")) {
            assertThrows(IllegalArgumentException.class, () -> new Entry("id", "world", "name", bad), bad);
            assertThrows(IllegalArgumentException.class, () -> new Entry("id", "world", bad, "text"), bad);
        }
    }
}
