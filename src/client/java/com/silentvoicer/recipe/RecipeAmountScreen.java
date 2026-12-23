package com.silentvoicer.recipe;

import com.silentvoicer.input.WheelController;
import com.silentvoicer.template.TemplateVariables;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.Map;

public final class RecipeAmountScreen extends Screen {
    private static final int TEXT_WHITE = 0xFFFFFFFF;
    private static final int TEXT_DIM = 0xFFB0B0B0;
    private static final int TEXT_ERROR = 0xFFFF5555;
    private final RecipeSearchScreen parent;
    private final Screen inventoryParent;
    private final RecipeCandidate candidate;
    private EditBox amountBox;
    private String amountText = "1";
    private boolean countContainers = true;
    private boolean fullSearch;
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
        this.amountBox = this.addRenderableWidget(new EditBox(this.font, cx - 60, 56, 120, 20,
                Component.translatable("screen.silentvoicer.recipe_amount.amount")));
        this.amountBox.setMaxLength(9);
        this.amountBox.setValue(this.amountText);
        this.amountBox.setResponder(value -> this.amountText = value);
        this.addRenderableWidget(Button.builder(this.containerLabel(), button -> {
                    this.countContainers = !this.countContainers;
                    if (!this.countContainers) {
                        this.fullSearch = false;
                    }
                    this.rebuildWidgets();
                }).bounds(20, 94, this.width - 40, 20).build());
        Button search = this.addRenderableWidget(Button.builder(this.fullSearchLabel(), button -> {
                    this.fullSearch = !this.fullSearch;
                    if (this.fullSearch) {
                        this.countContainers = true;
                    }
                    this.rebuildWidgets();
                }).bounds(20, 118, this.width - 40, 20).build());
        search.active = this.countContainers;
        this.addRenderableWidget(Button.builder(Component.translatable("screen.silentvoicer.back"), button -> this.onClose())
                .bounds(cx - 124, this.height - 28, 120, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.silentvoicer.recipe_amount.confirm"),
                button -> this.confirm()).bounds(cx + 4, this.height - 28, 120, 20).build());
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
        graphics.centeredText(this.font, this.title, this.width / 2, 12, TEXT_WHITE);
        graphics.centeredText(this.font, Component.translatable("screen.silentvoicer.recipe_amount.amount").getString(),
                this.width / 2, 43, TEXT_DIM);
        graphics.centeredText(this.font, Component.translatable("screen.silentvoicer.recipe_amount.target",
                this.candidate.resultCount(), this.candidate.resultName()).getString(), this.width / 2, 80, TEXT_DIM);
        if (this.fullSearch) {
            String warning = Component.translatable("screen.silentvoicer.recipe_amount.full_search_warning").getString();
            int y = 144;
            for (String line : warning.split("\\n")) {
                graphics.centeredText(this.font, line, this.width / 2, y, TEXT_ERROR);
                y += 11;
            }
        }
        if (this.error != null) {
            graphics.centeredText(this.font, this.error, this.width / 2, this.height - 44, TEXT_ERROR);
        }
    }
}
