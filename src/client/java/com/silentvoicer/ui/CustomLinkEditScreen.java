package com.silentvoicer.ui;

import com.silentvoicer.chat.CustomShareLinks;
import com.silentvoicer.config.CustomAction;
import com.silentvoicer.config.PhraseCategory;
import com.silentvoicer.config.WheelContext;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/** Draft editor for one named custom action. Save returns to the custom-link list. */
public final class CustomLinkEditScreen extends Screen {
    private static final Pattern ID_PATTERN = Pattern.compile("[a-z0-9_]{1,32}");
    private static final int TEXT_WHITE = 0xFFFFFFFF;
    private static final int TEXT_DIM = 0xFFB0B0B0;
    private static final int TEXT_ERROR = 0xFFFF5555;

    private final CustomLinkListScreen parent;
    private final String originalId;
    private EditBox idBox;
    private EditBox nameBox;
    private EditBox textBox;
    private EditBox hoverBox;
    private int formTop;
    private int fieldLeft;
    private int fieldWidth;
    private String errorMessage;

    CustomLinkEditScreen(CustomLinkListScreen parent, String originalId) {
        super(Component.translatable(originalId == null
                ? "screen.silentvoicer.custom_link_edit.title_new"
                : "screen.silentvoicer.custom_link_edit.title_edit"));
        this.parent = parent;
        this.originalId = originalId;
    }

    @Override
    protected void init() {
        super.init();
        this.fieldWidth = Math.min(420, this.width - 40);
        this.fieldLeft = (this.width - this.fieldWidth) / 2;
        this.formTop = Math.max(2, Math.min(this.height / 2 - 110, this.height - 244));
        CustomAction original = this.originalId == null ? null : this.parent.customs().get(this.originalId);
        String idValue = this.idBox != null ? this.idBox.getValue()
                : (this.originalId != null ? this.originalId : this.parent.suggestNewId());
        String nameValue = this.nameBox != null ? this.nameBox.getValue() : (original != null ? original.name() : "");
        String textValue = this.textBox != null ? this.textBox.getValue() : (original != null ? original.text() : "");
        String hoverValue = this.hoverBox != null ? this.hoverBox.getValue()
                : (original != null && original.hover() != null ? original.hover() : "");

        this.idBox = this.addRenderableWidget(new EditBox(this.font, this.fieldLeft, this.formTop + 12,
                this.fieldWidth, 20, Component.translatable("screen.silentvoicer.custom_link_edit.id")));
        this.idBox.setMaxLength(32);
        this.idBox.setValue(idValue);
        this.nameBox = this.addRenderableWidget(new EditBox(this.font, this.fieldLeft, this.formTop + 54,
                this.fieldWidth, 20, Component.translatable("screen.silentvoicer.custom_link_edit.name")));
        this.nameBox.setMaxLength(CustomShareLinks.MAX_NAME_LENGTH);
        this.nameBox.setValue(nameValue);
        this.textBox = this.addRenderableWidget(new EditBox(this.font, this.fieldLeft, this.formTop + 96,
                this.fieldWidth, 20, Component.translatable("screen.silentvoicer.custom_link_edit.text")));
        this.textBox.setMaxLength(CustomShareLinks.MAX_TEXT_LENGTH);
        this.textBox.setValue(textValue);
        this.hoverBox = this.addRenderableWidget(new EditBox(this.font, this.fieldLeft, this.formTop + 138,
                this.fieldWidth, 20, Component.translatable("screen.silentvoicer.custom_link_edit.hover")));
        this.hoverBox.setMaxLength(CustomShareLinks.MAX_HOVER_LENGTH);
        this.hoverBox.setValue(hoverValue);

        int buttonWidth = 120;
        int gap = 8;
        int buttonX = this.width / 2 - (buttonWidth * 2 + gap) / 2;
        this.addRenderableWidget(Button.builder(Component.translatable("screen.silentvoicer.phrase_edit.save"),
                button -> this.save()).bounds(buttonX, this.formTop + 180, buttonWidth, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.silentvoicer.cancel"),
                button -> this.onClose()).bounds(buttonX + buttonWidth + gap, this.formTop + 180,
                buttonWidth, 20).build());
    }

    @Override
    protected void setInitialFocus() {
        this.setInitialFocus(this.idBox);
    }

    private void save() {
        String id = this.idBox.getValue().trim();
        if (id.isEmpty()) {
            this.errorMessage = Component.translatable("screen.silentvoicer.custom_link_edit.error.id_empty").getString();
            return;
        }
        if (!ID_PATTERN.matcher(id).matches()) {
            this.errorMessage = Component.translatable("screen.silentvoicer.custom_link_edit.error.id_format").getString();
            return;
        }
        if ((this.originalId == null || !id.equals(this.originalId))
                && this.parent.customs().containsKey(id)) {
            this.errorMessage = Component.translatable("screen.silentvoicer.custom_link_edit.error.id_duplicate").getString();
            return;
        }
        String name = this.nameBox.getValue().trim();
        String text = this.textBox.getValue();
        String hoverText = this.hoverBox.getValue().trim();
        if (name.isEmpty()) {
            this.errorMessage = Component.translatable("screen.silentvoicer.custom_link_edit.error.name").getString();
            return;
        }
        if (text.isBlank()) {
            this.errorMessage = Component.translatable("screen.silentvoicer.custom_link_edit.error.text").getString();
            return;
        }
        if (name.length() > CustomShareLinks.MAX_NAME_LENGTH) {
            this.errorMessage = Component.translatable("screen.silentvoicer.custom_link_edit.error.name_long",
                    CustomShareLinks.MAX_NAME_LENGTH).getString();
            return;
        }
        if (text.length() > CustomShareLinks.MAX_TEXT_LENGTH) {
            this.errorMessage = Component.translatable("screen.silentvoicer.custom_link_edit.error.text_long",
                    CustomShareLinks.MAX_TEXT_LENGTH).getString();
            return;
        }
        if (hoverText.length() > CustomShareLinks.MAX_HOVER_LENGTH) {
            this.errorMessage = Component.translatable("screen.silentvoicer.custom_link_edit.error.hover_long",
                    CustomShareLinks.MAX_HOVER_LENGTH).getString();
            return;
        }
        if (containsCustomPlaceholder(name) || containsCustomPlaceholder(text)
                || containsCustomPlaceholder(hoverText)) {
            this.errorMessage = Component.translatable("screen.silentvoicer.custom_link_edit.error.nested").getString();
            return;
        }
        if (this.parent.parent().wheelContext() == WheelContext.WORLD
                && (containsVariable(name, "{item.") || containsVariable(text, "{item.")
                || containsVariable(hoverText, "{item."))) {
            this.errorMessage = Component.translatable("screen.silentvoicer.custom_link_edit.error.item_world").getString();
            return;
        }
        if (this.parent.parent().categoryForCustomValidation() == PhraseCategory.ALWAYS
                && (containsVariable(name, "{target.") || containsVariable(text, "{target.")
                || containsVariable(hoverText, "{target."))) {
            this.errorMessage = Component.translatable("screen.silentvoicer.custom_link_edit.error.target_always").getString();
            return;
        }
        CustomAction action = new CustomAction(name, text, hoverText.isEmpty() ? null : hoverText);
        PhraseEditScreen editor = this.parent.parent();
        if (action.usesRecipeVariables() && editor.categoryForCustomValidation() != PhraseCategory.RECIPE
                && (editor.templateReferencesCustomId(id)
                || (this.originalId != null && editor.templateReferencesCustomId(this.originalId)))) {
            this.errorMessage = Component.translatable("screen.silentvoicer.phrase_edit.error.recipe").getString();
            return;
        }
        LinkedHashMap<String, CustomAction> customs = this.parent.customs();
        if (this.originalId != null && !this.originalId.equals(id)) {
            LinkedHashMap<String, CustomAction> renamed = new LinkedHashMap<>();
            for (Map.Entry<String, CustomAction> entry : customs.entrySet()) {
                if (entry.getKey().equals(this.originalId)) {
                    renamed.put(id, action);
                } else {
                    renamed.put(entry.getKey(), entry.getValue());
                }
            }
            customs.clear();
            customs.putAll(renamed);
            this.parent.parent().replaceCustomPlaceholderId(this.originalId, id);
        } else {
            customs.put(id, action);
        }
        this.minecraft.gui.setScreen(this.parent);
    }

    private static boolean containsCustomPlaceholder(String value) {
        return value.contains("{player.custom.") || value.contains("{player.custom}")
                || value.contains("{target.custom.") || value.contains("{target.custom}")
                || value.contains("{item.custom.") || value.contains("{item.custom}");
    }

    private static boolean containsVariable(String value, String prefix) {
        return value != null && value.contains(prefix);
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parent);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, this.width, this.height, 0xA0000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        if (this.formTop >= 20) {
            graphics.centeredText(this.font, this.title, this.width / 2, 14, TEXT_WHITE);
        }
        this.drawLabel(graphics, "screen.silentvoicer.custom_link_edit.id", this.formTop);
        this.drawLabel(graphics, "screen.silentvoicer.custom_link_edit.name", this.formTop + 42);
        this.drawLabel(graphics, "screen.silentvoicer.custom_link_edit.text", this.formTop + 84);
        this.drawLabel(graphics, "screen.silentvoicer.custom_link_edit.hover", this.formTop + 126);
        if (this.errorMessage != null) {
            graphics.centeredText(this.font, this.shorten(this.errorMessage, this.width - 24),
                    this.width / 2, this.height - 24, TEXT_ERROR);
        } else {
            graphics.centeredText(this.font,
                    Component.translatable("screen.silentvoicer.custom_link_edit.hint").getString(),
                    this.width / 2, this.height - 16, TEXT_DIM);
        }
    }

    private void drawLabel(GuiGraphicsExtractor graphics, String translationKey, int y) {
        graphics.text(this.font, Component.translatable(translationKey).getString(), this.fieldLeft, y, TEXT_WHITE);
    }

    private String shorten(String text, int maxWidth) {
        if (maxWidth <= 0 || this.font.width(text) <= maxWidth) {
            return text;
        }
        return this.font.plainSubstrByWidth(text, Math.max(0, maxWidth - 9)) + "...";
    }
}
