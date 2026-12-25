package com.silentvoicer.companion;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;

import static com.silentvoicer.companion.CompanionProtocol.*;

/** Server-thread state. Handshakes belong to connections, recent grants to players. */
final class PermitService {
    private final Map<Object, Long> sequences = new IdentityHashMap<>();
    private final Map<UUID, ArrayDeque<Long>> grants = new HashMap<>();

    Ack hello(Object connection, Hello hello) {
        if (hello.version() != VERSION || hello.modVersion().isBlank()) {
            sequences.remove(connection);
            return new Ack(0, 0, 0);
        }
        sequences.putIfAbsent(connection, 0L);
        return new Ack(VERSION, COOLDOWN_MS, PER_MINUTE);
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
        while (!times.isEmpty() && nowMs - times.getFirst() >= 60_000) {
            times.removeFirst();
        }
        if (!times.isEmpty() && nowMs - times.getLast() < COOLDOWN_MS) {
            return new Reply(id, Decision.COOLDOWN);
        }
        if (times.size() >= PER_MINUTE) {
            return new Reply(id, Decision.LIMIT);
        }
        times.addLast(nowMs);
        return new Reply(id, Decision.ALLOW);
    }

    void disconnect(Object connection) {
        sequences.remove(connection);
    }

    void expire(long nowMs) {
        grants.values().removeIf(times -> nowMs - times.getLast() >= 60_000);
    }
}
