package com.silentvoicer.mixin;

import com.silentvoicer.input.WheelController;
import com.silentvoicer.ui.WheelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Routes input to the inventory wheel overlay before the creative inventory can consume it. */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeModeInventoryScreenMixin {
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
        }
    }

    @Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
    private void silentvoicer$mouseReleased(MouseButtonEvent event, CallbackInfoReturnable<Boolean> cir) {
        WheelScreen overlay = this.silentvoicer$overlay();
        if (overlay != null) {
            overlay.mouseReleased(event);
            cir.setReturnValue(true);
        } else if (WheelController.consumeSuppressedRelease((Screen) (Object) this)) {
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
        }
    }

    @Inject(method = "keyReleased", at = @At("HEAD"), cancellable = true)
    private void silentvoicer$keyReleased(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (this.silentvoicer$overlay() != null) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "charTyped", at = @At("HEAD"), cancellable = true)
    private void silentvoicer$charTyped(CharacterEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (this.silentvoicer$overlay() != null) {
            cir.setReturnValue(true);
        }
    }
}
