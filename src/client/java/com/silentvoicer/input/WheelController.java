package com.silentvoicer.input;

import com.silentvoicer.config.ConfigManager;
import com.silentvoicer.config.Phrase;
import com.silentvoicer.config.WheelContext;
import com.silentvoicer.ui.WheelScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.List;

public final class WheelController {
    private WheelController() {
    }

    public static boolean openFromWorld(Minecraft client) {
        if (client.player == null || client.level == null) {
            return false;
        }
        HitResult target = client.hitResult;
        if (!(target instanceof BlockHitResult) && !(target instanceof EntityHitResult)) {
            return false;
        }
        return open(client, null, WheelContext.WORLD);
    }

    public static boolean openFromInventory(Minecraft client, Screen parentScreen) {
        if (client.player == null || client.level == null) {
            return false;
        }
        return open(client, parentScreen, WheelContext.INVENTORY);
    }

    private static boolean open(Minecraft client, Screen parentScreen, WheelContext context) {
        List<Phrase> phrases = List.copyOf(ConfigManager.get().phrases(context));
        client.gui.setScreen(new WheelScreen(parentScreen, context, phrases));
        return true;
    }
}
