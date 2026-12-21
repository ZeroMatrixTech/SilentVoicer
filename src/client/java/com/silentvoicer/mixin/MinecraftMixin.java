package com.silentvoicer.mixin;

import com.silentvoicer.input.WheelController;
import com.silentvoicer.ui.WheelScreen;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "pauseIfInactive", at = @At("HEAD"), cancellable = true)
    private void silentvoicer$keepWheelOpenOnFocusLoss(CallbackInfo ci) {
        if (Minecraft.getInstance().gui.screen() instanceof WheelScreen
                || WheelController.hasActiveInventoryOverlay()) {
            ci.cancel();
        }
    }
}
