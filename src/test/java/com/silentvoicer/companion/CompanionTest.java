package com.silentvoicer.companion;

import com.silentvoicer.chat.StyledMessageLinks;
import com.silentvoicer.ui.WheelClicks;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.silentvoicer.companion.CompanionProtocol.*;
import static org.junit.jupiter.api.Assertions.*;

class CompanionTest {
    private final PermitService server = new PermitService();
    private final UUID player = UUID.randomUUID();
    private final Object connection = new Object();
    private final List<CustomPacketPayload> packets = new ArrayList<>();
    private final List<String> chat = new ArrayList<>();
    private final List<String> notices = new ArrayList<>();
    private long now;
    private boolean allowed = true;
    private final WheelSession client = new WheelSession(() -> now, () -> allowed,
            packets::add, chat::add, notices::add);

    private static <T> T transfer(StreamCodec<ByteBuf, T> codec, T value) {
        ByteBuf buffer = Unpooled.buffer();
        try {
            codec.encode(buffer, value);
            T decoded = codec.decode(buffer);
            assertEquals(value, decoded);
            assertFalse(buffer.isReadable());
            return decoded;
        } finally {
            buffer.release();
        }
    }

    private void connect() {
        client.advertise("0.1.0", true);
        client.advertise("0.1.0", true);
        assertEquals(1, packets.size());
        var hello = transfer(Hello.CODEC, (Hello) packets.removeFirst());
        client.acknowledge(transfer(Ack.CODEC, server.hello(connection, hello)));
        assertTrue(chat.isEmpty());
    }

    private Reply decide(boolean permitted) {
        assertEquals(1, packets.size());
        var request = transfer(Request.CODEC, (Request) packets.removeFirst());
        return transfer(Reply.CODEC, server.request(connection, player, permitted, request, now));
    }

    @Test
    void unmoddedServerUsesOneImmediateChatPerWheelAndNoPayload() throws Exception {
        WheelClicks.select("&a我有{item.name}", client::select);
        WheelClicks.select("我有{item.name}", client::select);
        assertEquals(List.of(StyledMessageLinks.encodeIfStyled("\u00a7a我有苹果"), "我有苹果"), chat);
        assertTrue(packets.isEmpty());
        assertTrue(notices.isEmpty());
    }

    @Test
    void nonSelectionAndCancelNeverRequestOrSend() throws Exception {
        WheelClicks.cancel(client::select);
        connect();
        WheelClicks.cancel(client::select);
        assertTrue(packets.isEmpty());
        assertTrue(chat.isEmpty());
        assertTrue(notices.isEmpty());
    }

    @Test
    void checksLengthAfterStyleEncodingBeforePermit() throws Exception {
        connect();
        String body = java.util.stream.IntStream.range(0, 130)
                .mapToObj(i -> Character.toString(0x4e00 + i * 19))
                .collect(java.util.stream.Collectors.joining());
        assertTrue(StyledMessageLinks.encodeIfStyled("§a" + body).length() > 256);
        WheelClicks.select("&a" + body, client::select);
        assertTrue(packets.isEmpty());
        assertTrue(chat.isEmpty());
    }

    @Test
    void clickToPermitToChatOnceDespiteDuplicateOrUnsolicitedReplies() throws Exception {
        connect();
        client.reply(new Reply(1, Decision.ALLOW));
        WheelClicks.select("我有{item.name}", client::select);
        assertTrue(chat.isEmpty());
        var reply = decide(true);
        client.reply(new Reply(2, Decision.ALLOW));
        assertTrue(chat.isEmpty());
        client.reply(reply);
        client.reply(reply);
        assertEquals(List.of("我有苹果"), chat);
        now = 1000;
        WheelClicks.select("我有{item.name}", client::select);
        client.reply(reply);
        assertEquals(1, chat.size());
        client.reply(decide(true));
        assertEquals(List.of("我有苹果", "我有苹果"), chat);
        assertTrue(notices.isEmpty());
    }

    @Test
    void validatesExpandedTextBeforeRequestingAnything() throws Exception {
        connect();
        for (String invalid : List.of(" ", "&a  ", "a\nb", "a\u007fb", "a".repeat(255) + "{item.name}")) {
            WheelClicks.select(invalid, client::select);
        }
        assertTrue(packets.isEmpty());
        assertTrue(chat.isEmpty());
        WheelClicks.select("a".repeat(254) + "{item.name}", client::select);
        client.reply(decide(true));
        assertEquals(256, chat.getFirst().length());
    }

    @Test
    void presetsRoundTripAtBoundsAndRejectOversizedListsBeforeReadingEntries() {
        var entries = java.util.stream.IntStream.range(0, PresetBook.MAX_ENTRIES)
                .mapToObj(i -> new PresetBook.Entry("entry_" + i, "inventory",
                        "名".repeat(PresetBook.MAX_NAME), "文".repeat(PresetBook.MAX_TEXT))).toList();
        transfer(Presets.CODEC, new Presets(new PresetBook(Long.MAX_VALUE, entries)));
        transfer(Presets.CODEC, new Presets(new PresetBook(0, List.of())));
        ByteBuf buffer = Unpooled.buffer();
        try {
            buffer.writeByte(0).writeByte(PresetBook.MAX_ENTRIES + 1);
            assertThrows(io.netty.handler.codec.DecoderException.class, () -> Presets.CODEC.decode(buffer));
        } finally {
            buffer.release();
        }
    }

    @Test
    void syncIsReadOnlyAndBoundToOneHandshakeAndIncreasingRevisions() {
        var initial = new PresetBook(0, List.of(
                new PresetBook.Entry("a", "world", "A", "集合"),
                new PresetBook.Entry("b", "inventory", "B", "需要铁"),
                new PresetBook.Entry("c", "world", "C", "小心")));
        ServerPhrases.clear();
        var empty = ServerPhrases.snapshot();
        client.sync(initial);
        assertTrue(empty.isCurrent());
        connect();
        client.sync(transfer(Presets.CODEC, new Presets(initial)).book());
        var first = ServerPhrases.snapshot();
        assertEquals(List.of(new ServerPhrases.Option("A", "集合"),
                new ServerPhrases.Option("C", "小心")), first.world());
        assertEquals(List.of(new ServerPhrases.Option("B", "需要铁")), first.inventory());
        client.sync(new PresetBook(0, List.of()));
        assertTrue(first.isCurrent());
        client.sync(new PresetBook(2, List.of()));
        assertFalse(first.isCurrent());
        client.sync(initial);
        assertTrue(ServerPhrases.snapshot().world().isEmpty());
        client.sync(new PresetBook(3, initial.entries()));
        assertFalse(ServerPhrases.snapshot().inventory().isEmpty());
        client.channelLost();
        client.sync(new PresetBook(4, initial.entries()));
        assertTrue(ServerPhrases.snapshot().inventory().isEmpty());
        assertTrue(packets.isEmpty());
        assertTrue(chat.isEmpty());
    }

    @Test
    void disconnectDiscardsVisiblePresetsAndLateUpdates() {
        connect();
        var entries = List.of(new PresetBook.Entry("a", "world", "A", "集合"));
        client.sync(new PresetBook(5, entries));
        var first = ServerPhrases.snapshot();
        client.close();
        client.sync(new PresetBook(6, entries));
        assertFalse(first.isCurrent());
        assertTrue(ServerPhrases.snapshot().world().isEmpty());
        assertTrue(chat.isEmpty());
        assertTrue(packets.isEmpty());
    }

    @Test
    void serverDenialAndClientPermissionChangesNeverFallBack() throws Exception {
        connect();
        WheelClicks.select("A", client::select);
        client.reply(decide(false));
        client.reply(new Reply(1, Decision.ALLOW));
        client.select("B");
        allowed = false;
        client.reply(decide(true));
        client.select("C");
        assertTrue(chat.isEmpty());
        assertTrue(packets.isEmpty());
        assertEquals(List.of("denied", "denied", "denied"), notices);
    }

    @Test
    void expiredOrBusySelectionIsNeverQueuedOrRetried() {
        connect();
        client.select("A");
        client.select("B");
        var delayed = decide(true);
        now = 3000;
        client.reply(delayed);
        assertEquals(List.of("busy", "timeout"), notices);
        assertTrue(chat.isEmpty());
        assertTrue(packets.isEmpty());
        client.select("C");
        client.reply(delayed);
        client.reply(decide(true));
        assertEquals(List.of("C"), chat);
    }

    @Test
    void selectionDuringHandshakeStillRequiresOnePermit() throws Exception {
        client.advertise("0.1.0", true);
        WheelClicks.select("A", client::select);
        assertEquals(1, packets.size());
        var ack = server.hello(connection, (Hello) packets.removeFirst());
        client.acknowledge(ack);
        client.acknowledge(ack);
        assertTrue(chat.isEmpty());
        client.reply(decide(true));
        assertEquals(List.of("A"), chat);
    }

    @Test
    void lostConnectionWhileAwaitingPermitCannotReleaseTextAfterReconnect() {
        connect();
        client.select("before");
        var delayed = decide(true);
        client.close();
        server.disconnect(connection);
        client.reply(delayed);
        client.select("stale");
        var next = new WheelSession(() -> now, () -> allowed, packets::add, chat::add, notices::add);
        next.select("after");
        assertEquals(List.of("after"), chat);
        assertTrue(packets.isEmpty());
    }

    @Test
    void terrainLoadDoesNotConsumeTheHandshakeDeadline() {
        client.advertise("0.1.0", false);
        now = 4000;
        client.tick();
        assertTrue(packets.isEmpty());
        assertTrue(notices.isEmpty());
        connect();
        client.select("hello");
        assertTrue(chat.isEmpty());
        client.reply(decide(true));
        assertEquals(List.of("hello"), chat);
    }

    @Test
    void losingAdvertisedChannelsDuringLoadingNeverFallsBackToVanilla() {
        client.advertise("0.1.0", false);
        client.channelLost();
        client.advertise("0.1.0", true);
        client.select("before play");
        assertTrue(packets.isEmpty());
        assertTrue(chat.isEmpty());
        assertEquals(List.of("unavailable", "unavailable"), notices);
    }

    @Test
    void pendingSelectionKeepsTheExactConfirmedTextAcrossUpdates() {
        connect();
        client.sync(new PresetBook(1, List.of(new PresetBook.Entry("a", "world", "A", "集合"))));
        client.select(ServerPhrases.snapshot().world().getFirst().text());
        var grant = decide(true);
        client.sync(new PresetBook(2, List.of(new PresetBook.Entry("a", "world", "A", "改道"))));
        assertTrue(chat.isEmpty());
        client.reply(grant);
        client.reply(grant);
        assertEquals(List.of("集合"), chat);
        client.close();
    }

    @Test
    void delayedBackgroundAckDoesNotReleaseAnyText() {
        client.advertise("0.1.0", true);
        now = 3100;
        client.acknowledge(server.hello(connection, (Hello) packets.removeFirst()));
        assertTrue(packets.isEmpty());
        assertTrue(chat.isEmpty());
        client.select("only after a click");
        client.reply(decide(true));
        assertEquals(List.of("only after a click"), chat);
    }

    @Test
    void selectionDoesNotExtendBackgroundHandshakeDeadline() {
        client.advertise("0.1.0", true);
        now = 4800;
        client.select("pending");
        now = 5000;
        client.acknowledge(new Ack(VERSION, 1000, 10, false));
        assertEquals(List.of("unavailable"), notices);
        assertEquals(1, packets.size());
        assertTrue(chat.isEmpty());
    }

    @Test
    void handshakeTimeoutBlocksLateAckAndSelection() {
        client.advertise("0.1.0", true);
        client.select("pending");
        now = 1000;
        client.acknowledge(new Ack(VERSION, 1000, 10, false));
        client.select("A");
        assertTrue(chat.isEmpty());
        assertEquals(1, packets.size());
        assertEquals(List.of("unavailable", "unavailable"), notices);
    }

    @Test
    void protocolMismatchCannotGrantOrResend() {
        client.advertise("0.1.0", true);
        client.acknowledge(server.hello(connection, new Hello(VERSION + 1, "future")));
        client.select("A");
        assertEquals(Decision.INVALID, server.request(connection, player, true, new Request(1), now).decision());
        assertTrue(chat.isEmpty());
        assertEquals(List.of("incompatible", "unavailable"), notices);
    }

    @Test
    void channelLossAndDisconnectDiscardPendingAndStaleWheels() {
        connect();
        client.select("A");
        var delayed = decide(true);
        client.channelLost();
        client.reply(delayed);
        client.select("B");
        client.close();
        client.select("C");
        client.reply(delayed);
        assertTrue(chat.isEmpty());
        assertTrue(packets.isEmpty());
        assertEquals(List.of("unavailable", "unavailable"), notices);
    }

    @Test
    void serverEnforcesSlidingMinuteAndCooldownAcrossReconnects() {
        connect();
        for (int i = 0; i < 10; i++) {
            now = i * 1000;
            client.select("A");
            client.reply(decide(true));
        }
        now = 9999;
        client.select("B");
        client.reply(decide(true));
        now = 10000;
        client.select("C");
        client.reply(decide(true));
        assertEquals(10, chat.size());
        assertEquals(List.of("cooldown", "limit"), notices);
        server.disconnect(connection);
        assertEquals(Decision.INVALID, server.request(connection, player, true, new Request(13), now).decision());
        Object next = new Object();
        server.hello(next, new Hello(VERSION, "0.1.0"));
        assertEquals(Decision.LIMIT, server.request(next, player, true, new Request(1), 59999).decision());
        assertEquals(Decision.ALLOW, server.request(next, player, true, new Request(2), 60000).decision());
        server.hello(next, new Hello(VERSION, "0.1.0"));
        assertEquals(Decision.INVALID, server.request(next, player, true, new Request(2), 61000).decision());
    }
}
