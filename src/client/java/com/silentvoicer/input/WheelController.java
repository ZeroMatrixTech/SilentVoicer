package com.silentvoicer.input;

import com.silentvoicer.config.ConfigManager;
import com.silentvoicer.config.Phrase;
import com.silentvoicer.config.WheelContext;
import com.silentvoicer.template.TemplateVariables;
import com.silentvoicer.ui.WheelScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.inventory.Slot;

import java.util.List;

public final class WheelController {
    private static WheelScreen inventoryOverlay;
    private static Screen inventoryOverlayOwner;
    private static Screen suppressedReleaseScreen;

    private WheelController() {
    }

    public static boolean openFromWorld(Minecraft client) {
        if (client.player == null || client.level == null) {
            return false;
        }
        HitResult hit = client.hitResult;
        boolean blockTarget = hit != null && hit.getType() == HitResult.Type.BLOCK && hit instanceof BlockHitResult;
        boolean entityTarget = hit != null && hit.getType() == HitResult.Type.ENTITY && hit instanceof EntityHitResult;
        // An Alt+right-click with nothing under the crosshair still opens the wheel, but only
        // phrases whose category is available without a target are shown.
        HitResult target = blockTarget || entityTarget ? hit : null;
        TemplateVariables variables = TemplateVariables.capture(client.player, target);
        List<Phrase> phrases = filterPhrases(ConfigManager.get().phrases(WheelContext.WORLD), blockTarget, entityTarget);
        client.gui.setScreen(new WheelScreen(null, WheelContext.WORLD, phrases, variables));
        return true;
    }

    /**
     * Opens the inventory wheel as an overlay instead of replacing InventoryScreen.
     * Keeping the inventory screen active prevents its container from being closed
     * and leaves the inventory visibly behind the wheel.
     */
    public static boolean openFromInventory(Minecraft client, Screen parentScreen, Slot hoveredSlot) {
        if (client.player == null || client.level == null || inventoryOverlay != null) {
            return false;
        }
        if (!isSupportedInventoryScreen(parentScreen)) {
            return false;
        }
        if (hoveredSlot == null || !hoveredSlot.hasItem()) {
            return false;
        }
        suppressedReleaseScreen = null;
        TemplateVariables variables = TemplateVariables.capture(client.player, null, hoveredSlot.getItem());
        List<Phrase> phrases = filterInventoryPhrases(ConfigManager.get().phrases(WheelContext.INVENTORY), true, false);
        WheelScreen overlay = new WheelScreen(null, WheelContext.INVENTORY, phrases, variables, true);
        overlay.startOverlay(parentScreen.width, parentScreen.height);
        inventoryOverlay = overlay;
        inventoryOverlayOwner = parentScreen;
        return true;
    }

    /** Opens a phrase wheel over the inventory after a recipe snapshot has been captured. */
    public static boolean openRecipeWheel(Minecraft client, Screen inventoryScreen, TemplateVariables variables) {
        if (client.player == null || client.level == null || inventoryOverlay != null) {
            return false;
        }
        List<Phrase> phrases = filterInventoryPhrases(ConfigManager.get().phrases(WheelContext.INVENTORY), false, true);
        WheelScreen overlay = new WheelScreen(inventoryScreen, WheelContext.INVENTORY, phrases, variables, true);
        overlay.startOverlay(inventoryScreen.width, inventoryScreen.height);
        inventoryOverlay = overlay;
        inventoryOverlayOwner = inventoryScreen;
        suppressedReleaseScreen = null;
        client.gui.setScreen(inventoryScreen);
        return true;
    }

    /** Uses the phrase's explicit category to decide whether it belongs in the current situation. */
    static List<Phrase> filterPhrases(List<Phrase> source, boolean blockTarget, boolean entityTarget) {
        return source.stream()
                .filter(phrase -> phrase.category().isAvailable(blockTarget, entityTarget))
                .toList();
    }

    /** Inventory-wheel filter: item and recipe modes are distinct snapshots. */
    static List<Phrase> filterInventoryPhrases(List<Phrase> source, boolean hasItem, boolean hasRecipe) {
        return source.stream()
                .filter(phrase -> phrase.category().isAvailableInInventory(hasItem, hasRecipe))
                .toList();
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
            suppressedReleaseScreen = null;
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
        suppressedReleaseScreen = null;
    }

    /** A new click starts a new physical click cycle; a previous unconsumed release is stale. */
    public static void onInventoryClickStart(Screen screen) {
        if (suppressedReleaseScreen != null) {
            suppressedReleaseScreen = null;
        }
    }

    /** A click closed the overlay; do not let that same click's release reach the inventory. */
    public static void afterOverlayClick(Screen screen) {
        if (inventoryOverlay == null) {
            suppressedReleaseScreen = screen;
        }
    }

    public static boolean isReleaseSuppressed(Screen screen) {
        return suppressedReleaseScreen == screen;
    }

    public static boolean consumeSuppressedRelease(Screen screen) {
        if (suppressedReleaseScreen != screen) {
            return false;
        }
        suppressedReleaseScreen = null;
        return true;
    }

    public static void tickInventoryOverlay(Minecraft client) {
        if (suppressedReleaseScreen != null && client.gui.screen() != suppressedReleaseScreen) {
            suppressedReleaseScreen = null;
        }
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

}
