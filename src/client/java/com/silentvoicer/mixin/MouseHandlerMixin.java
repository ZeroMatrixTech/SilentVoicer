package com.silentvoicer.mixin;

import com.silentvoicer.SilentVoicerClient;
import com.silentvoicer.input.WheelController;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void silentvoicer$openWheelFromWorld(long handle, MouseButtonInfo buttonInfo, int action, CallbackInfo ci) {
        if (action != 1 || buttonInfo.button() != 3) {
            return;
        }
        if (handle != this.minecraft.getWindow().handle()) {
            return;
        }
        if (this.minecraft.gui.screen() != null || this.minecraft.gui.overlay() != null) {
            return;
        }
        if (!SilentVoicerClient.openWheelKey.isDown()) {
            return;
        }
        if (WheelController.openFromWorld(this.minecraft)) {
            ci.cancel();
        }
    }
}
