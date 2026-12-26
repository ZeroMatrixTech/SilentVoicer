package com.silentvoicer.companion;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

import static com.silentvoicer.companion.CompanionProtocol.*;

/** One play connection, driven on the client thread. Replies can only release local, pending text. */
final class WheelSession {
    private enum State { VANILLA, ADVERTISED, HELLO, READY, BLOCKED, CLOSED }

    private final LongSupplier clock;
    private final BooleanSupplier canChat;
    private final Consumer<CustomPacketPayload> sendPacket;
    private final Consumer<String> sendChat;
    private final Consumer<String> notice;
    private State state = State.VANILLA;
    private long deadline;
    private long sequence;
    private long presetRevision = -1;
    private String pending;
    private boolean forcedPresets;

    WheelSession(LongSupplier clock, BooleanSupplier canChat, Consumer<CustomPacketPayload> sendPacket,
                 Consumer<String> sendChat, Consumer<String> notice) {
        this.clock = clock;
        this.canChat = canChat;
        this.sendPacket = sendPacket;
        this.sendChat = sendChat;
        this.notice = notice;
    }

    void advertise(String modVersion, boolean interactive) {
        if (state == State.VANILLA) {
            // Remember support even while loading. Losing these channels must never enable fallback.
            state = State.ADVERTISED;
        }
        if (interactive && state == State.ADVERTISED) {
            state = State.HELLO;
            // Cold startup can delay the render thread even after the loading screen disappears.
            deadline = clock.getAsLong() + 5000;
            sendPacket.accept(new Hello(VERSION, modVersion));
        }
    }

    void acknowledge(Ack ack) {
        tick();
        if (state != State.HELLO) {
            return;
        }
        if (ack.version() != VERSION || ack.cooldownMs() < 0 || ack.perMinute() < 0) {
            block("incompatible");
            return;
        }
        this.forcedPresets = ack.forcedPresets();
        state = State.READY;
        if (pending != null) {
            if (this.forcedPresets && !ServerPhrases.contains(pending)) {
                pending = null;
                notice.accept("preset_required");
            } else {
                requestPermit();
            }
        }
    }

    void sync(PresetBook book) {
        if (state != State.READY || book.revision() <= presetRevision) {
            return;
        }
        var world = new ArrayList<ServerPhrases.Option>();
        var inventory = new ArrayList<ServerPhrases.Option>();
        for (var entry : book.entries()) {
            var list = entry.wheel().equals("world") ? world : inventory;
            list.add(new ServerPhrases.Option(entry.name(), entry.text()));
        }
        ServerPhrases.replace(world, inventory);
        presetRevision = book.revision();
    }

    void select(String text) {
        tick();
        if (state == State.CLOSED) {
            return;
        }
        if (!canChat.getAsBoolean()) {
            notice.accept("denied");
        } else if (state == State.VANILLA) {
            sendChat.accept(text);
        } else if (state == State.BLOCKED || state == State.ADVERTISED) {
            notice.accept("unavailable");
        } else if (this.forcedPresets && !ServerPhrases.contains(text)) {
            notice.accept("preset_required");
        } else if (pending != null) {
            notice.accept("busy");
        } else {
            pending = text;
            if (state == State.READY) {
                requestPermit();
            } else {
                // A background handshake may take longer, but a selection waits at most one second for it.
                deadline = Math.min(deadline, clock.getAsLong() + 1000);
            }
        }
    }

    private void requestPermit() {
        deadline = clock.getAsLong() + 3000;
        sendPacket.accept(new Request(++sequence));
    }

    void reply(Reply reply) {
        tick();
        if (state != State.READY || pending == null || reply.sequence() != sequence) {
            return;
        }
        String text = pending;
        pending = null;
        switch (reply.decision()) {
            case ALLOW -> {
                if (canChat.getAsBoolean()) {
                    sendChat.accept(text);
                } else {
                    notice.accept("denied");
                }
            }
            case DENIED -> notice.accept("denied");
            case COOLDOWN -> notice.accept("cooldown");
            case LIMIT -> notice.accept("limit");
            case INVALID -> block("unavailable");
        }
    }

    void tick() {
        if (clock.getAsLong() < deadline) {
            return;
        }
        if (state == State.HELLO) {
            block("unavailable");
        } else if (pending != null) {
            pending = null;
            notice.accept("timeout");
        }
    }

    boolean isForcedPresets() {
        return this.state == State.READY && this.forcedPresets;
    }

    void channelLost() {
        if (state == State.READY || state == State.HELLO || state == State.ADVERTISED) {
            block("unavailable");
        }
    }

    private void block(String reason) {
        pending = null;
        state = State.BLOCKED;
        ServerPhrases.clear();
        notice.accept(reason);
    }

    void close() {
        pending = null;
        state = State.CLOSED;
        ServerPhrases.clear();
    }
}
