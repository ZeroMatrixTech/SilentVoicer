package com.silentvoicer.recipe;

import com.silentvoicer.search.SearchText;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class RecipeSearchScreen extends Screen {
    private static final int TEXT_WHITE = 0xFFFFFFFF;
    private static final int TEXT_DIM = 0xFFB0B0B0;
    private static final int ROW_HEIGHT = 24;
    private final Screen parent;
    private List<RecipeCandidate> catalog;
    private List<RecipeCandidate> matches = List.of();
    private EditBox queryBox;
    private String query = "";
    private int scrollOffset;

    public RecipeSearchScreen(Screen parent) {
        super(Component.translatable("screen.silentvoicer.recipe_search.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();
        if (this.catalog == null && this.minecraft != null && this.minecraft.player instanceof LocalPlayer player
                && this.minecraft.level != null) {
            this.catalog = RecipeCatalog.all(player.getRecipeBook(), SlotDisplayContext.fromLevel(this.minecraft.level));
        }
        this.matches = this.computeMatches();
        int qw = Math.min(300, Math.max(160, this.width - 120));
        int qx = (this.width - qw - 80) / 2;
        this.queryBox = this.addRenderableWidget(new EditBox(this.font, qx, 32, qw, 20,
                Component.translatable("screen.silentvoicer.recipe_search.search_hint")));
        this.queryBox.setMaxLength(80);
        this.queryBox.setValue(this.query);
        this.queryBox.setResponder(value -> this.query = value);
        this.addRenderableWidget(Button.builder(Component.translatable("screen.silentvoicer.recipe_search.search"),
                button -> this.search()).bounds(qx + qw + 4, 32, 76, 20).build());
        this.scrollOffset = Math.max(0, Math.min(this.scrollOffset, Math.max(0, this.matches.size() - this.visibleRows())));
        this.buildRows();
        this.addRenderableWidget(Button.builder(Component.translatable("screen.silentvoicer.back"), button -> this.onClose())
                .bounds((this.width - 120) / 2, this.height - 28, 120, 20).build());
    }

    private void search() {
        this.query = this.queryBox == null ? "" : this.queryBox.getValue();
        this.scrollOffset = 0;
        this.rebuildWidgets();
    }

    private List<RecipeCandidate> computeMatches() {
        if (this.catalog == null) {
            return List.of();
        }
        String needle = this.query == null ? "" : this.query.trim();
        if (needle.isEmpty()) {
            return this.catalog.stream().sorted(Comparator.comparing(RecipeCandidate::resultName)
                    .thenComparingLong(RecipeCandidate::displayId)).toList();
        }
        List<Scored> scored = new ArrayList<>();
        for (RecipeCandidate candidate : this.catalog) {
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

    private void buildRows() {
        for (int row = 0; row < this.visibleRows(); row++) {
            int index = this.scrollOffset + row;
            if (index >= this.matches.size()) {
                break;
            }
            RecipeCandidate candidate = this.matches.get(index);
            String label = candidate.resultName() + " x" + candidate.resultCount() + "  [" + candidate.stationName() + "]  "
                    + (candidate.canCalculate() ? this.requirementSummary(candidate)
                    : Component.translatable("screen.silentvoicer.recipe_search.cannot_calculate").getString());
            label = this.shorten(label, this.width - 48);
            this.addRenderableWidget(Button.builder(Component.literal(label), button -> this.openAmount(candidate))
                    .bounds(20, this.listTop() + row * ROW_HEIGHT, this.width - 40, 20).build());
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

    private void openAmount(RecipeCandidate candidate) {
        this.minecraft.gui.setScreen(new RecipeAmountScreen(this, this.parent, candidate));
    }

    private int listTop() {
        return 76;
    }

    private int visibleRows() {
        return Math.max(1, (this.height - this.listTop() - 38) / ROW_HEIGHT);
    }

    private String shorten(String text, int maxWidth) {
        if (maxWidth <= 0 || this.font.width(text) <= maxWidth) {
            return text;
        }
        return this.font.plainSubstrByWidth(text, Math.max(0, maxWidth - 9)) + "...";
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY == 0.0) {
            return false;
        }
        int next = this.scrollOffset + (scrollY > 0.0 ? -1 : 1);
        next = Math.max(0, Math.min(Math.max(0, this.matches.size() - this.visibleRows()), next));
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
        graphics.centeredText(this.font, this.title, this.width / 2, 12, TEXT_WHITE);
        if (this.catalog == null) {
            graphics.centeredText(this.font, Component.translatable("screen.silentvoicer.recipe_search.load_failed").getString(),
                    this.width / 2, 120, TEXT_DIM);
            return;
        }
        if (this.query == null || this.query.trim().isEmpty()) {
            graphics.centeredText(this.font,
                    Component.translatable("screen.silentvoicer.recipe_search.prompt").getString(), this.width / 2, 58, TEXT_DIM);
        } else {
            graphics.centeredText(this.font, Component.translatable("screen.silentvoicer.recipe_search.count", this.matches.size()).getString(),
                    this.width / 2, 58, TEXT_DIM);
        }
        if (this.matches.isEmpty()) {
            graphics.centeredText(this.font, Component.translatable("screen.silentvoicer.recipe_search.none").getString(),
                    this.width / 2, this.listTop() + 12, TEXT_DIM);
        }
        if (this.matches.size() > this.visibleRows()) {
            String pos = (this.scrollOffset + 1) + "-" + Math.min(this.matches.size(), this.scrollOffset + this.visibleRows()) + "/" + this.matches.size();
            graphics.text(this.font, pos, this.width - 10 - this.font.width(pos), this.height - 40, TEXT_DIM);
        }
    }
}
