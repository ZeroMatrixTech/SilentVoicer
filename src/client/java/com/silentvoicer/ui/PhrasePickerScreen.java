package com.silentvoicer.ui;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** A single page of reusable buttons keeps keyboard focus and the search caret stable while typing. */
final class PhrasePickerScreen extends Screen {
    private static final int TOP = 68;
    private static final int ROW = 23;
    private static final String PREFIX = "screen.silentvoicer.picker.";
    private final PhraseEditScreen parent;
    private final boolean icons;
    private final List<PhraseChoices.Choice> catalog;
    private final List<Button> rows = new ArrayList<>();
    private List<PhraseChoices.Choice> matches;
    private EditBox search;
    private Button previous;
    private Button next;
    private int start;
    private String error;
    private int left;

    PhrasePickerScreen(PhraseEditScreen parent, boolean icons, List<PhraseChoices.Choice> catalog) {
        super(Component.translatable(PREFIX + (icons ? "icons" : "variables")));
        this.parent = parent;
        this.icons = icons;
        this.catalog = catalog;
        this.matches = catalog;
    }

    @Override
    protected void init() {
        int width = Math.min(500, this.width - 24);
        left = (this.width - width) / 2;
        String oldQuery = search == null ? "" : search.getValue();
        Component hint = Component.translatable(PREFIX + (icons ? "icon_hint" : "variable_hint"));
        search = addRenderableWidget(new EditBox(font, left, 30, width, 20, hint));
        search.setMaxLength(100);
        search.setHint(hint);
        search.setValue(oldQuery);
        search.setResponder(query -> {
            matches = PhraseChoices.search(catalog, query);
            showPage(0);
        });

        rows.clear();
        int inset = icons ? 22 : 0;
        int count = Math.max(1, (height - TOP - 46) / ROW);
        for (int i = 0; i < count; i++) {
            int row = i;
            rows.add(addRenderableWidget(Button.builder(Component.empty(), button -> choose(row))
                    .bounds(left + inset, TOP + i * ROW, width - inset, 20).build()));
        }

        int buttonWidth = (width - 10) / 3;
        previous = addRenderableWidget(Button.builder(Component.translatable(PREFIX + "previous"),
                button -> showPage(start - rows.size())).bounds(left, height - 30, buttonWidth, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.silentvoicer.back"),
                button -> onClose()).bounds(left + buttonWidth + 5, height - 30, buttonWidth, 20).build());
        next = addRenderableWidget(Button.builder(Component.translatable(PREFIX + "next"),
                button -> showPage(start + rows.size())).bounds(left + 2 * (buttonWidth + 5),
                height - 30, buttonWidth, 20).build());
        showPage(start);
    }

    @Override
    protected void setInitialFocus() {
        setInitialFocus(search);
    }

    private void showPage(int offset) {
        start = Math.clamp(offset, 0, Math.max(0, matches.size() - 1));
        start -= start % rows.size();
        error = null;
        previous.active = start > 0;
        next.active = start + rows.size() < matches.size();
        for (int i = 0; i < rows.size(); i++) {
            Button button = rows.get(i);
            button.visible = start + i < matches.size();
            if (button.visible) {
                Component label = Component.literal(matches.get(start + i).label());
                button.setMessage(label);
                button.setTooltip(font.width(label) > button.getWidth() - 12 ? Tooltip.create(label) : null);
            }
        }
    }

    private void choose(int row) {
        if (start + row >= matches.size()) {
            return;
        }
        String value = matches.get(start + row).value();
        if (icons) {
            parent.chooseIcon(value);
        } else {
            error = parent.insertPlaceholder(value);
            if (error != null) {
                return;
            }
        }
        onClose();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_PAGEUP || event.key() == InputConstants.KEY_PAGEDOWN) {
            showPage(start + (event.key() == InputConstants.KEY_PAGEUP ? -rows.size() : rows.size()));
            return true;
        }
        if (search.isFocused() && event.isConfirmation()) {
            choose(0);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (dy == 0) {
            return false;
        }
        showPage(start + (dy > 0 ? -rows.size() : rows.size()));
        return true;
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int x, int y, float delta) {
        graphics.fill(0, 0, width, height, 0xC0000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int x, int y, float delta) {
        super.extractRenderState(graphics, x, y, delta);
        graphics.centeredText(font, title, width / 2, 12, 0xFFFFFFFF);
        Component status = matches.isEmpty() ? Component.translatable(PREFIX + "empty")
                : Component.translatable(PREFIX + "range", start + 1,
                        Math.min(start + rows.size(), matches.size()), matches.size());
        graphics.centeredText(font, status, width / 2, 55, 0xFFDDDDDD);
        if (icons) {
            for (int i = 0; i < rows.size() && start + i < matches.size(); i++) {
                graphics.item(matches.get(start + i).icon(), left + 2, TOP + i * ROW + 2);
            }
        }
        Component footer = error != null ? Component.literal(error)
                : Component.translatable(PREFIX + (icons ? "icon_hint" : "variable_hint"));
        graphics.centeredText(font, footer, width / 2, height - 43, error != null ? 0xFFFF7777 : 0xFFDDDDDD);
    }
}
