package com.silentvoicer.ui;

import com.mojang.blaze3d.platform.InputConstants;
import com.silentvoicer.config.ConfigManager;
import com.silentvoicer.config.Phrase;
import com.silentvoicer.config.WheelContext;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Manages the ordered list for each wheel. Copies go through the draft editor before saving. */
public final class PhraseManagerScreen extends Screen {
    private static final int ROW_HEIGHT = 24;
    private static final int TEXT_WHITE = 0xFFFFFFFF;
    private static final int TEXT_DIM = 0xFFB0B0B0;
    private static final int TEXT_ERROR = 0xFFFF5555;

    private final Screen parent;
    private WheelContext context = WheelContext.WORLD;
    private int selectedIndex = -1;
    private int scrollOffset;
    private String notice;
    private boolean noticeIsError;
    private Button editButton;
    private Button deleteButton;
    private Button moveUpButton;
    private Button moveDownButton;

    public PhraseManagerScreen(Screen parent) {
        super(Component.translatable("screen.silentvoicer.manager.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();
        List<Phrase> phrases = this.phrases();
        this.scrollOffset = Math.max(0, Math.min(this.maxScroll(), this.scrollOffset));
        this.selectedIndex = visibleSelection(this.selectedIndex, this.scrollOffset, this.visibleRows(), phrases.size());
        this.buildTabs();
        this.buildRows(phrases);
        this.buildActions(phrases);
    }

    private void buildTabs() {
        int tabWidth = 130;
        int gap = 6;
        int left = this.width / 2 - (tabWidth * 2 + gap) / 2;
        Button worldTab = this.addRenderableWidget(Button.builder(
                        Component.translatable("screen.silentvoicer.context.world"),
                        button -> this.switchContext(WheelContext.WORLD))
                .bounds(left, 34, tabWidth, 20).build());
        Button inventoryTab = this.addRenderableWidget(Button.builder(
                        Component.translatable("screen.silentvoicer.context.inventory"),
                        button -> this.switchContext(WheelContext.INVENTORY))
                .bounds(left + tabWidth + gap, 34, tabWidth, 20).build());
        worldTab.active = this.context != WheelContext.WORLD;
        inventoryTab.active = this.context != WheelContext.INVENTORY;
    }

    private void buildRows(List<Phrase> phrases) {
        for (int row = 0; row < this.visibleRows(); row++) {
            int index = this.scrollOffset + row;
            if (index >= phrases.size()) {
                break;
            }
            Phrase phrase = phrases.get(index);
            String label = (index == this.selectedIndex ? "> " : "")
                    + phrase.displayName() + "  ["
                    + Component.translatable(phrase.category().translationKey()).getString() + "]";
            label = this.shorten(label, this.rowWidth() - 20);
            this.addRenderableWidget(Button.builder(Component.literal(label), button -> this.select(index))
                    .bounds(this.rowLeft(), this.listTop() + row * ROW_HEIGHT, this.rowWidth(), 20).build());
        }
    }

    private void buildActions(List<Phrase> phrases) {
        int gap = 4;
        int actionWidth = (this.rowWidth() - 6 * gap) / 7;
        int total = actionWidth * 7 + gap * 6;
        int x = (this.width - total) / 2;
        int y = this.actionY();

        this.addRenderableWidget(Button.builder(Component.translatable("screen.silentvoicer.manager.new"),
                button -> this.minecraft.gui.setScreen(new PhraseEditScreen(this, -1, null)))
                .bounds(x, y, actionWidth, 20).build());
        this.editButton = this.addRenderableWidget(Button.builder(
                        Component.translatable("screen.silentvoicer.manager.edit"),
                        button -> this.editSelected())
                .bounds(x + actionWidth + gap, y, actionWidth, 20).build());
        Button copy = this.addRenderableWidget(Button.builder(Component.translatable("screen.silentvoicer.manager.copy"),
                        button -> this.copySelected())
                .bounds(x + (actionWidth + gap) * 2, y, actionWidth, 20).build());
        copy.active = this.hasSelection();
        this.deleteButton = this.addRenderableWidget(Button.builder(
                        Component.translatable("screen.silentvoicer.manager.delete"), button -> this.confirmDelete())
                .bounds(x + (actionWidth + gap) * 3, y, actionWidth, 20).build());
        this.moveUpButton = this.addRenderableWidget(Button.builder(
                        Component.translatable("screen.silentvoicer.manager.up"), button -> this.moveSelected(-1))
                .bounds(x + (actionWidth + gap) * 4, y, actionWidth, 20).build());
        this.moveDownButton = this.addRenderableWidget(Button.builder(
                        Component.translatable("screen.silentvoicer.manager.down"), button -> this.moveSelected(1))
                .bounds(x + (actionWidth + gap) * 5, y, actionWidth, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.silentvoicer.back"),
                        button -> this.onClose())
                .bounds(x + (actionWidth + gap) * 6, y, actionWidth, 20).build());

        boolean selected = this.hasSelection();
        this.editButton.active = selected;
        this.deleteButton.active = selected;
        this.moveUpButton.active = selected && this.selectedIndex > 0;
        this.moveDownButton.active = selected && this.selectedIndex < phrases.size() - 1;
    }

    private void switchContext(WheelContext next) {
        if (this.context == next) {
            return;
        }
        this.context = next;
        this.selectedIndex = -1;
        this.scrollOffset = 0;
        this.notice = null;
        this.rebuildWidgets();
    }

    private void select(int index) {
        if (index < 0 || index >= this.phrases().size()) {
            return;
        }
        this.selectedIndex = index;
        this.notice = null;
        this.rebuildWidgets();
    }

    private void editSelected() {
        if (this.hasSelection()) {
            this.minecraft.gui.setScreen(new PhraseEditScreen(this, this.selectedIndex,
                    this.phrases().get(this.selectedIndex)));
        }
    }

    private void copySelected() {
        if (this.hasSelection()) {
            Phrase source = this.phrases().get(this.selectedIndex);
            String name = Component.translatable("screen.silentvoicer.manager.copy_name", source.displayName()).getString();
            Phrase draft = new Phrase(name, source.icon(), source.template(), source.category(), source.customs())
                    .withExtensionsFrom(source);
            this.minecraft.gui.setScreen(new PhraseEditScreen(this, -1, draft));
        }
    }

    boolean hasOtherName(int index, String name) {
        List<Phrase> phrases = this.phrases();
        for (int i = 0; i < phrases.size(); i++) {
            if (i != index && phrases.get(i).displayName().equals(name)) {
                return true;
            }
        }
        return false;
    }

    /** Called by PhraseEditScreen after its draft has passed the same checks as config loading. */
    void savePhrase(int index, Phrase phrase) throws IOException {
        List<Phrase> updated = new ArrayList<>(this.phrases());
        int savedIndex;
        if (index < 0) {
            updated.add(phrase);
            savedIndex = updated.size() - 1;
        } else {
            if (index >= updated.size()) {
                throw new IOException("Phrase no longer exists at index " + index + ".");
            }
            updated.set(index, phrase);
            savedIndex = index;
        }
        ConfigManager.replacePhrases(this.context, updated);
        this.selectedIndex = savedIndex;
        this.ensureSelectedVisible();
        this.notice = null;
    }

    private void confirmDelete() {
        if (!this.hasSelection()) {
            return;
        }
        Phrase phrase = this.phrases().get(this.selectedIndex);
        this.minecraft.gui.setScreen(new ConfirmScreen(confirmed -> {
            if (confirmed) {
                this.deleteSelected();
            }
            this.minecraft.gui.setScreen(this);
        }, Component.translatable("screen.silentvoicer.manager.delete_title"),
                Component.translatable("screen.silentvoicer.manager.delete_message", phrase.displayName()),
                Component.translatable("screen.silentvoicer.manager.delete_yes"),
                Component.translatable("screen.silentvoicer.cancel")));
    }

    private void deleteSelected() {
        if (!this.hasSelection()) {
            return;
        }
        List<Phrase> updated = new ArrayList<>(this.phrases());
        int removed = this.selectedIndex;
        updated.remove(removed);
        try {
            ConfigManager.replacePhrases(this.context, updated);
        } catch (IOException e) {
            this.setError(e);
            return;
        }
        this.notice = null;
        if (updated.isEmpty()) {
            this.selectedIndex = -1;
        } else {
            this.selectedIndex = Math.min(removed, updated.size() - 1);
            this.ensureSelectedVisible();
        }
    }

    private void moveSelected(int delta) {
        if (!this.hasSelection()) {
            return;
        }
        int target = this.selectedIndex + delta;
        List<Phrase> updated = new ArrayList<>(this.phrases());
        if (target < 0 || target >= updated.size()) {
            return;
        }
        Phrase moved = updated.get(this.selectedIndex);
        updated.set(this.selectedIndex, updated.get(target));
        updated.set(target, moved);
        try {
            ConfigManager.replacePhrases(this.context, updated);
        } catch (IOException e) {
            this.setError(e);
            this.rebuildWidgets();
            return;
        }
        this.notice = null;
        this.selectedIndex = target;
        this.ensureSelectedVisible();
        this.rebuildWidgets();
    }

    private void setError(IOException error) {
        this.notice = Component.translatable("screen.silentvoicer.manager.save_failed",
                String.valueOf(error.getMessage())).getString();
        this.noticeIsError = true;
    }

    static int visibleSelection(int index, int offset, int rows, int size) {
        return index >= offset && index < offset + rows && index < size ? index : -1;
    }

    private boolean hasSelection() {
        return visibleSelection(this.selectedIndex, this.scrollOffset, this.visibleRows(), this.phrases().size()) >= 0;
    }

    private void ensureSelectedVisible() {
        int visible = this.visibleRows();
        if (this.selectedIndex < this.scrollOffset) {
            this.scrollOffset = this.selectedIndex;
        } else if (this.selectedIndex >= this.scrollOffset + visible) {
            this.scrollOffset = this.selectedIndex - visible + 1;
        }
        this.scrollOffset = Math.max(0, Math.min(this.maxScroll(), this.scrollOffset));
    }

    WheelContext context() {
        return this.context;
    }

    private List<Phrase> phrases() {
        return ConfigManager.get().phrases(this.context);
    }

    private int listTop() {
        return 84;
    }

    private int listBottom() {
        return this.height - 72;
    }

    private int visibleRows() {
        return Math.max(1, (this.listBottom() - this.listTop()) / ROW_HEIGHT);
    }

    private int maxScroll() {
        return Math.max(0, this.phrases().size() - this.visibleRows());
    }

    private int rowWidth() {
        return Math.min(520, this.width - 24);
    }

    private int rowLeft() {
        return (this.width - this.rowWidth()) / 2;
    }

    private int actionY() {
        return this.height - 42;
    }

    private String shorten(String text, int maxWidth) {
        if (maxWidth <= 0 || this.font.width(text) <= maxWidth) {
            return text;
        }
        return this.font.plainSubstrByWidth(text, Math.max(0, maxWidth - 9)) + "...";
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_PAGEUP || event.key() == InputConstants.KEY_PAGEDOWN) {
            int delta = event.key() == InputConstants.KEY_PAGEUP ? -this.visibleRows() : this.visibleRows();
            this.scrollOffset = Math.clamp(this.scrollOffset + delta, 0, this.maxScroll());
            this.rebuildWidgets();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY == 0.0) {
            return false;
        }
        int next = this.scrollOffset + (scrollY > 0.0 ? -1 : 1);
        next = Math.max(0, Math.min(this.maxScroll(), next));
        if (next == this.scrollOffset) {
            return false;
        }
        this.scrollOffset = next;
        this.rebuildWidgets();
        return true;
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
        graphics.centeredText(this.font, this.title, this.width / 2, 14, TEXT_WHITE);
        graphics.centeredText(this.font,
                Component.translatable("screen.silentvoicer.manager.count", this.phrases().size()).getString(),
                this.width / 2, 60, TEXT_DIM);
        if (this.phrases().isEmpty()) {
            graphics.centeredText(this.font,
                    Component.translatable("screen.silentvoicer.manager.empty").getString(),
                    this.width / 2, this.listTop() + 20, TEXT_DIM);
        }
        if (this.maxScroll() > 0) {
            this.drawScrollbar(graphics);
        }
        String footer;
        int footerColor;
        if (ConfigManager.hasLoadFailure()) {
            footer = this.shorten(Component.translatable("screen.silentvoicer.load_failed.session_only").getString(),
                    this.width - 24);
            footerColor = TEXT_ERROR;
        } else {
            footer = this.notice != null
                    ? this.shorten(this.notice, this.width - 24)
                    : this.shorten(Component.translatable("screen.silentvoicer.manager.hint").getString(), this.width - 24);
            footerColor = this.notice != null && this.noticeIsError ? TEXT_ERROR : TEXT_DIM;
        }
        graphics.centeredText(this.font, footer, this.width / 2, this.actionY() - 14, footerColor);
    }

    private void drawScrollbar(GuiGraphicsExtractor graphics) {
        int trackTop = this.listTop();
        int trackHeight = this.visibleRows() * ROW_HEIGHT - 4;
        int x = this.rowLeft() + this.rowWidth() + 5;
        if (trackHeight <= 0 || x + 3 >= this.width) {
            return;
        }
        graphics.fill(x, trackTop, x + 3, trackTop + trackHeight, 0x40000000);
        int thumbHeight = Math.max(10, Math.min(trackHeight,
                trackHeight * this.visibleRows() / Math.max(1, this.phrases().size())));
        int range = trackHeight - thumbHeight;
        int pos = this.maxScroll() == 0 ? 0 : range * this.scrollOffset / this.maxScroll();
        graphics.fill(x, trackTop + pos, x + 3, trackTop + pos + thumbHeight, 0xFFAAAAAA);
    }
}
