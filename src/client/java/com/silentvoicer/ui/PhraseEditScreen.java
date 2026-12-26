package com.silentvoicer.ui;

import com.silentvoicer.config.ConfigManager;
import com.silentvoicer.config.Phrase;
import com.silentvoicer.config.PhraseCategory;
import com.silentvoicer.config.WheelContext;
import com.silentvoicer.config.CustomAction;
import com.silentvoicer.chat.ChatLinkContext;
import com.silentvoicer.chat.ChatLinkRegistry;
import com.silentvoicer.template.ChatMessage;
import com.silentvoicer.template.ColorCodes;
import com.silentvoicer.template.PhrasePreview;
import com.silentvoicer.template.PhraseRenderer;
import com.silentvoicer.template.TemplatePlaceholders;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/** Draft editor for one phrase; only Save writes to the live config. */
public final class PhraseEditScreen extends Screen {
    private static final int TEXT_WHITE = 0xFFFFFFFF;
    private static final int TEXT_DIM = 0xFFB0B0B0;
    private static final int TEXT_ERROR = 0xFFFF5555;
    private static final int TEXT_WARNING = 0xFFFFC857;

    private final PhraseManagerScreen parent;
    private final int index;
    private final Phrase original;
    private PhraseCategory category;
    private String lastSample;
    private ChatMessage sampleMessage;
    private final LinkedHashMap<String, CustomAction> customsDraft;
    private EditBox nameBox;
    private EditBox templateBox;
    private EditBox iconBox;
    private int formTop;
    private int fieldLeft;
    private int fieldWidth;
    private String errorMessage;
    private int pendingTemplateCursor = -1;
    private Map<String, String> previewVariables = Map.of();

    public PhraseEditScreen(PhraseManagerScreen parent, int index, Phrase original) {
        super(Component.translatable(index < 0
                ? "screen.silentvoicer.phrase_edit.title_new"
                : "screen.silentvoicer.phrase_edit.title_edit"));
        this.parent = parent;
        this.index = index;
        this.original = original;
        this.category = original != null ? original.category() : PhraseCategory.ALWAYS;
        if (original == null && this.wheelContext() == WheelContext.INVENTORY) {
            this.category = PhraseCategory.ALWAYS;
        }
        this.customsDraft = original != null
                ? new LinkedHashMap<>(original.customs())
                : new LinkedHashMap<>();
    }

    @Override
    protected void init() {
        super.init();
        this.previewVariables = PhrasePreview.variables(this.minecraft);
        this.fieldWidth = Math.min(420, this.width - 40);
        this.fieldLeft = (this.width - this.fieldWidth) / 2;
        this.formTop = Math.max(2, Math.min(this.height / 2 - 120, this.height - 244));
        String nameValue = this.nameBox != null ? this.nameBox.getValue()
                : (this.original != null ? this.original.displayName() : "");
        String templateValue = this.templateBox != null ? this.templateBox.getValue()
                : (this.original != null ? this.original.template() : "");
        String iconValue = this.iconBox != null ? this.iconBox.getValue()
                : (this.original != null ? this.original.icon() : "minecraft:paper");

        this.nameBox = this.addRenderableWidget(new EditBox(this.font, this.fieldLeft, this.formTop + 12,
                this.fieldWidth, 20, Component.translatable("screen.silentvoicer.phrase_edit.name")));
        this.nameBox.setMaxLength(128);
        this.nameBox.setValue(nameValue);

        this.templateBox = this.addRenderableWidget(new EditBox(this.font, this.fieldLeft, this.formTop + 54,
                this.fieldWidth, 20, Component.translatable("screen.silentvoicer.phrase_edit.template")));
        this.templateBox.setMaxLength(4096);
        this.templateBox.setValue(templateValue);

        this.iconBox = this.addRenderableWidget(new EditBox(this.font, this.fieldLeft, this.formTop + 96,
                this.fieldWidth, 20, Component.translatable("screen.silentvoicer.phrase_edit.icon")));
        this.iconBox.setMaxLength(128);
        this.iconBox.setValue(iconValue);

        int categoryWidth = (this.fieldWidth - 6) / 2;
        this.addRenderableWidget(Button.builder(this.categoryLabel(), button -> {
            this.category = nextCategory(this.category);
            button.setMessage(this.categoryLabel());
        }).bounds(this.fieldLeft, this.formTop + 138, categoryWidth, 20).build());
        this.addRenderableWidget(Button.builder(
                Component.translatable("screen.silentvoicer.phrase_edit.custom_links", this.customsDraft.size()),
                button -> this.minecraft.gui.setScreen(new CustomLinkListScreen(this, this.customsDraft)))
                .bounds(this.fieldLeft + categoryWidth + 6, this.formTop + 138,
                        this.fieldWidth - categoryWidth - 6, 20).build());

        int buttonWidth = 120;
        int gap = 8;
        int buttonX = this.width / 2 - (buttonWidth * 2 + gap) / 2;
        this.addRenderableWidget(Button.builder(Component.translatable("screen.silentvoicer.phrase_edit.save"),
                button -> this.save()).bounds(buttonX, this.formTop + 192, buttonWidth, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.silentvoicer.cancel"),
                button -> this.onClose()).bounds(buttonX + buttonWidth + gap, this.formTop + 192,
                buttonWidth, 20).build());
        if (this.pendingTemplateCursor >= 0) {
            this.templateBox.setCursorPosition(Math.min(this.pendingTemplateCursor, templateValue.length()));
            this.pendingTemplateCursor = -1;
            this.setInitialFocus(this.templateBox);
        } else {
            this.setInitialFocus(this.nameBox);
        }
    }


    LinkedHashMap<String, CustomAction> customsDraft() {
        return this.customsDraft;
    }

    /** Inserts {variableName} at the current cursor unless an existing placeholder would be split. */
    boolean insertCustomPlaceholder(String variableName) {
        if (this.templateBox == null) {
            return false;
        }
        String token = "{" + variableName + "}";
        String value = this.templateBox.getValue();
        int cursor = Math.max(0, Math.min(this.templateBox.getCursorPosition(), value.length()));
        if (TemplatePlaceholders.isCaretInsidePlaceholder(value, cursor)) {
            return false;
        }
        this.templateBox.setValue(value.substring(0, cursor) + token + value.substring(cursor));
        int nextCursor = cursor + token.length();
        this.templateBox.setCursorPosition(nextCursor);
        this.pendingTemplateCursor = nextCursor;
        return true;
    }

    WheelContext wheelContext() {
        return this.parent.context();
    }

    PhraseCategory categoryForCustomValidation() {
        return this.category;
    }

    boolean templateReferencesCustomId(String id) {
        if (this.templateBox == null) {
            return false;
        }
        String value = this.templateBox.getValue();
        return value.contains("{player.custom." + id + "}") || value.contains("{target.custom." + id + "}")
                || value.contains("{item.custom." + id + "}");
    }

    /** Keeps existing template placeholders working when a custom action ID is renamed. */
    void replaceCustomPlaceholderId(String oldId, String newId) {
        if (this.templateBox == null) {
            return;
        }
        String value = this.templateBox.getValue();
        value = value.replace("{player.custom." + oldId + "}", "{player.custom." + newId + "}")
                .replace("{target.custom." + oldId + "}", "{target.custom." + newId + "}")
                .replace("{item.custom." + oldId + "}", "{item.custom." + newId + "}");
        this.templateBox.setValue(value);
    }

    private Component categoryLabel() {
        return Component.translatable("screen.silentvoicer.phrase_edit.category")
                .append(Component.literal(": "))
                .append(Component.translatable(this.category.translationKey()));
    }

    private PhraseCategory nextCategory(PhraseCategory current) {
        PhraseCategory[] values = PhraseCategory.forWheel(this.wheelContext());
        for (int i = 0; i < values.length; i++) {
            if (values[i] == current) {
                return values[(i + 1) % values.length];
            }
        }
        return values[0];
    }

    private void save() {
        String name = this.nameBox.getValue().trim();
        String template = this.templateBox.getValue();
        String icon = this.iconBox.getValue().trim();
        if (name.isEmpty()) {
            this.errorMessage = Component.translatable("screen.silentvoicer.phrase_edit.error.name").getString();
            return;
        }
        if (template.isBlank()) {
            this.errorMessage = Component.translatable("screen.silentvoicer.phrase_edit.error.template").getString();
            return;
        }
        if (icon.isEmpty()) {
            this.errorMessage = Component.translatable("screen.silentvoicer.phrase_edit.error.icon").getString();
            return;
        }
        Phrase candidate = new Phrase(name, icon, template, this.category,
                new LinkedHashMap<>(this.customsDraft));
        if (candidate.category() == PhraseCategory.ALWAYS && candidate.usesTargetVariables()) {
            this.errorMessage = Component.translatable("screen.silentvoicer.phrase_edit.error.always_target").getString();
            return;
        }
        if (candidate.category() != PhraseCategory.RECIPE && candidate.usesRecipeVariables()) {
            this.errorMessage = Component.translatable("screen.silentvoicer.phrase_edit.error.recipe").getString();
            return;
        }
        int previewLength;
        try {
            previewLength = PhraseRenderer.staticPreviewLength(candidate);
        } catch (IllegalArgumentException e) {
            this.errorMessage = Component.translatable("screen.silentvoicer.phrase_render_failed",
                    String.valueOf(e.getMessage())).getString();
            return;
        }
        if (previewLength == 0) {
            this.errorMessage = Component.translatable("screen.silentvoicer.empty_after_variables").getString();
            return;
        }
        if (previewLength > SharedConstants.MAX_CHAT_LENGTH) {
            this.errorMessage = Component.translatable("screen.silentvoicer.phrase_edit.error.too_long",
                    previewLength, SharedConstants.MAX_CHAT_LENGTH).getString();
            return;
        }
        try {
            this.parent.savePhrase(this.index, candidate);
        } catch (IOException e) {
            this.errorMessage = Component.translatable("screen.silentvoicer.phrase_edit.error.save",
                    String.valueOf(e.getMessage())).getString();
            return;
        }
        this.minecraft.gui.setScreen(this.parent);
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
        this.drawLabel(graphics, "screen.silentvoicer.phrase_edit.name", this.formTop);
        this.drawLabel(graphics, "screen.silentvoicer.phrase_edit.template", this.formTop + 42);
        this.drawLabel(graphics, "screen.silentvoicer.phrase_edit.icon", this.formTop + 84);
        this.drawLabel(graphics, "screen.silentvoicer.phrase_edit.category", this.formTop + 126);
        graphics.text(this.font,
                Component.translatable(this.category.descriptionKey(this.wheelContext())).getString(),
                this.fieldLeft, this.formTop + 164, TEXT_DIM);
        this.drawSamplePreview(graphics);
        boolean loadFailed = ConfigManager.hasLoadFailure();
        if (this.errorMessage != null) {
            graphics.centeredText(this.font, this.shorten(this.errorMessage, this.width - 24),
                    this.width / 2, this.height - 24, TEXT_ERROR);
        } else {
            graphics.centeredText(this.font,
                    Component.translatable(loadFailed
                            ? "screen.silentvoicer.load_failed.session_only"
                            : "screen.silentvoicer.phrase_edit.hint").getString(),
                    this.width / 2, this.height - 16, loadFailed ? TEXT_ERROR : TEXT_DIM);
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
    private void drawSamplePreview(GuiGraphicsExtractor graphics) {
        int top = this.formTop + 222;
        int bottom = this.height - 40;
        if (top + 24 > bottom) {
            return;
        }
        Phrase draft = new Phrase("preview", "minecraft:paper", this.templateBox.getValue(),
                this.category, new LinkedHashMap<>(this.customsDraft));
        String rendered;
        try {
            rendered = PhraseRenderer.render(draft, this.previewVariables);
        } catch (IllegalArgumentException e) {
            graphics.centeredText(this.font, this.shorten(e.getMessage(), this.width - 24),
                    this.width / 2, top, TEXT_ERROR);
            return;
        }
        // Avoid compressing the same styled sample on every frame.
        if (!rendered.equals(this.lastSample)) {
            this.lastSample = rendered;
            this.sampleMessage = ChatMessage.prepare(rendered);
        }
        graphics.text(this.font, Component.translatable("screen.silentvoicer.phrase_edit.preview_title",
                this.sampleMessage.length(), SharedConstants.MAX_CHAT_LENGTH), this.fieldLeft, top,
                this.sampleMessage.canSend() ? TEXT_DIM : TEXT_ERROR);
        int y = top + 13;
        if (!this.sampleMessage.canSend()) {
            String warning = switch (this.sampleMessage.problem()) {
                case EMPTY -> "screen.silentvoicer.phrase_edit.preview_empty";
                case ENCODED_TOO_LONG -> "screen.silentvoicer.phrase_edit.preview_encoded_overlong";
                default -> "screen.silentvoicer.phrase_edit.preview_overlong_warning";
            };
            graphics.text(this.font, this.shorten(Component.translatable(warning).getString(), this.fieldWidth),
                    this.fieldLeft, y, TEXT_WARNING);
            y += 10;
        }
        Component shown = Component.literal(rendered);
        if (this.minecraft.level != null) {
            var parsed = ChatLinkRegistry.replaceMarkers(shown,
                    new ChatLinkContext(this.minecraft.level.registryAccess()));
            if (parsed.isPresent()) {
                shown = parsed.get();
            } else {
                shown = ColorCodes.toComponent(rendered);
            }
        } else {
            shown = ColorCodes.toComponent(rendered);
        }
        for (var line : this.font.split(shown, this.fieldWidth)) {
            if (y + 10 > bottom) {
                break;
            }
            graphics.text(this.font, line, this.fieldLeft, y, TEXT_WHITE);
            y += 10;
        }
    }

}
