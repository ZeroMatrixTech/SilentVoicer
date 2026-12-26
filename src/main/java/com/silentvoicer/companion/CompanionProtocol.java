package com.silentvoicer.companion;

import io.netty.buffer.ByteBuf;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** v1 authorizes wheel selections. Neither direction carries chat text. */
public final class CompanionProtocol implements ModInitializer {
    public static final int VERSION = 1;
    public static final int COOLDOWN_MS = 1000;
    public static final int PER_MINUTE = 10;

    public record Hello(int version, String modVersion) implements CustomPacketPayload {
        public static final Type<Hello> TYPE = new Type<>(id("hello"));
        static final StreamCodec<ByteBuf, Hello> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Hello::version, ByteBufCodecs.stringUtf8(64), Hello::modVersion, Hello::new);

        @Override public Type<Hello> type() { return TYPE; }
    }

    public record Ack(int version, int cooldownMs, int perMinute) implements CustomPacketPayload {
        public static final Type<Ack> TYPE = new Type<>(id("ack"));
        static final StreamCodec<ByteBuf, Ack> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Ack::version, ByteBufCodecs.VAR_INT, Ack::cooldownMs,
                ByteBufCodecs.VAR_INT, Ack::perMinute, Ack::new);

        @Override public Type<Ack> type() { return TYPE; }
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
        return Identifier.fromNamespaceAndPath("silentvoicer", "v1/" + path);
    }

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.serverboundPlay().register(Hello.TYPE, Hello.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Request.TYPE, Request.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Ack.TYPE, Ack.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Reply.TYPE, Reply.CODEC);
    }
}
