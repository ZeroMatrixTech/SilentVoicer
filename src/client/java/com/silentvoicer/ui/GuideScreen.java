package com.silentvoicer.ui;

import com.silentvoicer.SilentVoicerClient;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

/** A player-opened reference. Going back keeps the settings screen and its pending sliders. */
final class GuideScreen extends Screen {
    private static final String PREFIX = "screen.silentvoicer.guide.";
    private static final URI GITHUB_GUIDE = URI.create("https://github.com/ZeroMatrixTech/SilentVoicer/blob/main/README.md");
    private final Screen parent;
    private final List<List<FormattedCharSequence>> paragraphs = new ArrayList<>();
    private enum Page {
        CONTROLS("controls"), EXAMPLES("examples"), MODS("mods");

        final String key;

        Page(String key) {
            this.key = key;
        }
    }

    private final boolean jade = FabricLoader.getInstance().isModLoaded("jade");
    private Page page = Page.CONTROLS;
    private int left;
    private int top;
    private int lineStep;

    GuideScreen(Screen parent) {
        super(Component.translatable("screen.silentvoicer.guide"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int textWidth = Math.min(360, this.width - 32);
        this.left = (this.width - textWidth) / 2;
        this.paragraphs.clear();
        if (this.page == Page.MODS) {
            if (SilentVoicerClient.jeiRecipeKey != null) {
                addBinding(textWidth, "jei", SilentVoicerClient.jeiRecipeKey);
                addText(textWidth, "jei_scope");
            }
            if (this.jade) {
                addText(textWidth, "jade");
            }
        } else if (this.page == Page.EXAMPLES) {
            addText(textWidth, "edit");
            addText(textWidth, "target");
            addText(textWidth, "item");
            addText(textWidth, "recipe");
            addText(textWidth, "links");
        } else {
            addBinding(textWidth, "world", SilentVoicerClient.openWheelKey);
            addBinding(textWidth, "direct", SilentVoicerClient.worldWheelKey);
            addText(textWidth, "inventory");
            addText(textWidth, "choose");
            addText(textWidth, "server");
        }
        int lines = this.paragraphs.stream().mapToInt(List::size).sum();
        this.lineStep = Math.min(13, (this.height - 84) / lines);
        this.top = (this.height - lines * this.lineStep - 24) / 2;
        int y = Math.min(this.height - 30, this.top + lines * this.lineStep + 38);
        Page next = switch (this.page) {
            case CONTROLS -> Page.EXAMPLES;
            case EXAMPLES -> this.jade || SilentVoicerClient.jeiRecipeKey != null ? Page.MODS : Page.CONTROLS;
            case MODS -> Page.CONTROLS;
        };
        int gap = 4;
        int buttonWidth = Math.max(1, Math.min(120, (this.width - 24 - gap * 2) / 3));
        int startX = (this.width - (buttonWidth * 3 + gap * 2)) / 2;
        this.addRenderableWidget(Button.builder(Component.translatable(PREFIX + next.key),
                button -> {
                    this.page = next;
                    this.rebuildWidgets();
                }).bounds(startX, y, buttonWidth, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable(PREFIX + "github"),
                ConfirmLinkScreen.confirmLink(this, GITHUB_GUIDE)).bounds(startX + buttonWidth + gap, y, buttonWidth, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.back"), button -> this.onClose())
                .bounds(startX + (buttonWidth + gap) * 2, y, buttonWidth, 20).build());
    }

    private void addBinding(int width, String key, KeyMapping mapping) {
        if (mapping.isUnbound()) {
            addText(width, key + "_unbound");
        } else {
            addText(width, key, mapping.getTranslatedKeyMessage());
        }
    }

    private void addText(int width, String key, Object... args) {
        this.paragraphs.add(this.font.split(Component.translatable(PREFIX + key, args), width));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.centeredText(this.font, Component.translatable(PREFIX + this.page.key),
                this.width / 2, this.top - 20, 0xFFFFDD77);
        int y = this.top;
        for (var paragraph : this.paragraphs) {
            for (var line : paragraph) {
                graphics.text(this.font, line, this.left, y, 0xFFFFFFFF);
                y += this.lineStep;
            }
            y += 6;
        }
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parent);
    }
}
