package com.silentvoicer;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Client-only entry point for Silent Voicer. */
public final class SilentVoicerClient implements ClientModInitializer {
	public static final String MOD_ID = "silentvoicer";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitializeClient() {
		LOGGER.info("Silent Voicer client initialized.");
	}
}
