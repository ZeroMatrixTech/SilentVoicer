package com.silentvoicer.mixin;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import com.silentvoicer.input.WheelController;
import com.silentvoicer.ui.WheelScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Renders the inventory wheel as the only pointer-owning layer above the inventory. */
@Mixin(Screen.class)
public abstract class ScreenMixin {
    private static final int OFF_POINTER = -10000;

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"), cancellable = true)
    private void silentvoicer$renderInventoryWheelOverlay(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                                           float delta, CallbackInfo ci) {
        Screen screen = (Screen) (Object) this;
        WheelScreen overlay = WheelController.getInventoryOverlay(screen);
        if (overlay == null) {
            return;
        }
        // Draw the inventory, but with the pointer far away so no widget hover, tooltip, or cursor request fires.
        graphics.nextStratum();
        screen.extractBackground(graphics, mouseX, mouseY, delta);
        graphics.nextStratum();
        screen.extractRenderState(graphics, OFF_POINTER, OFF_POINTER, delta);
        graphics.extractDeferredElements(OFF_POINTER, OFF_POINTER, delta);
        graphics.requestCursor(CursorTypes.ARROW);
        overlay.renderOverlay(graphics, mouseX, mouseY);
        ci.cancel();
    }
}
