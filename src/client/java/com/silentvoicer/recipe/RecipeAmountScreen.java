package com.silentvoicer.recipe;

import com.silentvoicer.input.WheelController;
import com.silentvoicer.template.TemplateVariables;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class RecipeAmountScreen extends Screen {
    private static final int TEXT_WHITE = 0xFFFFFFFF;
    private static final int TEXT_DIM = 0xFFB0B0B0;
    private static final int TEXT_ERROR = 0xFFFF5555;
    static final int COUNT_Y = 68;
    static final int FULL_Y = COUNT_Y + 23;
    static final int STATUS_Y = FULL_Y + 24;
    private final RecipeSearchScreen parent;
    private final Screen inventoryParent;
    private final RecipeCandidate candidate;
    private EditBox amountBox;
    private String amountText = "1";
    private boolean countContainers = true;
    private boolean fullSearch;
    private Button containers;
    private Button recursive;
    private String error;

    public RecipeAmountScreen(RecipeSearchScreen parent, Screen inventoryParent, RecipeCandidate candidate) {
        super(Component.translatable("screen.silentvoicer.recipe_amount.title", candidate.resultName()));
        this.parent = parent;
        this.inventoryParent = inventoryParent;
        this.candidate = candidate;
    }

    @Override
    protected void init() {
        super.init();
        int cx = this.width / 2;
        this.amountBox = this.addRenderableWidget(new EditBox(this.font, cx - 60, 32, 120, 20,
                Component.translatable("screen.silentvoicer.recipe_amount.amount")));
        this.amountBox.setMaxLength(9);
        this.amountBox.setValue(this.amountText);
        this.amountBox.setResponder(value -> {
            this.amountText = value;
            this.error = null;
        });
        int width = Math.min(420, this.width - 24);
        int left = (this.width - width) / 2;
        this.containers = this.addRenderableWidget(Button.builder(this.containerLabel(), button -> {
            this.countContainers = !this.countContainers;
            if (!this.countContainers) this.fullSearch = false;
            this.updateOptions();
        }).bounds(left, COUNT_Y, width, 20).build());
        this.recursive = this.addRenderableWidget(Button.builder(this.fullSearchLabel(), button -> {
            this.fullSearch = !this.fullSearch;
            if (this.fullSearch) this.countContainers = true;
            this.updateOptions();
        }).bounds(left, FULL_Y, width, 20).build());
        this.recursive.active = this.countContainers;
        int backWidth = Math.min(120, width / 3);
        this.addRenderableWidget(Button.builder(Component.translatable("screen.silentvoicer.back"), button -> this.onClose())
                .bounds(left, this.height - 28, backWidth, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.silentvoicer.recipe_amount.confirm"),
                button -> this.confirm()).bounds(left + backWidth + 6, this.height - 28, width - backWidth - 6, 20).build());
    }

    @Override
    protected void setInitialFocus() {
        this.setInitialFocus(this.amountBox);
    }

    /** Toggle in place so keyboard focus stays on the button and the input keeps its caret. */
    private void updateOptions() {
        this.error = null;
        this.containers.setMessage(this.containerLabel());
        this.recursive.setMessage(this.fullSearchLabel());
        this.recursive.active = this.countContainers;
    }

    private Component containerLabel() {
        String key = this.countContainers ? "on" : "off";
        return Component.translatable("screen.silentvoicer.recipe_amount.count_containers." + key);
    }

    private Component fullSearchLabel() {
        String key = this.fullSearch ? "on" : "off";
        return Component.translatable("screen.silentvoicer.recipe_amount.full_search." + key).withStyle(ChatFormatting.RED);
    }

    private void confirm() {
        this.error = null;
        long wanted;
        try {
            wanted = Long.parseLong(this.amountText.trim());
            if (wanted < 1 || wanted > RecipePlanner.MAX_WANTED) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException e) {
            this.error = Component.translatable("screen.silentvoicer.recipe_amount.invalid", RecipePlanner.MAX_WANTED).getString();
            return;
        }
        if (!this.candidate.canCalculate()) {
            this.error = Component.translatable("screen.silentvoicer.recipe_amount.cannot_calculate").getString();
            return;
        }
        InventoryCounter.Counts counts = InventoryCounter.count(this.minecraft.player,
                new InventoryCounter.Options(this.countContainers, this.fullSearch));
        if (counts.truncated()) {
            this.error = Component.translatable("screen.silentvoicer.recipe_amount.truncated").getString();
            return;
        }
        RecipePlanner.Plan plan;
        try {
            plan = RecipePlanner.plan(this.candidate, wanted, counts.byItemId());
        } catch (IllegalArgumentException e) {
            this.error = e.getMessage();
            return;
        }
        TemplateVariables variables = TemplateVariables.capture(this.minecraft.player, null, ItemStack.EMPTY)
                .withValues(plan.variables());
        if (!WheelController.openRecipeWheel(this.minecraft, this.inventoryParent, variables)) {
            this.error = Component.translatable("screen.silentvoicer.recipe_amount.cannot_open_wheel").getString();
            return;
        }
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
        graphics.centeredText(this.font, this.fit(this.title), this.width / 2, 6, TEXT_WHITE);
        graphics.centeredText(this.font, Component.translatable("screen.silentvoicer.recipe_amount.amount").getString(),
                this.width / 2, 19, TEXT_DIM);
        graphics.centeredText(this.font, this.fit(Component.translatable("screen.silentvoicer.recipe_amount.target",
                this.candidate.resultCount(), this.candidate.resultName())), this.width / 2, 56, TEXT_DIM);
        int width = this.width - 20;
        List<FormattedCharSequence> warning = this.fullSearch ? this.font.split(Component.translatable(
                "screen.silentvoicer.recipe_amount.full_search_warning"), width) : List.of();
        List<FormattedCharSequence> errors = this.error == null ? List.of()
                : this.font.split(Component.literal(this.error), width);
        int lines = statusLines(this.height, this.font.lineHeight);
        int shown = Math.min(errors.size(), lines);
        for (int i = 0; i < Math.min(warning.size(), lines - shown); i++) {
            graphics.centeredText(this.font, warning.get(i), this.width / 2, STATUS_Y + i * this.font.lineHeight, TEXT_ERROR);
        }
        for (int i = 0; i < shown; i++) {
            graphics.centeredText(this.font, errors.get(i), this.width / 2,
                    this.height - 32 - (shown - i) * this.font.lineHeight, TEXT_ERROR);
        }
    }

    static int statusLines(int height, int lineHeight) {
        return Math.max(0, (height - 32 - STATUS_Y) / lineHeight);
    }

    private String fit(Component label) {
        String text = label.getString();
        int limit = this.width - 20;
        return this.font.width(text) <= limit ? text
                : this.font.plainSubstrByWidth(text, limit - this.font.width("...")) + "...";
    }
}
