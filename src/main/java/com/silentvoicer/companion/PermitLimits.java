package com.silentvoicer.companion;

import com.silentvoicer.companion.CompanionProtocol.Ack;
import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;

import static com.silentvoicer.companion.CompanionProtocol.COOLDOWN_MS;
import static com.silentvoicer.companion.CompanionProtocol.PER_MINUTE;
import static com.silentvoicer.companion.CompanionProtocol.VERSION;

/** Startup-only policy. Missing fields keep the legacy defaults; each limit can be disabled separately. */
record PermitLimits(int cooldownMs, int perMinute, boolean cooldownEnabled, boolean perMinuteEnabled,
                    boolean forcePresets) {
    static final int WINDOW_MS = 60_000;
    static final PermitLimits DEFAULT = new PermitLimits(COOLDOWN_MS, PER_MINUTE, true, true, false);

    PermitLimits {
        if (cooldownMs < COOLDOWN_MS || cooldownMs > WINDOW_MS || perMinute < 1 || perMinute > PER_MINUTE) {
            throw new IllegalArgumentException("Invalid wheel limits");
        }
    }

    Ack ack() {
        return new Ack(VERSION, cooldownEnabled ? cooldownMs : 0, perMinuteEnabled ? perMinute : 0, forcePresets);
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
            Boolean cooldownEnabled = null;
            Boolean perMinuteEnabled = null;
            Boolean forcePresets = null;
            while (reader.hasNext()) {
                String name = reader.nextName();
                if (name.equals("cooldownMs") && cooldown == null) {
                    cooldown = readInteger(reader);
                } else if (name.equals("perMinute") && count == null) {
                    count = readInteger(reader);
                } else if (name.equals("cooldownEnabled") && cooldownEnabled == null) {
                    cooldownEnabled = readBoolean(reader);
                } else if (name.equals("perMinuteEnabled") && perMinuteEnabled == null) {
                    perMinuteEnabled = readBoolean(reader);
                } else if (name.equals("forcePresets") && forcePresets == null) {
                    forcePresets = readBoolean(reader);
                } else {
                    throw new IOException("Unknown or duplicate wheel limit");
                }
            }
            reader.endObject();
            if (reader.peek() != JsonToken.END_DOCUMENT) {
                throw new IOException("Trailing data in wheel limits");
            }
            return new PermitLimits(cooldown == null ? COOLDOWN_MS : cooldown,
                    count == null ? PER_MINUTE : count,
                    cooldownEnabled == null || cooldownEnabled,
                    perMinuteEnabled == null || perMinuteEnabled,
                    forcePresets != null && forcePresets);
        }
    }

    private static int readInteger(JsonReader reader) throws IOException {
        if (reader.peek() != JsonToken.NUMBER) {
            throw new IOException("Expected an integer wheel limit");
        }
        // Do not coerce strings, fractions or exponents to integers.
        return Integer.parseInt(reader.nextString());
    }

    private static boolean readBoolean(JsonReader reader) throws IOException {
        if (reader.peek() != JsonToken.BOOLEAN) {
            throw new IOException("Expected a boolean wheel limit switch");
        }
        return reader.nextBoolean();
    }
}
