package com.silentvoicer.mixin;

import com.silentvoicer.SilentVoicerClient;
import com.silentvoicer.compat.jei.JeiRecipeLookup;
import com.silentvoicer.input.WheelController;
import com.silentvoicer.recipe.RecipeSearchScreen;
import com.silentvoicer.ui.WheelScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {
    @Shadow
    @Final
    protected AbstractContainerMenu menu;

    @Invoker("getHoveredSlot")
    protected abstract Slot silentvoicer$getHoveredSlot(double x, double y);

    private WheelScreen silentvoicer$overlay() {
        return WheelController.getInventoryOverlay((Screen) (Object) this);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void silentvoicer$mouseClicked(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        WheelController.onInventoryClickStart((Screen) (Object) this);
        WheelScreen overlay = this.silentvoicer$overlay();
        if (overlay != null) {
            overlay.mouseClicked(event, doubleClick);
            WheelController.afterOverlayClick((Screen) (Object) this);
            cir.setReturnValue(true);
            return;
        }
        if (!WheelController.isSupportedInventoryScreen((Screen) (Object) this)) {
            return;
        }
        if (event.button() != 1) {
            return;
        }
        if (!SilentVoicerClient.isWheelHotkeyHeld()) {
            return;
        }
        if (!this.menu.getCarried().isEmpty()) {
            return;
        }
        Slot hovered = this.silentvoicer$getHoveredSlot(event.x(), event.y());
        if (hovered == null) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (!hovered.hasItem()) {
            client.gui.setScreen(new RecipeSearchScreen((Screen) (Object) this));
            cir.setReturnValue(true);
            return;
        }
        if (WheelController.openFromInventory(client, (Screen) (Object) this, hovered)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
    private void silentvoicer$mouseReleased(MouseButtonEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (this.silentvoicer$overlay() != null
                || WheelController.consumeSuppressedRelease((Screen) (Object) this)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
    private void silentvoicer$mouseDragged(MouseButtonEvent event, double dragX, double dragY, CallbackInfoReturnable<Boolean> cir) {
        if (this.silentvoicer$overlay() != null
                || WheelController.isReleaseSuppressed((Screen) (Object) this)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
    private void silentvoicer$mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY, CallbackInfoReturnable<Boolean> cir) {
        WheelScreen overlay = this.silentvoicer$overlay();
        if (overlay != null) {
            overlay.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void silentvoicer$keyPressed(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        WheelScreen overlay = this.silentvoicer$overlay();
        if (overlay != null) {
            overlay.keyPressed(event);
            cir.setReturnValue(true);
            return;
        }
        // Run after the inventory's own recipe book / creative search handling.
        // Never reinterpret clicks on JEI entries as clicks on actual inventory slots.
        var key = SilentVoicerClient.jeiRecipeKey;
        if (key == null || key.isUnbound() || !key.matches(event)) {
            return;
        }
        Screen screen = (Screen) (Object) this;
        Minecraft client = Minecraft.getInstance();
        if (!WheelController.isSupportedInventoryScreen(screen) || client.gui.screen() != screen
                || client.player == null || client.level == null || !this.menu.getCarried().isEmpty()
                || screen.getFocused() instanceof EditBox) {
            return;
        }
        double x = client.mouseHandler.getScaledXPos(client.getWindow());
        double y = client.mouseHandler.getScaledYPos(client.getWindow());
        if (this.silentvoicer$getHoveredSlot(x, y) != null) {
            return;
        }
        var result = JeiRecipeLookup.hoveredItemId();
        if (result.isPresent()) {
            client.gui.setScreen(new RecipeSearchScreen(screen, result.get()));
            cir.setReturnValue(true);
        }
    }
}
