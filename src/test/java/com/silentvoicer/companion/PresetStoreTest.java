package com.silentvoicer.companion;

import com.silentvoicer.companion.PresetBook.Entry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PresetStoreTest {
    private static final Entry FIRST = new Entry("first", "world", "集合", "大家集合！");
    private static final Entry SECOND = new Entry("item", "inventory", "物品", "Check A & B");
    @TempDir Path temp;

    @Test
    void commandsPersistInOrderAndKeepStableIds() throws IOException {
        Path file = temp.resolve("config/presets.json");
        var store = PresetStore.open(file);
        assertEquals(new PresetBook(0, List.of()), store.current());
        assertFalse(store.readOnly());
        assertFalse(Files.exists(file.getParent()));
        assertEquals(new PresetBook(1, List.of(FIRST)), store.add(0, FIRST));
        assertEquals(new PresetBook(2, List.of(FIRST, SECOND)), store.add(1, SECOND));
        assertEquals(new PresetBook(3, List.of(SECOND, FIRST)), store.move(2, "item", 1));
        var renamed = new Entry("item", "inventory", "新 名称", SECOND.text());
        var expected = new PresetBook(4, List.of(renamed, FIRST));
        assertEquals(expected, store.rename(3, "item", renamed.name()));
        var reopened = PresetStore.open(file);
        assertEquals(expected, reopened.current());
        assertEquals(new PresetBook(5, List.of(renamed)), reopened.delete(4, "first"));
        assertEquals(reopened.current(), PresetStore.open(file).current());
    }

    @Test
    void conflictAndInvalidEditsLeaveSnapshotAndFileAlone() throws IOException {
        Path file = temp.resolve("presets.json");
        var store = PresetStore.open(file);
        var original = store.add(0, FIRST);
        String json = Files.readString(file);
        var conflict = assertThrows(IllegalArgumentException.class, () -> store.add(0, SECOND));
        assertTrue(conflict.getMessage().contains("revision 1"));
        assertThrows(IllegalArgumentException.class, () -> store.rename(0, "first", "other"));
        assertThrows(IllegalArgumentException.class, () -> store.delete(0, "first"));
        assertThrows(IllegalArgumentException.class, () -> store.move(0, "first", 1));
        assertThrows(IllegalArgumentException.class, () -> store.move(1, "first", 2));
        assertThrows(IllegalArgumentException.class, () -> store.move(1, "first", 0));
        assertThrows(IllegalArgumentException.class, () -> store.delete(1, "unknown"));
        assertThrows(IllegalArgumentException.class, () -> store.rename(1, "first", "/op"));
        assertThrows(IllegalArgumentException.class, () -> store.add(1, FIRST));
        assertSame(original, store.current());
        assertEquals(json, Files.readString(file));
    }

    @Test
    void malformedFilesNeverGetReplaced() throws IOException {
        Path file = temp.resolve("presets.json");
        String empty = "{\"revision\":0,\"entries\":[]}";
        String entry = "{\"id\":\"one\",\"wheel\":\"world\",\"name\":\"name\",\"text\":\"hi\"}";
        String book = "{\"revision\":1,\"entries\":[%s]}";
        for (String invalid : List.of("", "{}", empty + empty, empty.replace(":0", ":\"0\""),
                empty.replace(":0", ":0.5"), empty.replace(":0", ":0,\"revision\":1"),
                empty.replace(":0", ":0,\"extra\":false"), book.formatted(entry + "," + entry),
                book.formatted(entry.replace("\"hi\"", "123")), book.formatted(entry.replace("hi", "/op")),
                book.formatted(entry.replace("}", ",\"id\":\"two\"}")), " ".repeat(131073))) {
            Files.writeString(file, invalid);
            var store = PresetStore.open(file);
            assertTrue(store.readOnly());
            assertEquals(new PresetBook(0, List.of()), store.current());
            assertThrows(IllegalArgumentException.class, () -> store.add(0, FIRST));
            assertEquals(invalid, Files.readString(file));
        }
    }

    @Test
    void changedDiskFileCancelsSaveAndCleansUpTemporary() throws IOException {
        Path file = temp.resolve("presets.json");
        var store = PresetStore.open(file);
        var original = store.add(0, FIRST);
        Files.writeString(file, "external edit");
        assertThrows(IOException.class, () -> store.add(1, SECOND));
        assertSame(original, store.current());
        assertTrue(store.readOnly());
        assertThrows(IllegalArgumentException.class, () -> store.delete(1, FIRST.id()));
        assertEquals("external edit", Files.readString(file));
        try (var files = Files.list(temp)) {
            assertEquals(List.of(file), files.toList());
        }
    }

    @Test
    void revisionCannotWrapAround() throws IOException {
        Path file = temp.resolve("presets.json");
        Files.writeString(file, "{\"revision\":" + Long.MAX_VALUE + ",\"entries\":[]}");
        var store = PresetStore.open(file);
        assertEquals(Long.MAX_VALUE, store.current().revision());
        assertThrows(IllegalArgumentException.class, () -> store.add(Long.MAX_VALUE, FIRST));
    }
}
