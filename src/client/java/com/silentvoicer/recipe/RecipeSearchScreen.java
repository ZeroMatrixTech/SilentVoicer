package com.silentvoicer.recipe;

import com.mojang.blaze3d.platform.InputConstants;
import com.silentvoicer.search.SearchText;
import com.silentvoicer.ui.FooterText;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.PreeditEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class RecipeSearchScreen extends Screen {
    private static final int TEXT_WHITE = 0xFFFFFFFF;
    private static final int TEXT_DIM = 0xFFB0B0B0;
    static final int ROW_HEIGHT = 24;
    static final int LIST_TOP = 72;
    private final Screen parent;
    private final Identifier initialResult;
    private List<RecipeCandidate> catalog;
    private List<RecipeCandidate> matches = List.of();
    private EditBox queryBox;
    private String query = "";
    private String submitted = "";
    private boolean composing;
    private final List<Button> rows = new ArrayList<>();
    private int scrollOffset;

    public RecipeSearchScreen(Screen parent) {
        this(parent, null);
    }

    /** A viewer can supply a result ID, never an owned item, quantity or selected recipe. */
    public RecipeSearchScreen(Screen parent, Identifier initialResult) {
        super(Component.translatable("screen.silentvoicer.recipe_search.title"));
        this.parent = parent;
        this.initialResult = initialResult;
        if (initialResult != null) {
            this.query = this.submitted = initialResult.toString();
        }
    }

    @Override
    protected void init() {
        super.init();
        if (this.catalog == null && this.minecraft != null && this.minecraft.player instanceof LocalPlayer player
                && this.minecraft.level != null) {
            this.catalog = RecipeCatalog.all(player.getRecipeBook(), SlotDisplayContext.fromLevel(this.minecraft.level));
        }
        this.matches = computeMatches(this.catalog, this.submitted, this.initialResult);
        int qw = Math.min(300, this.width - 104);
        int qx = (this.width - qw - 80) / 2;
        Component hint = Component.translatable("screen.silentvoicer.recipe_search.search_hint");
        this.composing = false;
        this.queryBox = this.addRenderableWidget(new EditBox(this.font, qx, 30, qw, 20, hint) {
            @Override
            public boolean preeditUpdated(PreeditEvent event) {
                composing = event != null;
                return super.preeditUpdated(event);
            }

            @Override
            public void setFocused(boolean focused) {
                if (!focused) composing = false;
                super.setFocused(focused);
            }
        });
        this.queryBox.setHint(hint);
        this.queryBox.setMaxLength(Math.max(80, this.query.length()));
        this.queryBox.setValue(this.query);
        this.queryBox.setResponder(value -> {
            this.query = value;
            this.updateRows();
        });
        this.addRenderableWidget(Button.builder(Component.translatable("screen.silentvoicer.recipe_search.search"),
                button -> this.search()).bounds(qx + qw + 4, 30, 76, 20).build());
        this.rows.clear();
        int width = Math.min(560, this.width - 24);
        for (int i = 0; i < visibleRows(this.height); i++) {
            int row = i;
            this.rows.add(this.addRenderableWidget(Button.builder(Component.empty(), button -> this.openAmount(row))
                    .bounds((this.width - width) / 2, LIST_TOP + row * ROW_HEIGHT, width, 20).build()));
        }
        this.scrollOffset = clampOffset(this.scrollOffset, this.matches.size(), this.rows.size());
        this.updateRows();
        this.addRenderableWidget(Button.builder(Component.translatable("screen.silentvoicer.back"), button -> this.onClose())
                .bounds((this.width - 120) / 2, this.height - 28, 120, 20).build());
    }

    @Override
    protected void setInitialFocus() {
        this.setInitialFocus(this.queryBox);
    }

    private void search() {
        this.submitted = this.query;
        this.matches = computeMatches(this.catalog, this.submitted, this.initialResult);
        this.scrollOffset = 0;
        this.updateRows();
    }

    static List<RecipeCandidate> computeMatches(List<RecipeCandidate> catalog, String query) {
        return computeMatches(catalog, query, null);
    }

    static List<RecipeCandidate> computeMatches(List<RecipeCandidate> catalog, String query, Identifier initialResult) {
        if (catalog == null) {
            return List.of();
        }
        // A viewer lookup must not collapse namespaces or punctuation via normal text search.
        if (initialResult != null && initialResult.toString().equals(query)) {
            return catalog.stream().filter(candidate -> query.equals(candidate.resultId()))
                    .sorted(Comparator.comparingLong(RecipeCandidate::displayId)).toList();
        }
        String needle = query.trim();
        if (needle.isEmpty()) {
            return catalog.stream().sorted(Comparator.comparing(RecipeCandidate::resultName)
                    .thenComparingLong(RecipeCandidate::displayId)).toList();
        }
        List<Scored> scored = new ArrayList<>();
        for (RecipeCandidate candidate : catalog) {
            int score = 0;
            for (String term : candidate.searchTerms()) {
                score = Math.max(score, SearchText.score(needle, term));
            }
            if (score > 0) {
                scored.add(new Scored(candidate, score));
            }
        }
        scored.sort(Comparator.comparingInt(Scored::score).reversed()
                .thenComparing(s -> s.candidate().resultName())
                .thenComparingLong(s -> s.candidate().displayId()));
        return scored.stream().map(Scored::candidate).toList();
    }

    private record Scored(RecipeCandidate candidate, int score) {
    }

    /** Keep the editor and its caret alive when searching or paging. Never expose stale results. */
    private void updateRows() {
        for (int row = 0; row < this.rows.size(); row++) {
            Button button = this.rows.get(row);
            int index = this.scrollOffset + row;
            button.visible = this.query.equals(this.submitted) && index < this.matches.size();
            if (!button.visible) continue;
            RecipeCandidate candidate = this.matches.get(index);
            String label = candidate.resultName() + " x" + candidate.resultCount() + "  [" + candidate.stationName() + "]  "
                    + (candidate.canCalculate() ? this.requirementSummary(candidate)
                    : Component.translatable("screen.silentvoicer.recipe_search.cannot_calculate").getString());
            String shown = this.shorten(label, button.getWidth() - 12);
            button.setMessage(Component.literal(shown));
            button.setTooltip(shown.equals(label) ? null : Tooltip.create(Component.literal(label)));
        }
    }

    private String requirementSummary(RecipeCandidate candidate) {
        var counts = new java.util.LinkedHashMap<String, Long>();
        for (RecipeCandidate.Requirement requirement : candidate.requirements()) {
            counts.merge(requirement.label(), requirement.perCraft(), (a, b) -> a + b);
        }
        return counts.entrySet().stream().map(e -> e.getKey() + "x" + e.getValue())
                .reduce((a, b) -> a + ", " + b).orElse("-");
    }

    private void openAmount(int row) {
        if (this.rows.get(row).visible) {
            RecipeCandidate candidate = this.matches.get(this.scrollOffset + row);
            this.minecraft.gui.setScreen(new RecipeAmountScreen(this, this.parent, candidate));
        }
    }

    static int visibleRows(int height) {
        return Math.max(1, (height - LIST_TOP - 44) / ROW_HEIGHT);
    }

    static int clampOffset(int offset, int total, int rows) {
        return Math.clamp(offset, 0, Math.max(0, total - rows));
    }

    private String shorten(String text, int maxWidth) {
        if (maxWidth <= 0 || this.font.width(text) <= maxWidth) {
            return text;
        }
        return this.font.plainSubstrByWidth(text, Math.max(0, maxWidth - 9)) + "...";
    }

    private boolean scroll(int delta) {
        int next = clampOffset(this.scrollOffset + delta, this.matches.size(), this.rows.size());
        if (next == this.scrollOffset || !this.query.equals(this.submitted)) {
            return false;
        }
        // A reused button must not receive Enter for a different recipe after a page change.
        if (this.rows.contains(this.getFocused())) this.setFocused(this.queryBox);
        this.scrollOffset = next;
        this.updateRows();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return scrollY != 0.0 && this.scroll(scrollY > 0.0 ? -1 : 1);
    }

    enum Shortcut {
        SEARCH, PREVIOUS, NEXT, PASS;

        static Shortcut resolve(KeyEvent event, boolean editing, boolean composing) {
            if (composing) return PASS;
            if (editing && event.isConfirmation()) return SEARCH;
            if (event.key() == InputConstants.KEY_PAGEUP) return PREVIOUS;
            if (event.key() == InputConstants.KEY_PAGEDOWN) return NEXT;
            return PASS;
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        switch (Shortcut.resolve(event, this.queryBox.isFocused(), this.composing)) {
            case SEARCH -> this.search();
            case PREVIOUS -> this.scroll(-this.rows.size());
            case NEXT -> this.scroll(this.rows.size());
            case PASS -> { return super.keyPressed(event); }
        }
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
        graphics.centeredText(this.font, this.title, this.width / 2, 12, TEXT_WHITE);
        if (this.catalog == null) {
            graphics.centeredText(this.font, Component.translatable("screen.silentvoicer.recipe_search.load_failed").getString(),
                    this.width / 2, 120, TEXT_DIM);
            return;
        }
        graphics.centeredText(this.font, this.shorten(Component.translatable(
                "screen.silentvoicer.recipe_search.prompt").getString(), this.width - 16), this.width / 2, 56, TEXT_DIM);
        if (!this.query.equals(this.submitted)) return;
        if (this.matches.isEmpty()) {
            graphics.centeredText(this.font, Component.translatable("screen.silentvoicer.recipe_search.none").getString(),
                    this.width / 2, LIST_TOP + 12, TEXT_DIM);
        } else {
            Component status = this.matches.size() > this.rows.size()
                    ? Component.translatable("screen.silentvoicer.picker.range", this.scrollOffset + 1,
                            this.scrollOffset + this.rows.size(), this.matches.size())
                    : Component.translatable("screen.silentvoicer.recipe_search.count", this.matches.size());
            FooterText.draw(graphics, this.font, status.getString(), this.width / 2, this.height - 43, TEXT_DIM);
        }
    }
}
