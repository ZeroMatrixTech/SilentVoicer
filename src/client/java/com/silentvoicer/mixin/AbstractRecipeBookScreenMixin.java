package com.silentvoicer.mixin;

import com.silentvoicer.SilentVoicerClient;
import com.silentvoicer.input.WheelController;
import com.silentvoicer.ui.WheelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Takes input before the recipe book can consume it while the inventory wheel overlay is open. */
@Mixin(AbstractRecipeBookScreen.class)
public abstract class AbstractRecipeBookScreenMixin {
    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void silentvoicer$interceptOverlayClick(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        WheelScreen overlay = WheelController.getInventoryOverlay((Screen) (Object) this);
        if (overlay != null) {
            overlay.mouseClicked(event, doubleClick);
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void silentvoicer$interceptOverlayKeyPress(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        Screen screen = (Screen) (Object) this;
        WheelScreen overlay = WheelController.getInventoryOverlay(screen);
        if (overlay != null) {
            overlay.keyPressed(event);
            cir.setReturnValue(true);
            return;
        }
        if (SilentVoicerClient.tryOpenSettingsFromInventory(screen, event)) {
            cir.setReturnValue(true);
        }
    }
}
