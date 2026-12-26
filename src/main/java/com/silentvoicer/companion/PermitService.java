package com.silentvoicer.companion;

import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;

import static com.silentvoicer.companion.CompanionProtocol.*;
import static com.silentvoicer.companion.PermitLimits.WINDOW_MS;

/** Server-thread state. Handshakes belong to connections, recent grants to players. */
final class PermitService {
    private static final Ack REJECTED = new Ack(0, 0, 0, false);
    private final Ack policy;
    private final Map<Object, Long> sequences = new IdentityHashMap<>();
    private final Map<UUID, ArrayDeque<Long>> grants = new HashMap<>();

    PermitService() {
        this(PermitLimits.DEFAULT.ack());
    }

    private PermitService(Ack policy) {
        this.policy = policy;
    }

    static PermitService fromConfig(Path path) {
        try {
            PermitLimits limits = PermitLimits.read(path);
            return new PermitService(limits.ack());
        } catch (IOException | IllegalArgumentException | IllegalStateException | SecurityException e) {
            // Parser exceptions may contain arbitrary file content. Log only the file and expected policy.
            LoggerFactory.getLogger("silentvoicer").error(
                    "Cannot load {} ({}). Wheel permits disabled. Expected a JSON object with optional integer "
                            + "cooldownMs ({}–{}) and perMinute (1–{}), plus boolean cooldownEnabled, "
                            + "perMinuteEnabled and forcePresets. Fix the file and restart the server.",
                    path, e.getClass().getSimpleName(), COOLDOWN_MS, WINDOW_MS, PER_MINUTE);
            return new PermitService(REJECTED);
        }
    }

    Ack hello(Object connection, Hello hello) {
        if (policy.version() != VERSION || hello.version() != VERSION || hello.modVersion().isBlank()) {
            sequences.remove(connection);
            return REJECTED;
        }
        sequences.putIfAbsent(connection, 0L);
        return policy;
    }

    Reply request(Object connection, UUID player, boolean canChat, Request request, long nowMs) {
        long id = request.sequence();
        Long last = sequences.get(connection);
        if (last == null || id <= last) {
            return new Reply(id, Decision.INVALID);
        }
        sequences.put(connection, id);
        if (!canChat) {
            return new Reply(id, Decision.DENIED);
        }
        var times = grants.computeIfAbsent(player, ignored -> new ArrayDeque<>());
        while (!times.isEmpty() && nowMs - times.getFirst() >= WINDOW_MS) {
            times.removeFirst();
        }
        if (policy.cooldownEnabled() && !times.isEmpty() && nowMs - times.getLast() < policy.cooldownMs()) {
            return new Reply(id, Decision.COOLDOWN);
        }
        if (policy.perMinuteEnabled() && times.size() >= policy.perMinute()) {
            return new Reply(id, Decision.LIMIT);
        }
        if (policy.cooldownEnabled() || policy.perMinuteEnabled()) {
            times.addLast(nowMs);
        }
        return new Reply(id, Decision.ALLOW);
    }

    boolean hasHandshake(Object connection) {
        return sequences.containsKey(connection);
    }

    void disconnect(Object connection) {
        sequences.remove(connection);
    }

    void expire(long nowMs) {
        grants.values().removeIf(times -> times.isEmpty() || nowMs - times.getLast() >= WINDOW_MS);
    }
}
