package com.silentvoicer.ui;

import com.silentvoicer.config.ConfigManager;
import com.silentvoicer.config.OpacityDraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.util.function.IntConsumer;

public final class SettingsScreen extends Screen {
    private final Screen parentScreen;
    private OpacityDraft sliders = new OpacityDraft();
    private boolean slidersDirty;
    private String statusMessage;
    private boolean statusMessageIsError;
    private int formTop;
    private int rowStep;

    public SettingsScreen(Screen parentScreen) {
        super(Component.translatable("screen.silentvoicer.settings"));
        this.parentScreen = parentScreen;
    }

    @Override
    protected void init() {
        int buttonWidth = 220;
        int x = this.width / 2 - buttonWidth / 2;
        this.rowStep = rowStep(this.height);
        this.formTop = contentTop(this.height);
        if (ConfigManager.hasLoadFailure() && this.formTop < 80) {
            this.formTop = Math.max(this.formTop, 34);
        }
        int top = this.formTop;
        this.addRenderableWidget(new PercentSlider(x, top, buttonWidth, 20,
                "screen.silentvoicer.world_backdrop_opacity",
                this.sliders.worldBackdropOpacity, value -> this.sliders.worldBackdropOpacity = value));
        this.addRenderableWidget(new PercentSlider(x, top + this.rowStep, buttonWidth, 20,
                "screen.silentvoicer.world_surface_opacity",
                this.sliders.worldSurfaceOpacity, value -> this.sliders.worldSurfaceOpacity = value));
        this.addRenderableWidget(new PercentSlider(x, top + this.rowStep * 2, buttonWidth, 20,
                "screen.silentvoicer.inventory_backdrop_opacity",
                this.sliders.inventoryBackdropOpacity, value -> this.sliders.inventoryBackdropOpacity = value));
        this.addRenderableWidget(new PercentSlider(x, top + this.rowStep * 3, buttonWidth, 20,
                "screen.silentvoicer.inventory_surface_opacity",
                this.sliders.inventorySurfaceOpacity, value -> this.sliders.inventorySurfaceOpacity = value));
        this.addRenderableWidget(Button.builder(this.cancelOnDamageLabel(), button -> {
            try {
                ConfigManager.setCancelOnDamage(!ConfigManager.get().cancelOnDamage);
                button.setMessage(this.cancelOnDamageLabel());
                this.statusMessage = null;
                this.statusMessageIsError = false;
            } catch (IOException e) {
                this.showSaveError(e);
            }
        }).bounds(x, top + this.rowStep * 4, buttonWidth, 20).build());
        this.addRenderableWidget(Button.builder(this.categoryTooltipsLabel(), button -> {
            try {
                ConfigManager.setShowCategoryTooltips(!ConfigManager.get().showCategoryTooltips);
                button.setMessage(this.categoryTooltipsLabel());
                this.statusMessage = null;
                this.statusMessageIsError = false;
            } catch (IOException e) {
                this.showSaveError(e);
            }
        }).bounds(x, top + this.rowStep * 5, buttonWidth, 20).build());
        int half = (buttonWidth - 4) / 2;
        this.addRenderableWidget(Button.builder(Component.translatable("screen.silentvoicer.manage_phrases"),
                button -> {
                    if (this.savePendingSliders()) {
                        this.minecraft.gui.setScreen(new PhraseManagerScreen(this));
                    }
                }).bounds(x, top + this.rowStep * 6, half, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.silentvoicer.reload_config"),
                        button -> this.requestReload()).bounds(x + half + 4, top + this.rowStep * 6, half, 20).build());
        this.addRenderableWidget(Button.builder(this.joinHintLabel(), button -> {
            try {
                ConfigManager.setShowJoinHint(!ConfigManager.get().showJoinHint);
                button.setMessage(this.joinHintLabel());
                this.statusMessage = null;
                this.statusMessageIsError = false;
            } catch (IOException e) {
                this.showSaveError(e);
            }
        }).bounds(x, top + this.rowStep * 7, buttonWidth, 20).build());
        int third = (buttonWidth - 8) / 3;
        this.addRenderableWidget(Button.builder(Component.translatable("screen.silentvoicer.key_bindings"),
                button -> this.minecraft.gui.setScreen(new KeyBindsScreen(this, this.minecraft.options)))
                .bounds(x, top + this.rowStep * 8, third, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.silentvoicer.guide"),
                button -> this.minecraft.gui.setScreen(new GuideScreen(this)))
                .bounds(x + third + 4, top + this.rowStep * 8, third, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> this.onClose())
                .bounds(x + 2 * (third + 4), top + this.rowStep * 8, buttonWidth - 2 * (third + 4), 20).build());
    }

    private Component cancelOnDamageLabel() {
        return Component.translatable("screen.silentvoicer.cancel_on_damage")
                .append(Component.literal(": "))
                .append(Component.translatable(ConfigManager.get().cancelOnDamage ? "options.on" : "options.off"));
    }

    private Component categoryTooltipsLabel() {
        return Component.translatable("screen.silentvoicer.category_tooltips")
                .append(Component.literal(": "))
                .append(Component.translatable(ConfigManager.get().showCategoryTooltips ? "options.on" : "options.off"));
    }

    private Component joinHintLabel() {
        return Component.translatable("screen.silentvoicer.show_join_hint")
                .append(Component.literal(": "))
                .append(Component.translatable(ConfigManager.get().showJoinHint ? "options.on" : "options.off"));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, this.width, this.height, 0xA0000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        if (!ConfigManager.hasLoadFailure() || this.formTop >= 80) {
            graphics.centeredText(this.font, this.title, this.width / 2, Math.min(20, this.formTop - 15), 0xFFFFFFFF);
        }
        this.drawLoadFailureWarning(graphics);
        FooterText.draw(graphics, this.font, Component.translatable("screen.silentvoicer.settings_hint").getString(),
                this.width / 2, this.height - 12, 0xFFA0A0A0);
        if (this.statusMessage != null) {
            FooterText.draw(graphics, this.font, this.shorten(this.statusMessage, this.width - 24),
                    this.width / 2, this.height - 24, this.statusMessageIsError ? 0xFFFF5555 : 0xFFA0FFA0);
        }
    }

    private void drawLoadFailureWarning(GuiGraphicsExtractor graphics) {
        if (!ConfigManager.hasLoadFailure()) {
            return;
        }
        boolean compact = this.formTop < 80;
        graphics.centeredText(this.font,
                this.shorten(Component.translatable(ConfigManager.hasReloadFailure()
                        ? "screen.silentvoicer.reload_failed.settings_line1"
                        : "screen.silentvoicer.load_failed.settings_line1").getString(), this.width - 24),
                this.width / 2, compact ? 2 : 38, 0xFFFF5555);
        graphics.centeredText(this.font,
                this.shorten(Component.translatable("screen.silentvoicer.load_failed.settings_line2").getString(), this.width - 24),
                this.width / 2, compact ? 12 : 52, 0xFFFFB0B0);
        graphics.centeredText(this.font,
                this.shorten(Component.translatable("screen.silentvoicer.load_failed.settings_line3").getString(), this.width - 24),
                this.width / 2, compact ? 22 : 66, 0xFFE0E0E0);
    }

    private void requestReload() {
        if (this.slidersDirty) {
            this.minecraft.gui.setScreen(new ConfirmScreen(confirmed -> {
                if (confirmed) {
                    this.reloadFromDisk();
                }
                this.minecraft.gui.setScreen(this);
            }, Component.translatable("screen.silentvoicer.reload_confirm_title"),
                    Component.translatable("screen.silentvoicer.reload_confirm_message"),
                    Component.translatable("screen.silentvoicer.reload_confirm_yes"),
                    Component.translatable("screen.silentvoicer.cancel")));
            return;
        }
        this.reloadFromDisk();
    }

    private void reloadFromDisk() {
        try {
            ConfigManager.reloadFromDisk();
            this.sliders = new OpacityDraft();
            this.slidersDirty = false;
            this.statusMessage = Component.translatable("screen.silentvoicer.reload_ok").getString();
            this.statusMessageIsError = false;
        } catch (IOException e) {
            this.statusMessage = Component.translatable("screen.silentvoicer.reload_failed",
                    String.valueOf(e.getMessage())).getString();
            this.statusMessageIsError = true;
        }
        this.rebuildWidgets();
    }

    private String shorten(String text, int maxWidth) {
        if (maxWidth <= 0 || this.font.width(text) <= maxWidth) {
            return text;
        }
        return this.font.plainSubstrByWidth(text, Math.max(0, maxWidth - 9)) + "...";
    }

    private boolean savePendingSliders() {
        if (!this.slidersDirty) {
            return true;
        }
        try {
            this.sliders.save();
            this.slidersDirty = false;
            this.statusMessage = null;
            this.statusMessageIsError = false;
            return true;
        } catch (IOException e) {
            this.showSaveError(e);
            return false;
        }
    }

    private void showSaveError(IOException e) {
        this.statusMessage = Component.translatable("screen.silentvoicer.save_failed",
                String.valueOf(e.getMessage())).getString();
        this.statusMessageIsError = true;
    }

    @Override
    public void onClose() {
        if (!this.savePendingSliders()) {
            return;
        }
        this.minecraft.gui.setScreen(this.parentScreen);
    }

    private final class PercentSlider extends AbstractSliderButton {
        private final String translationKey;
        private final IntConsumer setter;

        private PercentSlider(int x, int y, int width, int height, String translationKey,
                              int initialValue, IntConsumer setter) {
            super(x, y, width, height, Component.empty(), initialValue / 100.0);
            this.translationKey = translationKey;
            this.setter = setter;
            this.updateMessage();
        }

        @Override
        protected void updateMessage() {
            if (this.translationKey == null) {
                return;
            }
            int percent = (int) Math.round(this.value * 100.0);
            this.setMessage(Component.translatable(this.translationKey, percent));
        }

        @Override
        protected void applyValue() {
            if (this.setter == null) {
                return;
            }
            this.setter.accept((int) Math.round(this.value * 100.0));
            SettingsScreen.this.slidersDirty = true;
        }
    }
    static int rowStep(int height) {
        return Math.max(20, Math.min(24, (height - 96) / 8));
    }

    static int contentTop(int height) {
        return Math.max(30, height / 2 - 108);
    }

}
