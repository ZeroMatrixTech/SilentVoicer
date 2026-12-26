package com.silentvoicer;

import com.mojang.blaze3d.platform.InputConstants;
import com.silentvoicer.chat.ChatLinkEvents;
import com.silentvoicer.companion.CompanionClient;
import com.silentvoicer.config.ConfigManager;
import com.silentvoicer.input.WheelController;
import com.silentvoicer.ui.SettingsScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.lwjgl.sdl.SDLMouse;
import org.slf4j.LoggerFactory;

/** Client-only entry point for Silent Voicer. */
public final class SilentVoicerClient implements ClientModInitializer {
    public static final String MOD_ID = "silentvoicer";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static KeyMapping openWheelKey;
    public static KeyMapping openSettingsKey;
    private static boolean loadFailureNoticeShown;

    @Override
    public void onInitializeClient() {
        ConfigManager.initialize();

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(MOD_ID, "controls"));
        openWheelKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.silentvoicer.open_wheel", InputConstants.KEY_LALT, category));
        openSettingsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.silentvoicer.open_settings", InputConstants.KEY_K, category));

        ClientTickEvents.END_CLIENT_TICK.register(SilentVoicerClient::onEndTick);
        ChatLinkEvents.register();
        CompanionClient.register();
        LOGGER.info("Silent Voicer client initialized.");
    }

    private static void onEndTick(Minecraft client) {
        while (openSettingsKey.consumeClick()) {
            if (client.gui.screen() == null && client.player != null) {
                client.gui.setScreen(new SettingsScreen(null));
            }
        }
        WheelController.tickInventoryOverlay(client);
        showLoadFailureNoticeOnce(client);
    }

    private static void showLoadFailureNoticeOnce(Minecraft client) {
        if (!ConfigManager.hasLoadFailure() || client.player == null) {
            loadFailureNoticeShown = false;
            return;
        }
        if (loadFailureNoticeShown) {
            return;
        }
        client.player.sendSystemMessage(
                Component.translatable(ConfigManager.hasReloadFailure()
                        ? "screen.silentvoicer.reload_failed.chat"
                        : "screen.silentvoicer.load_failed.chat").withStyle(ChatFormatting.RED));
        loadFailureNoticeShown = true;
    }

    /**
     * True while the key bound to the wheel key mapping is held.
     *
     * <p>Vanilla only updates KeyMapping for game input (screen == null), and
     * Gui.setScreen calls KeyMapping.releaseAll(). Reading SDL's keyboard state
     * also works while a Screen is open, so keyboard-bound hotkeys stay usable
     * in the inventory screen.</p>
     */
    public static boolean isWheelHotkeyHeld() {
        if (openWheelKey == null) {
            return false;
        }
        InputConstants.Key boundKey = KeyMappingHelper.getBoundKeyOf(openWheelKey);
        if (boundKey.getType() == InputConstants.Type.KEYBOARD) {
            return InputConstants.isKeyDown(boundKey.getValue());
        }
        if (boundKey.getType() == InputConstants.Type.MOUSE) {
            int button = boundKey.getValue();
            if (button >= 1 && button <= 32) {
                int state = SDLMouse.SDL_GetMouseState(null, null);
                return (state & (1 << (button - 1))) != 0;
            }
        }
        return openWheelKey.isDown();
    }

}
