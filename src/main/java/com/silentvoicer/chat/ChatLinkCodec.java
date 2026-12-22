package com.silentvoicer.chat;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

import java.util.Optional;

/** Decodes one versioned marker type into its styled chat link. */
public interface ChatLinkCodec {
    String type();

    int version();

    Optional<Component> decodeMarker(String payload, ChatLinkContext context, Style originalStyle);
}
