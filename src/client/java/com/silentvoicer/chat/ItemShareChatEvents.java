package com.silentvoicer.chat;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.Optional;

/** Registers parsing of item and world-target share markers in incoming player chat. */
public final class ItemShareChatEvents {
    private ItemShareChatEvents() {
    }

    public static void register() {
        ClientReceiveMessageEvents.ALLOW_CHAT.register((message, signedMessage, sender, params, receptionTimestamp) -> {
            Minecraft client = Minecraft.getInstance();
            if (client.level == null) {
                return true;
            }
            Optional<Component> parsed = ItemShareLinks.replaceMarkers(message, client.level.registryAccess());
            if (parsed.isEmpty()) {
                parsed = TargetShareLinks.replaceMarkers(message, TargetShareIcons::iconFor);
            }
            if (parsed.isEmpty()) {
                return true;
            }
            client.gui.chatListener().handleSystemMessage(parsed.get(), false);
            return false;
        });
    }
}
