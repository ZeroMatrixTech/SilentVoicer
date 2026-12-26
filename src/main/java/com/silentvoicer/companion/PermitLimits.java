package com.silentvoicer.companion;

import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;

import static com.silentvoicer.companion.CompanionProtocol.COOLDOWN_MS;
import static com.silentvoicer.companion.CompanionProtocol.PER_MINUTE;

/** Startup-only policy. An absent file or omitted field uses the protocol default. */
record PermitLimits(int cooldownMs, int perMinute) {
    static final int WINDOW_MS = 60_000;
    static final PermitLimits DEFAULT = new PermitLimits(COOLDOWN_MS, PER_MINUTE);

    PermitLimits {
        if (cooldownMs < COOLDOWN_MS || cooldownMs > WINDOW_MS || perMinute < 1 || perMinute > PER_MINUTE) {
            throw new IllegalArgumentException("Invalid wheel limits");
        }
    }

    static PermitLimits read(Path path) throws IOException {
        if (Files.notExists(path, LinkOption.NOFOLLOW_LINKS)) {
            return DEFAULT;
        }
        try (JsonReader reader = new JsonReader(Files.newBufferedReader(path))) {
            reader.setStrictness(Strictness.STRICT);
            reader.beginObject();
            Integer cooldown = null;
            Integer count = null;
            while (reader.hasNext()) {
                String name = reader.nextName();
                if (name.equals("cooldownMs") && cooldown == null) {
                    cooldown = readInteger(reader);
                } else if (name.equals("perMinute") && count == null) {
                    count = readInteger(reader);
                } else {
                    throw new IOException("Unknown or duplicate wheel limit");
                }
            }
            reader.endObject();
            if (reader.peek() != JsonToken.END_DOCUMENT) {
                throw new IOException("Trailing data in wheel limits");
            }
            return new PermitLimits(cooldown == null ? COOLDOWN_MS : cooldown, count == null ? PER_MINUTE : count);
        }
    }

    private static int readInteger(JsonReader reader) throws IOException {
        if (reader.peek() != JsonToken.NUMBER) {
            throw new IOException("Expected an integer wheel limit");
        }
        // Do not coerce strings, fractions or exponents to integers.
        return Integer.parseInt(reader.nextString());
    }
}
