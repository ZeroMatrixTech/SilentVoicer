package com.silentvoicer.ui;

import com.mojang.blaze3d.platform.InputConstants;
import com.silentvoicer.config.CustomAction;
import com.silentvoicer.config.WheelContext;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.Predicate;

/** Draft list for the custom action links of one phrase. Nothing is written until the phrase is saved. */
public final class CustomLinkListScreen extends Screen {
    private static final int ROW_HEIGHT = 24;
    private static final int TEXT_WHITE = 0xFFFFFFFF;
    private static final int TEXT_DIM = 0xFFB0B0B0;
    private static final int TEXT_ERROR = 0xFFFF5555;

    private final PhraseEditScreen parent;
    private final LinkPage page;
    private String notice;
    private boolean noticeIsError;
    private Button editButton;
    private Button deleteButton;
    private Button insertPlayerButton;
    private Button insertContextButton;

    CustomLinkListScreen(PhraseEditScreen parent, LinkedHashMap<String, CustomAction> customs) {
        super(Component.translatable("screen.silentvoicer.custom_links.title"));
        this.parent = parent;
        this.page = new LinkPage(customs);
    }

    LinkedHashMap<String, CustomAction> customs() {
        return this.page.customs;
    }

    PhraseEditScreen parent() {
        return this.parent;
    }

    void linkSaved(String id) {
        this.notice = null;
        this.page.revealOnReturn(id);
    }

    String suggestNewId() {
        for (int i = 1; ; i++) {
            String id = "link" + i;
            if (!this.customs().containsKey(id)) {
                return id;
            }
        }
    }

    @Override
    protected void init() {
        super.init();
        this.page.resize(this.visibleRows());
        if (this.page.selectedId() == null) {
            this.notice = null;
        }
        this.buildRows(this.page.visibleIds());
        this.buildActions();
    }

    private void buildRows(List<String> ids) {
        String selected = this.page.selectedId();
        for (int row = 0; row < ids.size(); row++) {
            String id = ids.get(row);
            CustomAction action = this.customs().get(id);
            String label = (id.equals(selected) ? "> " : "") + id + "  |  "
                    + action.name() + "  ->  " + action.text();
            label = this.shorten(label, this.rowWidth() - 20);
            this.addRenderableWidget(Button.builder(Component.literal(label), button -> this.select(id))
                    .bounds(this.rowLeft(), this.listTop() + row * ROW_HEIGHT, this.rowWidth(), 20).build());
        }
    }

    private void buildActions() {
        int gap = 4;
        int actionWidth = Math.min(84, Math.max(40, (this.rowWidth() - 5 * gap) / 6));
        int total = actionWidth * 6 + gap * 5;
        int x = (this.width - total) / 2;
        int y = this.actionY();

        this.addRenderableWidget(Button.builder(Component.translatable("screen.silentvoicer.manager.new"),
                button -> this.openNew()).bounds(x, y, actionWidth, 20).build());
        this.editButton = this.addRenderableWidget(Button.builder(
                Component.translatable("screen.silentvoicer.manager.edit"), button -> this.openEditor())
                .bounds(x + actionWidth + gap, y, actionWidth, 20).build());
        this.deleteButton = this.addRenderableWidget(Button.builder(
                Component.translatable("screen.silentvoicer.manager.delete"), button -> this.confirmDelete())
                .bounds(x + (actionWidth + gap) * 2, y, actionWidth, 20).build());
        this.insertPlayerButton = this.addRenderableWidget(Button.builder(
                Component.translatable("screen.silentvoicer.custom_links.insert_player"),
                button -> this.insertPlaceholder("player.custom."))
                .bounds(x + (actionWidth + gap) * 3, y, actionWidth, 20).build());
        WheelContext context = this.parent.wheelContext();
        boolean inventory = context == WheelContext.INVENTORY;
        this.insertContextButton = this.addRenderableWidget(Button.builder(
                Component.translatable(inventory
                        ? "screen.silentvoicer.custom_links.insert_item"
                        : "screen.silentvoicer.custom_links.insert_target"),
                button -> this.insertPlaceholder(context.contextCustomPrefix()))
                .bounds(x + (actionWidth + gap) * 4, y, actionWidth, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.silentvoicer.back"),
                button -> this.onClose()).bounds(x + (actionWidth + gap) * 5, y, actionWidth, 20).build());

        boolean selected = this.page.selectedId() != null;
        this.editButton.active = selected;
        this.deleteButton.active = selected;
        this.insertPlayerButton.active = selected;
        this.insertContextButton.active = selected;
    }

    private void select(String id) {
        this.page.select(id);
        this.notice = null;
        this.rebuildWidgets();
    }

    private void openNew() {
        this.minecraft.gui.setScreen(new CustomLinkEditScreen(this, null));
    }

    private void openEditor() {
        String id = this.page.selectedId();
        if (id != null) {
            this.minecraft.gui.setScreen(new CustomLinkEditScreen(this, id));
        }
    }

    private boolean deletionBlocked(String id) {
        if (!this.parent.templateReferencesCustomId(id)) {
            return false;
        }
        this.notice = Component.translatable("screen.silentvoicer.custom_links.delete_blocked").getString();
        this.noticeIsError = true;
        return true;
    }

    private void confirmDelete() {
        String id = this.page.selectedId();
        if (id == null || this.deletionBlocked(id)) {
            return;
        }
        this.minecraft.gui.setScreen(new ConfirmScreen(confirmed -> {
            this.page.delete(id, confirmed, this::deletionBlocked);
            this.minecraft.gui.setScreen(this);
        }, Component.translatable("screen.silentvoicer.custom_links.delete_title"),
                Component.translatable("screen.silentvoicer.custom_links.delete_message", id),
                Component.translatable("screen.silentvoicer.manager.delete_yes"),
                Component.translatable("screen.silentvoicer.cancel")));
    }

    private void insertPlaceholder(String prefix) {
        String id = this.page.selectedId();
        if (id == null) {
            return;
        }
        this.notice = this.parent.insertPlaceholder(prefix + id);
        if (this.notice != null) {
            this.noticeIsError = true;
            return;
        }
        this.minecraft.gui.setScreen(this.parent);
    }

    /** A selection belongs to a visible ID, never to the row that happens to occupy its old position. */
    static final class LinkPage {
        private final LinkedHashMap<String, CustomAction> customs;
        private int offset;
        private int rows = 1;
        private String selected;
        private String savedId;

        LinkPage(LinkedHashMap<String, CustomAction> customs) {
            this.customs = customs;
        }

        List<String> visibleIds() {
            return this.customs.keySet().stream().skip(this.offset).limit(this.rows).toList();
        }

        int maxScroll() {
            return Math.max(0, this.customs.size() - this.rows);
        }

        // The window may have changed size while the link editor was open.
        void revealOnReturn(String id) {
            this.savedId = id;
        }

        void resize(int rows) {
            this.rows = rows;
            this.offset = Math.min(this.offset, this.maxScroll());
            if (this.savedId != null) {
                this.selected = this.savedId;
                this.savedId = null;
                int index = List.copyOf(this.customs.keySet()).indexOf(this.selected);
                if (index >= 0) {
                    this.offset = Math.clamp(this.offset, Math.max(0, index - rows + 1), index);
                }
            }
            this.clearHiddenSelection();
        }

        boolean scroll(int delta) {
            int next = Math.clamp(this.offset + delta, 0, this.maxScroll());
            if (next == this.offset) {
                return false;
            }
            this.offset = next;
            this.clearHiddenSelection();
            return true;
        }

        void select(String id) {
            this.selected = id;
            this.clearHiddenSelection();
        }

        private void clearHiddenSelection() {
            if (this.selected != null && !this.visibleIds().contains(this.selected)) {
                this.selected = null;
            }
        }

        String selectedId() {
            this.clearHiddenSelection();
            return this.selected;
        }

        void delete(String id, boolean confirmed, Predicate<String> blocked) {
            if (confirmed && id.equals(this.selectedId()) && !blocked.test(id)) {
                this.customs.remove(id);
                this.selected = null;
                this.offset = Math.min(this.offset, this.maxScroll());
            }
        }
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
            if (this.page.scroll(delta)) {
                this.rebuildWidgets();
            }
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY == 0.0) {
            return false;
        }
        if (!this.page.scroll(scrollY > 0.0 ? -1 : 1)) {
            return false;
        }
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
                Component.translatable("screen.silentvoicer.custom_links.count", this.customs().size()).getString(),
                this.width / 2, 60, TEXT_DIM);
        if (this.customs().isEmpty()) {
            graphics.centeredText(this.font,
                    Component.translatable("screen.silentvoicer.custom_links.empty").getString(),
                    this.width / 2, this.listTop() + 20, TEXT_DIM);
        }
        if (this.page.maxScroll() > 0) {
            this.drawScrollbar(graphics);
        }
        String footer = this.notice != null
                ? this.shorten(this.notice, this.width - 24)
                : this.shorten(Component.translatable(this.parent.wheelContext() == WheelContext.INVENTORY
                        ? "screen.silentvoicer.custom_links.hint_inventory"
                        : "screen.silentvoicer.custom_links.hint_world").getString(), this.width - 24);
        graphics.centeredText(this.font, footer, this.width / 2, this.actionY() - 14,
                this.notice != null && this.noticeIsError ? TEXT_ERROR : TEXT_DIM);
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
                trackHeight * this.visibleRows() / Math.max(1, this.customs().size())));
        int range = trackHeight - thumbHeight;
        int pos = range * this.page.offset / this.page.maxScroll();
        graphics.fill(x, trackTop + pos, x + 3, trackTop + pos + thumbHeight, 0xFFAAAAAA);
    }
}
