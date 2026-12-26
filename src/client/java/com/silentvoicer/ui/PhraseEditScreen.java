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
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/** Draft editor for one phrase; only Save writes to the live config. */
public final class PhraseEditScreen extends Screen {
    private static final int TEMPLATE_LIMIT = 4096;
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
    private Layout layout;
    private int fieldLeft;
    private int fieldWidth;
    private String errorMessage;
    private enum Field { NAME, TEMPLATE, ICON }
    private Field returnFocus;
    private String warning;
    private Map<String, String> previewVariables = Map.of();

    public PhraseEditScreen(PhraseManagerScreen parent, int index, Phrase original) {
        super(Component.translatable(index < 0
                ? "screen.silentvoicer.phrase_edit.title_new"
                : "screen.silentvoicer.phrase_edit.title_edit"));
        this.parent = parent;
        this.index = index;
        this.original = original;
        this.category = original != null ? original.category() : PhraseCategory.ALWAYS;
        this.customsDraft = original != null
                ? new LinkedHashMap<>(original.customs())
                : new LinkedHashMap<>();
    }

    /** Compact screens put the preview above the buttons, with a separate three-line status area. */
    record Layout(int top, int step, int category, int buttons, int preview, int previewBottom, int status) {
        static Layout at(int height) {
            if (height < 350) {
                int top = Math.clamp(height - 236, 4, 30);
                return new Layout(top, 35, top + 105, height - 58, top + 141, height - 60, height - 34);
            }
            int top = height / 2 - 120;
            return new Layout(top, 42, top + 138, top + 192, top + 222, height - 40, height - 34);
        }
    }

    record Input(String text, int cursor) {
        static Input capture(EditBox box, String initial) {
            return box == null ? new Input(initial, initial.length()) : new Input(box.getValue(), box.getCursorPosition());
        }

        void restore(EditBox box, int limit) {
            box.setMaxLength(Math.max(limit, text.length()));
            box.setValue(text);
            box.moveCursorTo(cursor, false);
        }

        Input insert(String token) {
            return new Input(text.substring(0, cursor) + token + text.substring(cursor), cursor + token.length());
        }
    }

    @Override
    protected void init() {
        super.init();
        this.previewVariables = PhrasePreview.variables(this.minecraft);
        this.fieldWidth = Math.min(420, this.width - 40);
        this.fieldLeft = (this.width - this.fieldWidth) / 2;
        this.layout = Layout.at(this.height);
        Input name = Input.capture(this.nameBox, this.original == null ? "" : this.original.displayName());
        Input template = Input.capture(this.templateBox, this.original == null ? "" : this.original.template());
        Input icon = Input.capture(this.iconBox, this.original == null ? "minecraft:paper" : this.original.icon());
        int templateY = this.layout.top() + this.layout.step() + 12;
        int iconY = templateY + this.layout.step();
        int pickerWidth = Math.min(108, this.fieldWidth / 3);
        int pickerX = this.fieldLeft + this.fieldWidth - pickerWidth;

        this.nameBox = this.addRenderableWidget(new EditBox(this.font, this.fieldLeft, this.layout.top() + 12,
                this.fieldWidth, 20, Component.translatable("screen.silentvoicer.phrase_edit.name")));
        name.restore(this.nameBox, 128);

        this.templateBox = this.addRenderableWidget(new EditBox(this.font, this.fieldLeft, templateY,
                this.fieldWidth - pickerWidth - 5, 20, Component.translatable("screen.silentvoicer.phrase_edit.template")));
        template.restore(this.templateBox, TEMPLATE_LIMIT);
        this.addRenderableWidget(Button.builder(Component.translatable("screen.silentvoicer.picker.variables"),
                button -> this.openPicker(false))
                .bounds(pickerX, templateY, pickerWidth, 20).build());

        this.iconBox = this.addRenderableWidget(new EditBox(this.font, this.fieldLeft, iconY,
                this.fieldWidth - pickerWidth - 5, 20, Component.translatable("screen.silentvoicer.phrase_edit.icon")));
        icon.restore(this.iconBox, 128);
        this.addRenderableWidget(Button.builder(Component.translatable("screen.silentvoicer.picker.icons"),
                button -> this.openPicker(true))
                .bounds(pickerX, iconY, pickerWidth, 20).build());
        this.nameBox.setResponder(value -> this.edited());
        this.templateBox.setResponder(value -> this.edited());
        this.iconBox.setResponder(value -> this.edited());
        updateWarning();

        int categoryWidth = (this.fieldWidth - 6) / 2;
        this.addRenderableWidget(Button.builder(this.categoryLabel(), button -> {
            this.category = nextCategory(this.category);
            this.edited();
            button.setMessage(this.categoryLabel());
        }).bounds(this.fieldLeft, this.layout.category(), categoryWidth, 20).build());
        this.addRenderableWidget(Button.builder(
                Component.translatable("screen.silentvoicer.phrase_edit.custom_links", this.customsDraft.size()),
                button -> this.minecraft.gui.setScreen(new CustomLinkListScreen(this, this.customsDraft)))
                .bounds(this.fieldLeft + categoryWidth + 6, this.layout.category(),
                        this.fieldWidth - categoryWidth - 6, 20).build());

        int buttonWidth = 120;
        int gap = 8;
        int buttonX = this.width / 2 - (buttonWidth * 2 + gap) / 2;
        this.addRenderableWidget(Button.builder(Component.translatable("screen.silentvoicer.phrase_edit.save"),
                button -> this.save()).bounds(buttonX, this.layout.buttons(), buttonWidth, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.silentvoicer.cancel"),
                button -> this.onClose()).bounds(buttonX + buttonWidth + gap, this.layout.buttons(),
                buttonWidth, 20).build());
    }

    private void openPicker(boolean icons) {
        this.returnFocus = icons ? Field.ICON : Field.TEMPLATE;
        this.minecraft.gui.setScreen(new PhrasePickerScreen(this, icons, icons ? PhraseChoices.icons()
                : PhraseChoices.variables(this.previewVariables.keySet(), this.wheelContext(), this.category)));
    }

    @Override
    protected void repositionElements() {
        // Screen clears the focused widget before calling init on a resize or return.
        if (this.returnFocus == null) {
            this.returnFocus = this.getFocused() == this.templateBox ? Field.TEMPLATE
                    : this.getFocused() == this.iconBox ? Field.ICON : Field.NAME;
        }
        super.repositionElements();
    }

    @Override
    protected void setInitialFocus() {
        this.setInitialFocus(this.returnFocus == Field.TEMPLATE ? this.templateBox
                : this.returnFocus == Field.ICON ? this.iconBox : this.nameBox);
        this.returnFocus = null;
    }

    void chooseIcon(String id) {
        this.iconBox.setValue(id);
    }

    /** Return a localized error instead of splitting an existing token or truncating the suffix. */
    String insertPlaceholder(String variableName) {
        String token = "{" + variableName + "}";
        String value = this.templateBox.getValue();
        int cursor = this.templateBox.getCursorPosition();
        if (TemplatePlaceholders.isCaretInsidePlaceholder(value, cursor)) {
            return Component.translatable("screen.silentvoicer.custom_links.insert_blocked").getString();
        }
        if (value.length() + token.length() > TEMPLATE_LIMIT) {
            return Component.translatable("screen.silentvoicer.picker.full", TEMPLATE_LIMIT).getString();
        }
        new Input(value, cursor).insert(token).restore(this.templateBox, TEMPLATE_LIMIT);
        this.returnFocus = Field.TEMPLATE;
        return null;
    }

    private void edited() {
        this.errorMessage = null;
        this.updateWarning();
    }

    private void updateWarning() {
        Identifier icon = Identifier.tryParse(this.iconBox.getValue().trim());
        String unknown = TemplatePlaceholders.firstUnknown(this.templateBox.getValue(),
                this.previewVariables.keySet(), this.customsDraft.keySet());
        if (unknown != null) {
            this.warning = Component.translatable("screen.silentvoicer.phrase_edit.unknown", unknown).getString();
        } else if (icon == null || !BuiltInRegistries.ITEM.containsKey(icon)) {
            this.warning = Component.translatable("screen.silentvoicer.phrase_edit.invalid_icon").getString();
        } else if (this.parent.hasOtherName(this.index, this.nameBox.getValue().trim())) {
            this.warning = Component.translatable("screen.silentvoicer.phrase_edit.duplicate").getString();
        } else {
            this.warning = null;
        }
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
        Phrase candidate = this.draft(name, icon, template);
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

    private Phrase draft(String name, String icon, String template) {
        return new Phrase(name, icon, template, this.category, this.customsDraft).withExtensionsFrom(this.original);
    }

    @Override
    public void onClose() {
        Phrase initial = this.original == null ? new Phrase("", "minecraft:paper", "") : this.original;
        Phrase current = this.draft(this.nameBox.getValue(), this.iconBox.getValue(), this.templateBox.getValue());
        if (current.equals(initial)) {
            this.minecraft.gui.setScreen(this.parent);
            return;
        }
        this.minecraft.gui.setScreen(new ConfirmScreen(discard ->
                this.minecraft.gui.setScreen(discard ? this.parent : this),
                Component.translatable("screen.silentvoicer.phrase_edit.discard_title"),
                Component.translatable("screen.silentvoicer.phrase_edit.discard_message"),
                Component.translatable("screen.silentvoicer.phrase_edit.discard"),
                Component.translatable("screen.silentvoicer.phrase_edit.continue")));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, this.width, this.height, 0xA0000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        if (this.layout.top() >= 26) {
            graphics.centeredText(this.font, this.title, this.width / 2, 14, TEXT_WHITE);
        }
        this.drawLabel(graphics, "screen.silentvoicer.phrase_edit.name", this.layout.top());
        this.drawLabel(graphics, "screen.silentvoicer.phrase_edit.template", this.layout.top() + this.layout.step());
        this.drawLabel(graphics, "screen.silentvoicer.phrase_edit.icon", this.layout.top() + 2 * this.layout.step());
        if (this.layout.step() == 42) {
            this.drawLabel(graphics, "screen.silentvoicer.phrase_edit.category", this.layout.category() - 12);
        }
        graphics.text(this.font,
                this.shorten(Component.translatable(this.category.descriptionKey(this.wheelContext())).getString(), this.fieldWidth),
                this.fieldLeft, this.layout.category() + 24, TEXT_DIM);
        this.drawSamplePreview(graphics);
        boolean loadFailed = ConfigManager.hasLoadFailure();
        if (this.errorMessage != null) {
            this.drawStatus(graphics, Component.literal(this.errorMessage), TEXT_ERROR);
        } else if (loadFailed) {
            this.drawStatus(graphics, Component.translatable("screen.silentvoicer.load_failed.session_only"), TEXT_ERROR);
        } else if (this.warning != null) {
            this.drawStatus(graphics, Component.literal(this.warning), TEXT_WARNING);
        } else {
            this.drawStatus(graphics, Component.translatable("screen.silentvoicer.phrase_edit.hint"), TEXT_DIM);
        }
    }

    private void drawStatus(GuiGraphicsExtractor graphics, Component message, int color) {
        var lines = this.font.split(message, this.width - 24);
        int count = Math.min(3, lines.size());
        int y = this.layout.status() + (3 - count) * 5;
        for (int i = 0; i < count; i++) {
            var line = lines.get(i);
            graphics.text(this.font, line, (this.width - this.font.width(line)) / 2, y + i * 10, color);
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
        int top = this.layout.preview();
        int bottom = this.layout.previewBottom();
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
