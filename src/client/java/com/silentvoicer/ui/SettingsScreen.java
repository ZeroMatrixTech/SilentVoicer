package com.silentvoicer.ui;

import com.silentvoicer.config.ConfigManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class SettingsScreen extends Screen {
    private final Screen parentScreen;
    private boolean opacityDirty;

    public SettingsScreen(Screen parentScreen) {
        super(Component.translatable("screen.silentvoicer.settings"));
        this.parentScreen = parentScreen;
    }

    @Override
    protected void init() {
        int buttonWidth = 220;
        int x = this.width / 2 - buttonWidth / 2;
        this.addRenderableWidget(new OpacitySlider(x, this.height / 2 - 48, buttonWidth, 20));
        this.addRenderableWidget(Button.builder(this.cancelOnDamageLabel(), button -> {
            ConfigManager.setCancelOnDamage(!ConfigManager.get().cancelOnDamage);
            button.setMessage(this.cancelOnDamageLabel());
        }).bounds(x, this.height / 2 - 12, buttonWidth, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> this.onClose())
                .bounds(x, this.height / 2 + 16, buttonWidth, 20).build());
    }

    private Component cancelOnDamageLabel() {
        return Component.translatable("screen.silentvoicer.cancel_on_damage")
                .append(Component.literal(": "))
                .append(Component.translatable(ConfigManager.get().cancelOnDamage ? "options.on" : "options.off"));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, this.width, this.height, 0xA0000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.centeredText(this.font, this.title, this.width / 2, 20, 0xFFFFFFFF);
        graphics.centeredText(this.font, Component.translatable("screen.silentvoicer.settings_hint").getString(),
                this.width / 2, this.height - 30, 0xFFA0A0A0);
    }

    @Override
    public void onClose() {
        if (this.opacityDirty) {
            ConfigManager.save();
            this.opacityDirty = false;
        }
        this.minecraft.gui.setScreen(this.parentScreen);
    }

    private final class OpacitySlider extends AbstractSliderButton {
        private OpacitySlider(int x, int y, int width, int height) {
            super(x, y, width, height, Component.empty(), ConfigManager.get().wheelBackgroundOpacity / 100.0);
            this.updateMessage();
        }

        @Override
        protected void updateMessage() {
            int percent = (int) Math.round(this.value * 100.0);
            this.setMessage(Component.translatable("screen.silentvoicer.wheel_background_opacity", percent));
        }

        @Override
        protected void applyValue() {
            int percent = (int) Math.round(this.value * 100.0);
            if (percent != ConfigManager.get().wheelBackgroundOpacity) {
                ConfigManager.setWheelBackgroundOpacity(percent);
                SettingsScreen.this.opacityDirty = true;
            }
        }
    }
}
