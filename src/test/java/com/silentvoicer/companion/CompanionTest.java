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
        client.advertise("0.1.0");
        client.advertise("0.1.0");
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
        for (String invalid : List.of(" ", "a\nb", "a\u007fb", "a".repeat(255) + "{item.name}")) {
            WheelClicks.select(invalid, client::select);
        }
        assertTrue(packets.isEmpty());
        assertTrue(chat.isEmpty());
        WheelClicks.select("a".repeat(254) + "{item.name}", client::select);
        client.reply(decide(true));
        assertEquals(256, chat.getFirst().length());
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
        client.advertise("0.1.0");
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
    void handshakeTimeoutBlocksLateAckAndSelection() {
        client.advertise("0.1.0");
        client.select("pending");
        now = 1000;
        client.acknowledge(new Ack(VERSION, 1000, 10));
        client.select("A");
        assertTrue(chat.isEmpty());
        assertEquals(1, packets.size());
        assertEquals(List.of("unavailable", "unavailable"), notices);
    }

    @Test
    void protocolMismatchCannotGrantOrResend() {
        client.advertise("0.1.0");
        client.acknowledge(server.hello(connection, new Hello(2, "future")));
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
