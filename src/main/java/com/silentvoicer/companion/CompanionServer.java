package com.silentvoicer.companion;

import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.ChatVisiblity;

import static com.silentvoicer.companion.CompanionProtocol.*;

/** Dedicated servers only. Syncs read-only presets and grants permits without relaying player chat. */
public final class CompanionServer implements DedicatedServerModInitializer {
    @Override
    public void onInitializeServer() {
        var config = FabricLoader.getInstance().getConfigDir();
        PermitService permits = PermitService.fromConfig(config.resolve("silentvoicer-limits.json"));
        PresetStore store = PresetStore.open(config.resolve("silentvoicer-presets.json"));
        PresetCommands.register(store, (server, book) -> {
            for (var player : server.getPlayerList().getPlayers()) {
                sendPresets(permits, player, book);
            }
        });
        ServerPlayNetworking.registerGlobalReceiver(Hello.TYPE, (hello, context) -> {
            var player = context.player();
            if (player.connection.isAcceptingMessages() && ServerPlayNetworking.canSend(player, Ack.TYPE)
                    && ServerPlayNetworking.canSend(player, Reply.TYPE)) {
                Ack ack = permits.hello(player.connection, hello);
                context.responseSender().sendPacket(ack);
                if (ack.version() == VERSION) {
                    sendPresets(permits, player, store.current());
                }
            }
        });
        ServerPlayNetworking.registerGlobalReceiver(Request.TYPE, (request, context) -> {
            var player = context.player();
            if (player.connection.isAcceptingMessages() && ServerPlayNetworking.canSend(player, Reply.TYPE)) {
                boolean canChat = player.getChatVisibility() == ChatVisiblity.FULL
                        && context.server().getPlayerList().getPlayer(player.getUUID()) == player;
                context.responseSender().sendPacket(permits.request(
                        player.connection, player.getUUID(), canChat, request, Util.getMillis()));
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> permits.disconnect(handler));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 1200 == 0) {
                permits.expire(Util.getMillis());
            }
        });
    }

    private static void sendPresets(PermitService permits, ServerPlayer player, PresetBook book) {
        if (permits.hasHandshake(player.connection) && player.connection.isAcceptingMessages()
                && ServerPlayNetworking.canSend(player, Presets.TYPE)) {
            ServerPlayNetworking.send(player, new Presets(book));
        }
    }
}
