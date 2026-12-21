package com.silentvoicer.mixin;

import com.silentvoicer.SilentVoicerClient;
import com.silentvoicer.input.WheelController;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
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

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void silentvoicer$openWheelFromInventory(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        if (!((Object) this instanceof InventoryScreen)) {
            return;
        }
        if (event.button() != 1) {
            return;
        }
        if (!SilentVoicerClient.openWheelKey.isDown()) {
            return;
        }
        if (!this.menu.getCarried().isEmpty()) {
            return;
        }
        Slot hovered = this.silentvoicer$getHoveredSlot(event.x(), event.y());
        if (hovered == null || !hovered.hasItem()) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (WheelController.openFromInventory(client, (Screen) (Object) this)) {
            cir.setReturnValue(true);
        }
    }
}
