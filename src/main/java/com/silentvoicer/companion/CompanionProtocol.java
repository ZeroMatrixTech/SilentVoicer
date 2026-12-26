package com.silentvoicer.companion;

import io.netty.buffer.ByteBuf;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** v1 authorizes wheel selections. Only the optional server-to-client preset list carries static phrases. */
public final class CompanionProtocol implements ModInitializer {
    public static final int VERSION = 2;
    public static final int COOLDOWN_MS = 1000;
    public static final int PER_MINUTE = 10;

    public record Hello(int version, String modVersion) implements CustomPacketPayload {
        public static final Type<Hello> TYPE = new Type<>(id("hello"));
        static final StreamCodec<ByteBuf, Hello> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Hello::version, ByteBufCodecs.stringUtf8(64), Hello::modVersion, Hello::new);

        @Override public Type<Hello> type() { return TYPE; }
    }

    public record Ack(int version, int cooldownMs, int perMinute, boolean forcedPresets) implements CustomPacketPayload {
        public static final Type<Ack> TYPE = new Type<>(id("ack"));
        static final StreamCodec<ByteBuf, Ack> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Ack::version, ByteBufCodecs.VAR_INT, Ack::cooldownMs,
                ByteBufCodecs.VAR_INT, Ack::perMinute, ByteBufCodecs.BOOL, Ack::forcedPresets, Ack::new);

        public boolean cooldownEnabled() { return this.cooldownMs > 0; }
        public boolean perMinuteEnabled() { return this.perMinute > 0; }

        @Override public Type<Ack> type() { return TYPE; }
    }

    public record Presets(PresetBook book) implements CustomPacketPayload {
        public static final Type<Presets> TYPE = new Type<>(id("presets"));
        private static final StreamCodec<ByteBuf, PresetBook.Entry> ENTRY = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(PresetBook.MAX_ID), PresetBook.Entry::id,
                ByteBufCodecs.stringUtf8(9), PresetBook.Entry::wheel,
                ByteBufCodecs.stringUtf8(PresetBook.MAX_NAME), PresetBook.Entry::name,
                ByteBufCodecs.stringUtf8(PresetBook.MAX_TEXT), PresetBook.Entry::text, PresetBook.Entry::new);
        static final StreamCodec<ByteBuf, Presets> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_LONG, PresetBook::revision,
                ENTRY.apply(ByteBufCodecs.list(PresetBook.MAX_ENTRIES)), PresetBook::entries,
                PresetBook::new).map(Presets::new, Presets::book);

        @Override public Type<Presets> type() { return TYPE; }
    }

    public record Request(long sequence) implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(id("request"));
        static final StreamCodec<ByteBuf, Request> CODEC =
                ByteBufCodecs.VAR_LONG.map(Request::new, Request::sequence);

        @Override public Type<Request> type() { return TYPE; }
    }

    public enum Decision {
        ALLOW, DENIED, COOLDOWN, LIMIT, INVALID
    }

    public record Reply(long sequence, Decision decision) implements CustomPacketPayload {
        public static final Type<Reply> TYPE = new Type<>(id("reply"));
        static final StreamCodec<ByteBuf, Reply> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_LONG, Reply::sequence,
                ByteBufCodecs.stringUtf8(16).map(Decision::valueOf, Decision::name), Reply::decision, Reply::new);

        @Override public Type<Reply> type() { return TYPE; }
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("silentvoicer", "v2/" + path);
    }

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.serverboundPlay().register(Hello.TYPE, Hello.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Request.TYPE, Request.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Ack.TYPE, Ack.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Presets.TYPE, Presets.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Reply.TYPE, Reply.CODEC);
    }
}
