package com.silentvoicer.companion;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.silentvoicer.companion.PresetBook.Entry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.StringReader;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Dedicated server thread only. A successful atomic replace is the commit point for every edit. */
public final class PresetStore {
    private static final Logger LOGGER = LoggerFactory.getLogger(PresetStore.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final int MAX_FILE_BYTES = 128 * 1024;
    private static final PresetBook EMPTY = new PresetBook(0, List.of());
    private final Path file;
    private PresetBook current = EMPTY;
    private String original;
    private boolean readOnly;

    private PresetStore(Path file) {
        this.file = file.toAbsolutePath();
    }

    public static PresetStore open(Path file) {
        PresetStore store = new PresetStore(file);
        try {
            store.original = store.readFile();
            if (store.original != null) {
                store.current = parse(store.original);
            }
        } catch (IOException | RuntimeException e) {
            store.readOnly = true;
            LOGGER.error("Preset file {} cannot be loaded. Editing disabled until fixed and restarted.", file, e);
        }
        return store;
    }

    public PresetBook current() {
        return current;
    }

    boolean readOnly() {
        return readOnly;
    }

    PresetBook add(long revision, Entry entry) throws IOException {
        List<Entry> entries = edit(revision);
        entries.add(entry);
        return save(entries);
    }

    PresetBook delete(long revision, String id) throws IOException {
        List<Entry> entries = edit(revision);
        entries.remove(indexOf(id));
        return save(entries);
    }

    PresetBook rename(long revision, String id, String name) throws IOException {
        List<Entry> entries = edit(revision);
        int index = indexOf(id);
        Entry old = entries.get(index);
        entries.set(index, new Entry(old.id(), old.wheel(), name, old.text()));
        return save(entries);
    }

    PresetBook move(long revision, String id, int position) throws IOException {
        List<Entry> entries = edit(revision);
        if (position < 1 || position > entries.size()) {
            throw new IllegalArgumentException("Invalid preset position.");
        }
        Entry entry = entries.remove(indexOf(id));
        entries.add(position - 1, entry);
        return save(entries);
    }

    private int indexOf(String id) {
        for (int i = 0; i < current.entries().size(); i++) {
            if (current.entries().get(i).id().equals(id)) {
                return i;
            }
        }
        throw new IllegalArgumentException("Unknown preset ID.");
    }

    private List<Entry> edit(long revision) {
        if (readOnly) {
            throw new IllegalArgumentException("Preset file unavailable. Check the server log and restart after repair.");
        }
        if (revision != current.revision()) {
            throw new IllegalArgumentException("Revision conflict. Current revision " + current.revision()
                    + ". Run /svpreset list before editing.");
        }
        if (revision == Long.MAX_VALUE) {
            throw new IllegalArgumentException("Preset revision exhausted.");
        }
        return new ArrayList<>(current.entries());
    }

    private PresetBook save(List<Entry> entries) throws IOException {
        PresetBook next = new PresetBook(current.revision() + 1, entries);
        String json = GSON.toJson(next) + "\n";
        Files.createDirectories(file.getParent());
        Path temporary = Files.createTempFile(file.getParent(), "silentvoicer-presets-", ".tmp");
        try {
            Files.writeString(temporary, json, StandardCharsets.UTF_8);
            try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.WRITE)) {
                channel.force(true);
            }
            if (!java.util.Objects.equals(original, readFile())) {
                readOnly = true;
                throw new IOException("Preset file changed on disk. Restart to load the new version.");
            }
            Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException failure) {
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException cleanup) {
                failure.addSuppressed(cleanup);
            }
            throw failure;
        }
        current = next;
        original = json;
        return next;
    }

    private String readFile() throws IOException {
        if (Files.isSymbolicLink(file)) {
            throw new IOException("Expected a regular preset file.");
        }
        if (Files.notExists(file)) {
            return null;
        }
        if (!Files.isRegularFile(file) || Files.size(file) > MAX_FILE_BYTES) {
            throw new IOException("Expected a regular preset file no larger than " + MAX_FILE_BYTES + " bytes.");
        }
        return Files.readString(file, StandardCharsets.UTF_8);
    }

    // Reject extra, missing or duplicate fields instead of silently discarding data on the next save.
    private static PresetBook parse(String json) throws IOException {
        try (JsonReader in = new JsonReader(new StringReader(json))) {
            in.setStrictness(Strictness.STRICT);
            Long revision = null;
            List<Entry> entries = null;
            in.beginObject();
            while (in.hasNext()) {
                String field = in.nextName();
                if (field.equals("revision") && revision == null && in.peek() == JsonToken.NUMBER) {
                    revision = Long.parseLong(in.nextString());
                } else if (field.equals("entries") && entries == null) {
                    entries = new ArrayList<>();
                    in.beginArray();
                    while (in.hasNext()) {
                        if (entries.size() >= PresetBook.MAX_ENTRIES) {
                            throw new IOException("Too many presets.");
                        }
                        entries.add(readEntry(in));
                    }
                    in.endArray();
                } else {
                    throw new IOException("Invalid preset book field at " + in.getPath());
                }
            }
            in.endObject();
            if (revision == null || entries == null || in.peek() != JsonToken.END_DOCUMENT) {
                throw new IOException("Expected one preset book with revision and entries.");
            }
            return new PresetBook(revision, entries);
        }
    }

    private static Entry readEntry(JsonReader in) throws IOException {
        Map<String, String> fields = new HashMap<>();
        in.beginObject();
        while (in.hasNext()) {
            String key = in.nextName();
            if (!List.of("id", "wheel", "name", "text").contains(key)
                    || in.peek() != JsonToken.STRING || fields.putIfAbsent(key, in.nextString()) != null) {
                throw new IOException("Invalid preset field at " + in.getPath());
            }
        }
        in.endObject();
        return new Entry(fields.get("id"), fields.get("wheel"), fields.get("name"), fields.get("text"));
    }
}
