package com.silentvoicer.companion;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ServerboundPlayChannelEvents;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

import java.util.function.Consumer;

import static com.silentvoicer.companion.CompanionProtocol.*;

public final class CompanionClient {
    private static ClientPacketListener connection;
    private static PacketSender peer;
    private static WheelSession session;
    private static final String MOD_VERSION = FabricLoader.getInstance().getModContainer("silentvoicer")
            .map(container -> container.getMetadata().getVersion().getFriendlyString())
            .orElse("dev");

    private CompanionClient() {
    }

    public static void register() {
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            if (session != null) {
                session.close();
            }
            connection = handler;
            peer = sender;
            session = new WheelSession(Util::getMillis,
                    () -> client.getConnection() == handler && handler.isAcceptingMessages()
                            && client.player != null && client.computeChatAbilities().canSendMessages(),
                    sender::sendPacket, handler::sendChat, key -> notice(client, key));
        });
        ServerboundPlayChannelEvents.UNREGISTER.register((handler, sender, client, channels) -> {
            if (handler == connection && (channels.contains(Hello.TYPE.id()) || channels.contains(Request.TYPE.id()))) {
                session.channelLost();
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(Ack.TYPE, (ack, context) -> {
            if (context.responseSender() == peer) {
                session.acknowledge(ack);
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(Presets.TYPE, (presets, context) -> {
            if (context.responseSender() == peer && session != null) {
                session.sync(presets.book());
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(Reply.TYPE, (reply, context) -> {
            if (context.responseSender() == peer) {
                session.reply(reply);
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // Fabric sends the initial channel registration after JOIN listeners return.
            if (session != null && client.getConnection() == connection && client.player != null) {
                // Terrain loading can stall packet handling for seconds. Start the deadline in game.
                checkChannels(client.gui.screen() == null && client.gui.overlay() == null);
                session.tick();
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            if (handler == connection) {
                session.close();
                session = null;
                connection = null;
                peer = null;
            }
        });
    }

    /** True only after this connection's server handed us its forced-preset policy. */
    public static boolean isForcedPresets() {
        Minecraft client = Minecraft.getInstance();
        return session != null && connection == client.getConnection() && session.isForcedPresets();
    }

    private static void checkChannels(boolean interactive) {
        if (ClientPlayNetworking.canSend(Hello.TYPE) && ClientPlayNetworking.canSend(Request.TYPE)) {
            session.advertise(MOD_VERSION, interactive);
        } else {
            session.channelLost();
        }
    }

    /** A wheel opened before a reconnect must never send into the next connection. */
    public static Consumer<String> currentSender() {
        Minecraft client = Minecraft.getInstance();
        if (session == null || connection != client.getConnection()) {
            return ignored -> notice(client, "unavailable");
        }
        // An explicit wheel open (including inventory) must check before returning a sender.
        checkChannels(true);
        return session::select;
    }

    private static void notice(Minecraft client, String key) {
        if (client.player != null) {
            client.player.sendSystemMessage(Component.translatable("screen.silentvoicer.companion." + key)
                    .withStyle(ChatFormatting.RED));
        }
    }
}
