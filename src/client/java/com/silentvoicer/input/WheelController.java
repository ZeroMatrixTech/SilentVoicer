package com.silentvoicer.input;

import com.silentvoicer.config.ConfigManager;
import com.silentvoicer.config.Phrase;
import com.silentvoicer.config.WheelContext;
import com.silentvoicer.template.TemplateVariables;
import com.silentvoicer.ui.WheelScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.List;

public final class WheelController {
    private static WheelScreen inventoryOverlay;
    private static Screen inventoryOverlayOwner;

    private WheelController() {
    }

    public static boolean openFromWorld(Minecraft client) {
        if (client.player == null || client.level == null) {
            return false;
        }
        HitResult target = client.hitResult;
        if (target == null || target.getType() == HitResult.Type.MISS) {
            return false;
        }
        if (!(target instanceof BlockHitResult) && !(target instanceof EntityHitResult)) {
            return false;
        }
        TemplateVariables variables = TemplateVariables.capture(client.player, target);
        List<Phrase> phrases = List.copyOf(ConfigManager.get().phrases(WheelContext.WORLD));
        client.gui.setScreen(new WheelScreen(null, WheelContext.WORLD, phrases, variables));
        return true;
    }

    /**
     * Opens the inventory wheel as an overlay instead of replacing InventoryScreen.
     * Keeping the inventory screen active prevents its container from being closed
     * and leaves the inventory visibly behind the wheel.
     */
    public static boolean openFromInventory(Minecraft client, Screen parentScreen) {
        if (client.player == null || client.level == null || inventoryOverlay != null) {
            return false;
        }
        if (!isSupportedInventoryScreen(parentScreen)) {
            return false;
        }
        TemplateVariables variables = TemplateVariables.capture(client.player, null);
        List<Phrase> phrases = List.copyOf(ConfigManager.get().phrases(WheelContext.INVENTORY));
        WheelScreen overlay = new WheelScreen(null, WheelContext.INVENTORY, phrases, variables, true);
        overlay.startOverlay(parentScreen.width, parentScreen.height);
        inventoryOverlay = overlay;
        inventoryOverlayOwner = parentScreen;
        return true;
    }

    /** Both the survival inventory and the creative item picker can host the wheel overlay. */
    public static boolean isSupportedInventoryScreen(Screen screen) {
        return screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen;
    }

    /** Returns the overlay only for its owning screen while that screen is active. */
    public static WheelScreen getInventoryOverlay(Screen screen) {
        if (inventoryOverlay == null) {
            return null;
        }
        if (screen != inventoryOverlayOwner || Minecraft.getInstance().gui.screen() != inventoryOverlayOwner) {
            inventoryOverlay = null;
            inventoryOverlayOwner = null;
            return null;
        }
        inventoryOverlay.updateOverlaySize(screen.width, screen.height);
        return inventoryOverlay;
    }

    public static boolean hasActiveInventoryOverlay() {
        return inventoryOverlay != null && Minecraft.getInstance().gui.screen() == inventoryOverlayOwner;
    }

    public static void clearInventoryOverlay(WheelScreen overlay) {
        if (inventoryOverlay == overlay) {
            inventoryOverlay = null;
            inventoryOverlayOwner = null;
        }
    }

    public static void tickInventoryOverlay(Minecraft client) {
        if (inventoryOverlay == null) {
            return;
        }
        if (client.gui.screen() != inventoryOverlayOwner) {
            inventoryOverlay = null;
            inventoryOverlayOwner = null;
            return;
        }
        inventoryOverlay.tickOverlay();
    }

    public static void renderInventoryOverlay(Screen screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        WheelScreen overlay = getInventoryOverlay(screen);
        if (overlay != null) {
            overlay.renderOverlay(graphics, mouseX, mouseY);
        }
    }
}
