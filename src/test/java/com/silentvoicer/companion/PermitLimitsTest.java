package com.silentvoicer.companion;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.silentvoicer.companion.CompanionProtocol.*;
import static org.junit.jupiter.api.Assertions.*;

class PermitLimitsTest {
    private static final Hello HELLO = new Hello(VERSION, "0.1.0");
    private final Object connection = new Object();
    private final UUID player = UUID.randomUUID();

    @TempDir
    Path temp;

    private PermitService load(String json) throws IOException {
        Path file = temp.resolve("silentvoicer-limits.json");
        Files.writeString(file, json);
        PermitService service = PermitService.fromConfig(file);
        assertEquals(json, Files.readString(file));
        return service;
    }

    @Test
    void absentFileAndUnspecifiedFieldsKeepDefaultsWithoutWriting() throws IOException {
        Path path = temp.resolve("missing.json");
        assertEquals(new Ack(VERSION, 1000, 10, false), PermitService.fromConfig(path).hello(connection, HELLO));
        assertTrue(Files.notExists(path));
        assertEquals(new Ack(VERSION, 1000, 10, false), load("{}").hello(connection, HELLO));
        assertEquals(new Ack(VERSION, 60000, 10, false), load("{\"cooldownMs\":60000}").hello(connection, HELLO));
        assertEquals(new Ack(VERSION, 1000, 1, false), load("{\"perMinute\":1}").hello(connection, HELLO));
    }

    @Test
    void stricterPolicySurvivesReconnectAndExpiresOnRollingBoundaries() throws IOException {
        var service = load("{\"cooldownMs\":2500,\"perMinute\":2}");
        assertFalse(service.hasHandshake(connection));
        assertEquals(new Ack(VERSION, 2500, 2, false), service.hello(connection, HELLO));
        assertTrue(service.hasHandshake(connection));
        assertEquals(Decision.ALLOW, service.request(connection, player, true, new Request(1), 0).decision());
        service.disconnect(connection);
        assertFalse(service.hasHandshake(connection));

        Object next = new Object();
        service.hello(next, HELLO);
        assertEquals(Decision.COOLDOWN, service.request(next, player, true, new Request(1), 2499).decision());
        assertEquals(Decision.ALLOW, service.request(next, player, true, new Request(2), 2500).decision());
        service.expire(59999);
        assertEquals(Decision.LIMIT, service.request(next, player, true, new Request(3), 59999).decision());
        assertEquals(Decision.ALLOW, service.request(next, player, true, new Request(4), 60000).decision());
        assertEquals(Decision.ALLOW, service.request(next, player, true, new Request(5), 62500).decision());
        service.hello(next, new Hello(VERSION + 1, "future"));
        assertFalse(service.hasHandshake(next));
    }

    @Test
    void malformedOrLooserPoliciesRejectHandshakeAndNeverGrant() throws IOException {
        for (String invalid : List.of("", "null", "[]", "{", "{} {}", "{\"unknown\":1}",
                "{\"perMinute\":2,\"perMinute\":3}", "{\"cooldownMs\":999}", "{\"cooldownMs\":60001}",
                "{\"perMinute\":11}", "{\"perMinute\":0}", "{\"perMinute\":1.5}", "{\"perMinute\":1e0}",
                "{\"perMinute\":true}", "{\"perMinute\":null}", "{\"perMinute\":\"2\"}",
                "{\"cooldownEnabled\":1}", "{\"perMinuteEnabled\":\"false\"}",
                "{\"forcePresets\":1}", "{\"forcePresets\":\"true\"}",
                "{\"cooldownEnabled\":true,\"cooldownEnabled\":false}",
                "{\"forcePresets\":true,\"forcePresets\":false}",
                "{\"perMinute\":4294967297}", "{\"perMinute\":1,}")) {
            PermitService service = load(invalid);
            assertEquals(new Ack(0, 0, 0, false), service.hello(connection, HELLO), invalid);
            assertFalse(service.hasHandshake(connection), invalid);
            assertEquals(Decision.INVALID, service.request(connection, player, true, new Request(1), 0).decision());
        }
    }

    @Test
    void readFailureDiscardsPendingSelectionWithoutVanillaFallback() {
        var service = PermitService.fromConfig(temp); // a directory is not a readable limits file
        var packets = new ArrayList<net.minecraft.network.protocol.common.custom.CustomPacketPayload>();
        var chats = new ArrayList<String>();
        var notices = new ArrayList<String>();
        var session = new WheelSession(() -> 0L, () -> true, packets::add, chats::add, notices::add);
        session.advertise("0.1.0", true);
        session.select("pending");
        session.acknowledge(service.hello(connection, (Hello) packets.removeFirst()));
        session.select("later");
        assertTrue(packets.isEmpty());
        assertTrue(chats.isEmpty());
        assertEquals(List.of("incompatible", "unavailable"), notices);
    }
    @Test
    void limitSwitchesAndForcePresetsAreParsedWithBackwardCompatibleDefaults() throws IOException {
        assertEquals(new Ack(VERSION, 0, 10, false), load("{\"cooldownEnabled\":false}").hello(connection, HELLO));
        assertEquals(new Ack(VERSION, 1000, 0, false), load("{\"perMinuteEnabled\":false}").hello(connection, HELLO));
        assertEquals(new Ack(VERSION, 0, 0, true), load("{\"forcePresets\":true,\"cooldownEnabled\":false,"
                + "\"perMinuteEnabled\":false,\"cooldownMs\":2500,\"perMinute\":2}").hello(connection, HELLO));
    }

    @Test
    void disabledLimitsAreSkippedIndividually() throws IOException {
        var cooldownOff = load("{\"cooldownEnabled\":false,\"perMinute\":2}");
        cooldownOff.hello(connection, HELLO);
        assertEquals(Decision.ALLOW, cooldownOff.request(connection, player, true, new Request(1), 0).decision());
        assertEquals(Decision.ALLOW, cooldownOff.request(connection, player, true, new Request(2), 0).decision());
        assertEquals(Decision.LIMIT, cooldownOff.request(connection, player, true, new Request(3), 0).decision());

        Object connection2 = new Object();
        var perMinuteOff = load("{\"perMinuteEnabled\":false}");
        perMinuteOff.hello(connection2, HELLO);
        for (int i = 1; i <= 20; i++) {
            assertEquals(Decision.ALLOW,
                    perMinuteOff.request(connection2, player, true, new Request(i), i * 1000L).decision());
        }

        Object connection3 = new Object();
        var bothOff = load("{\"cooldownEnabled\":false,\"perMinuteEnabled\":false}");
        bothOff.hello(connection3, HELLO);
        for (int i = 1; i <= 20; i++) {
            assertEquals(Decision.ALLOW,
                    bothOff.request(connection3, player, true, new Request(i), 0).decision());
        }
    }

}
