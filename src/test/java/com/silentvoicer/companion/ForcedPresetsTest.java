package com.silentvoicer.companion;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static com.silentvoicer.companion.CompanionProtocol.*;
import static org.junit.jupiter.api.Assertions.*;

class ForcedPresetsTest {
    private final List<CustomPacketPayload> packets = new ArrayList<>();
    private final List<String> chat = new ArrayList<>();
    private final List<String> notices = new ArrayList<>();
    private final WheelSession session = new WheelSession(() -> 0L, () -> true,
            packets::add, chat::add, notices::add);

    @AfterEach
    void clearPresets() {
        ServerPhrases.clear();
    }

    private void forceWithPreset() {
        session.advertise("0.1.0", true);
        session.acknowledge(new Ack(VERSION, 1000, 10, true));
        session.sync(new PresetBook(1, List.of(
                new PresetBook.Entry("hello", "world", "问候", "集合"),
                new PresetBook.Entry("iron", "inventory", "缺铁", "需要铁"))));
    }

    @Test
    void forcedSessionRejectsLocalTextButAllowsServerPresetText() {
        ServerPhrases.clear();
        forceWithPreset();
        packets.clear();
        session.select("本地短语");
        assertTrue(packets.isEmpty());
        assertEquals(List.of("preset_required"), notices);

        session.select("集合");
        assertEquals(1, packets.size());
        assertInstanceOf(Request.class, packets.getFirst());
        session.close();
    }

    @Test
    void pendingLocalTextSelectedDuringHandshakeIsDroppedAfterForcedAck() {
        ServerPhrases.clear();
        session.advertise("0.1.0", true);
        session.select("本地短语");
        int beforeAck = packets.size();
        session.acknowledge(new Ack(VERSION, 1000, 10, true));
        assertEquals(beforeAck, packets.size());
        assertEquals(List.of("preset_required"), notices);
        assertTrue(chat.isEmpty());
        assertTrue(session.isForcedPresets());
    }
}
