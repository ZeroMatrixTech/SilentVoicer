package com.silentvoicer.chat;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.Optional;

/** Registers the single chat entry point that rebuilds all Silent Voicer link markers. */
public final class ChatLinkEvents {
    private ChatLinkEvents() {
    }

    public static void register() {
        ClientReceiveMessageEvents.ALLOW_CHAT.register((message, signedMessage, sender, params, receptionTimestamp) -> {
            Minecraft client = Minecraft.getInstance();
            if (client.level == null) {
                return true;
            }
            Optional<Component> parsed = ChatLinkRegistry.replaceMarkers(message,
                    new ChatLinkContext(client.level.registryAccess()));
            if (parsed.isEmpty()) {
                return true;
            }
            client.gui.chatListener().handleSystemMessage(parsed.get(), false);
            return false;
        });
    }
}
