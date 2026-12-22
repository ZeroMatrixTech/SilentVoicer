package com.silentvoicer.chat;

import net.minecraft.core.HolderLookup;

/** Data available to link codecs while decoding incoming chat. */
public record ChatLinkContext(HolderLookup.Provider registries) {
}
