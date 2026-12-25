package com.silentvoicer.companion;

import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.ChatVisiblity;

import static com.silentvoicer.companion.CompanionProtocol.*;

/** Dedicated servers only. Never broadcasts, executes commands or substitutes for vanilla chat. */
public final class CompanionServer implements DedicatedServerModInitializer {
    @Override
    public void onInitializeServer() {
        PermitService permits = new PermitService();
        ServerPlayNetworking.registerGlobalReceiver(Hello.TYPE, (hello, context) -> {
            var player = context.player();
            if (player.connection.isAcceptingMessages() && ServerPlayNetworking.canSend(player, Ack.TYPE)
                    && ServerPlayNetworking.canSend(player, Reply.TYPE)) {
                context.responseSender().sendPacket(permits.hello(player.connection, hello));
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
}
