package com.silentvoicer.ui;

import com.silentvoicer.companion.CompanionClient;
import com.silentvoicer.config.ConfigManager;
import com.silentvoicer.config.Phrase;
import com.silentvoicer.config.PhraseCategory;
import com.silentvoicer.config.WheelContext;
import com.silentvoicer.input.WheelController;
import com.silentvoicer.template.PhraseRenderer;
import com.silentvoicer.chat.StyledMessageLinks;
import com.silentvoicer.template.TemplateVariables;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.sdl.SDLMouse;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

public final class WheelScreen extends Screen {
    private static final int ROW_HEIGHT = 24;
    private static final int ROW_CONTENT_HEIGHT = 22;
    private static final int TEXT_WHITE = 0xFFFFFFFF;
    private static final int TEXT_DIM = 0xFFB0B0B0;
    private static final int TEXT_ERROR = 0xFFFF5555;
    private static final int PLATE_BORDER = 0xFF4A4A4A;
    private static final int PLATE_NORMAL = 0xB31C1C1C;
    private static final int PLATE_HOVER = 0xC0355A82;
    private static final int SECTOR_BG_A_RGB = 0x1B2028;
    private static final int SECTOR_BG_B_RGB = 0x212730;
    private static final int SECTOR_EMPTY_RGB = 0x131418;
    private static final int CENTER_FILL_RGB = 0x181818;
    private static final int WHEEL_LINE = 0xFF9DA6B2;
    private static final int DIVIDER_GAP = 4;
    private static final int CANCEL_SLOT = 0; // bottom-left, next to the downward divider
    private static final int ALL_PHRASES_SLOT = 7; // bottom-right, next to the downward divider (only with 8+ phrases)
    private static final int[] PHRASE_SLOTS_NO_ALL = {1, 2, 3, 4, 5, 6, 7};
    private static final int[] PHRASE_SLOTS_WITH_ALL = {1, 2, 3, 4, 5, 6};

    private final Screen parentScreen;
    private final WheelContext context;
    private final List<Phrase> phrases;
    private final TemplateVariables variables;
    private final float initialHealth;
    private final boolean overlayMode;

    private final Consumer<String> sender;
    private boolean submitted;
    private boolean showingAll;
    private int scrollOffset;
    private String errorMessage;

    public WheelScreen(Screen parentScreen, WheelContext context, List<Phrase> phrases, TemplateVariables variables) {
        this(parentScreen, context, phrases, variables, false);
    }

    public WheelScreen(Screen parentScreen, WheelContext context, List<Phrase> phrases,
                       TemplateVariables variables, boolean overlayMode) {
        this(parentScreen, context, phrases, variables, overlayMode, Environment.current());
    }

    record Environment(Minecraft client, Font font, float health, Consumer<String> sender) {
        static Environment current() {
            Minecraft client = Minecraft.getInstance();
            return new Environment(client, client.font, client.player == null ? 0 : client.player.getHealth(),
                    CompanionClient.currentSender());
        }
    }

    WheelScreen(Screen parentScreen, WheelContext context, List<Phrase> phrases, TemplateVariables variables,
                boolean overlayMode, Environment environment) {
        super(environment.client(), environment.font(), Component.translatable("screen.silentvoicer.wheel"));
        this.parentScreen = parentScreen;
        this.context = context;
        this.phrases = phrases;
        this.variables = variables;
        this.initialHealth = environment.health();
        this.sender = environment.sender();
        this.overlayMode = overlayMode;
    }

    @Override
    protected void init() {
        super.init();
        if (!this.overlayMode) {
            this.warpPointerToCenter();
        }
    }

    private void warpPointerToCenter() {
        var window = this.minecraft.getWindow();
        SDLMouse.SDL_WarpMouseInWindow(window.handle(), window.getWidth() / 2.0F, window.getHeight() / 2.0F);
    }

    /** Sets up overlay mode on an already-active Screen without replacing it. */
    public void startOverlay(int width, int height) {
        this.width = width;
        this.height = height;
    }

    public void updateOverlaySize(int width, int height) {
        this.width = width;
        this.height = height;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        LocalPlayer player = this.minecraft.player;
        if (player == null) {
            this.minecraft.gui.setScreen(null);
            return;
        }
        if (this.shouldCancelForDamage(player)) {
            this.closeToParent();
        }
    }

    /** Called every client tick while this wheel is an overlay on the inventory screen. */
    public void tickOverlay() {
        LocalPlayer player = this.minecraft.player;
        if (player == null || this.shouldCancelForDamage(player)) {
            WheelController.clearInventoryOverlay(this);
        }
    }

    private boolean shouldCancelForDamage(LocalPlayer player) {
        return player.getHealth() <= 0.0F
                || (ConfigManager.get().cancelOnDamage && player.getHealth() < this.initialHealth);
    }

    @Override
    public void onClose() {
        this.closeToParent();
    }

    private void closeToParent() {
        if (this.overlayMode) {
            WheelController.clearInventoryOverlay(this);
        } else {
            this.minecraft.gui.setScreen(this.parentScreen);
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isEscape()) {
            if (this.showingAll) {
                this.showingAll = false;
                this.scrollOffset = 0;
                this.errorMessage = null;
            } else {
                this.closeToParent();
            }
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (this.submitted || event.button() != 1) {
            return true;
        }
        this.errorMessage = null;
        if (this.showingAll) {
            if (this.backRect().contains(event.x(), event.y())) {
                this.showingAll = false;
                this.scrollOffset = 0;
                return true;
            }
            int index = this.rowIndexAt(event.x(), event.y());
            if (index >= 0) {
                this.usePhrase(this.phrases.get(index));
            }
            return true;
        }
        int slot = this.slotAt(event.x(), event.y());
        if (slot == CANCEL_SLOT) {
            this.closeToParent();
            return true;
        }
        if (slot == ALL_PHRASES_SLOT && this.hasAllSlot()) {
            this.showingAll = true;
            this.scrollOffset = 0;
            return true;
        }
        int phraseIndex = this.phraseIndexForSector(slot);
        if (phraseIndex >= 0) {
            this.usePhrase(this.phrases.get(phraseIndex));
        }
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!this.showingAll || scrollY == 0.0) {
            return false;
        }
        int delta = scrollY > 0.0 ? -1 : 1;
        this.scrollOffset = Math.max(0, Math.min(this.maxScroll(), this.scrollOffset + delta));
        return true;
    }

    private void usePhrase(Phrase phrase) {
        String text;
        try {
            text = PhraseRenderer.render(phrase, this.variables);
        } catch (IllegalArgumentException e) {
            this.errorMessage = Component.translatable("screen.silentvoicer.phrase_render_failed",
                    String.valueOf(e.getMessage())).getString();
            return;
        }
        if (text.isBlank()) {
            this.errorMessage = Component.translatable("screen.silentvoicer.empty_after_variables").getString();
            return;
        }
        if (text.length() > SharedConstants.MAX_CHAT_LENGTH) {
            this.errorMessage = Component.translatable(
                    "screen.silentvoicer.too_long", text.length(), SharedConstants.MAX_CHAT_LENGTH).getString();
            return;
        }
        if (text.chars().anyMatch(Character::isISOControl)) {
            this.errorMessage = Component.translatable("screen.silentvoicer.companion.invalid").getString();
            return;
        }
        text = StyledMessageLinks.encodeIfStyled(text);
        if (text.length() > SharedConstants.MAX_CHAT_LENGTH) {
            this.errorMessage = Component.translatable(
                    "screen.silentvoicer.too_long", text.length(), SharedConstants.MAX_CHAT_LENGTH).getString();
            return;
        }
        this.submitted = true;
        if (this.overlayMode) {
            WheelController.clearInventoryOverlay(this);
        } else {
            this.minecraft.gui.setScreen(null);
        }
        this.sender.accept(text);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, this.width, this.height, this.backgroundTint());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        this.drawOverlayContents(graphics, mouseX, mouseY);
    }

    /** Renders this wheel on top of the still-active parent Screen. */
    public void renderOverlay(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.fill(0, 0, this.width, this.height, this.backgroundTint());
        this.drawOverlayContents(graphics, mouseX, mouseY);
    }

    private void drawOverlayContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (this.showingAll) {
            this.drawAllPhrases(graphics, mouseX, mouseY);
        } else {
            this.drawWheel(graphics, mouseX, mouseY);
        }
        this.drawFooterMessage(graphics);
    }

    private void drawWheel(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int cx = this.width / 2;
        int cy = this.height / 2;
        int cr = this.centerRadius();
        int radius = this.wheelRadius();
        int hovered = this.slotAt(mouseX, mouseY);

        this.drawSectorFills(graphics, hovered, radius);
        this.drawSectorLines(graphics, radius);

        this.drawRing(graphics, cx, cy, cr + 2, cr, WHEEL_LINE);
        this.drawDisc(graphics, cx, cy, cr, this.surfaceColor(CENTER_FILL_RGB));

        this.drawCenterTargetInfo(graphics, mouseX, mouseY, cx, cy, cr);

        for (int sector = 0; sector < 8; sector++) {
            if (sector == CANCEL_SLOT) {
                this.drawSectorLabel(graphics, sector,
                        Component.translatable("screen.silentvoicer.cancel").getString(),
                        new ItemStack(Items.BARRIER), sector == hovered);
            } else if (this.hasAllSlot() && sector == ALL_PHRASES_SLOT) {
                this.drawSectorLabel(graphics, sector,
                        Component.translatable("screen.silentvoicer.all_phrases", this.phrases.size()).getString(),
                        new ItemStack(Items.BOOK), sector == hovered);
            } else {
                int phraseIndex = this.phraseIndexForSector(sector);
                if (phraseIndex >= 0) {
                    Phrase phrase = this.phrases.get(phraseIndex);
                    this.drawSectorLabel(graphics, sector, phrase.displayName(),
                            this.resolveIcon(phrase.icon()), sector == hovered);
                }
            }
        }
    }

    /** Shows '当前选中' and the aimed target's (or selected inventory item's) name with a details tooltip. */
    private void drawCenterTargetInfo(GuiGraphicsExtractor graphics, int mouseX, int mouseY, int cx, int cy, int cr) {
        var variables = this.variables.asMap();
        int nameTop = cy - this.font.lineHeight - 1;
        int headingTop = nameTop - this.font.lineHeight - 1;
        graphics.centeredText(this.font,
                Component.translatable("screen.silentvoicer.current_context").getString(),
                cx, headingTop, TEXT_DIM);
        boolean inventory = this.context == WheelContext.INVENTORY;
        String name = variables.getOrDefault(inventory ? "item.name" : "target.name", "");
        if (inventory && name.isEmpty()) {
            name = variables.getOrDefault("recipe.result.name", "");
        }
        if (name.isEmpty()) {
            graphics.centeredText(this.font,
                    Component.translatable("screen.silentvoicer.no_target").getString(),
                    cx, nameTop, TEXT_DIM);
            return;
        }
        String shownName = this.shorten(name, cr * 2 - 8);
        int nameWidth = this.font.width(shownName);
        Component nameText = Component.literal(shownName)
                .withStyle(ChatFormatting.YELLOW, ChatFormatting.UNDERLINE);
        graphics.centeredText(this.font, nameText, cx, nameTop, TEXT_WHITE);
        Rect nameRect = new Rect(cx - nameWidth / 2, nameTop, nameWidth, this.font.lineHeight);
        if (nameRect.contains(mouseX, mouseY)) {
            if (inventory) {
                ItemStack item = this.variables.hoveredItemSnapshot();
                if (!item.isEmpty()) {
                    graphics.setTooltipForNextFrame(this.font, item, mouseX, mouseY);
                }
            } else {
                String coords = variables.getOrDefault("target.x", "") + ", "
                        + variables.getOrDefault("target.y", "") + ", "
                        + variables.getOrDefault("target.z", "");
                graphics.setComponentTooltipForNextFrame(this.font, List.of(
                        Component.literal(name),
                        Component.translatable("screen.silentvoicer.target_tooltip.kind",
                                variables.getOrDefault("target.kind", "")),
                        Component.translatable("screen.silentvoicer.target_tooltip.id",
                                variables.getOrDefault("target.id", "")),
                        Component.translatable("screen.silentvoicer.target_tooltip.coords", coords)
                ), mouseX, mouseY);
            }
        }
    }

    private void drawSectorFills(GuiGraphicsExtractor graphics, int hovered, int radius) {
        int cx = this.width / 2;
        int cy = this.height / 2;
        int centerRadius = this.centerRadius();
        for (int dy = -radius; dy <= radius; dy++) {
            int half = (int) Math.sqrt((double) radius * radius - (double) dy * dy);
            int left = cx - half;
            int right = cx + half;
            int centerHalf = -1;
            double centerOffsetY = dy + 0.5;
            double centerReach = (double) centerRadius * centerRadius - centerOffsetY * centerOffsetY;
            if (centerReach >= 0.0) {
                centerHalf = (int) Math.sqrt(centerReach);
            }
            double[] cuts = {
                    left, right, cx, cx + dy, cx - dy
            };
            Arrays.sort(cuts);
            for (int k = 0; k < cuts.length - 1; k++) {
                int x0 = Math.max(left, (int) Math.ceil(cuts[k]));
                int x1 = Math.min(right + 1, (int) Math.ceil(cuts[k + 1]));
                if (x1 <= x0) {
                    continue;
                }
                double midX = (x0 + x1 - 1) / 2.0 - cx;
                int index = this.sectorIndex(midX, dy);
                if (index < 0) {
                    continue;
                }
                boolean active = index == CANCEL_SLOT
                        || (this.hasAllSlot() && index == ALL_PHRASES_SLOT)
                        || this.phraseIndexForSector(index) >= 0;
                int color;
                if (!active) {
                    color = this.surfaceColor(SECTOR_EMPTY_RGB);
                } else if (index == hovered) {
                    color = PLATE_HOVER;
                } else {
                    color = this.surfaceColor((index & 1) == 0 ? SECTOR_BG_A_RGB : SECTOR_BG_B_RGB);
                }
                if (centerHalf < 0) {
                    graphics.fill(x0, cy + dy, x1, cy + dy + 1, color);
                } else {
                    // The selectable sector excludes the center hub, so its highlight must too.
                    int innerLeft = cx - centerHalf;
                    int innerRight = cx + centerHalf + 1;
                    if (x0 < innerLeft) {
                        graphics.fill(x0, cy + dy, Math.min(x1, innerLeft), cy + dy + 1, color);
                    }
                    if (x1 > innerRight) {
                        graphics.fill(Math.max(x0, innerRight), cy + dy, x1, cy + dy + 1, color);
                    }
                }
            }
        }
    }

    private void drawSectorLines(GuiGraphicsExtractor graphics, int radius) {
        int cx = this.width / 2;
        int cy = this.height / 2;
        int inner = this.centerRadius() + 2 + DIVIDER_GAP;
        int outer = radius - DIVIDER_GAP;
        for (int i = 0; i < 8; i++) {
            double angle = Math.toRadians(i * 45.0);
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            for (int d = inner; d <= outer; d++) {
                int x = cx + (int) Math.round(cos * d);
                int y = cy + (int) Math.round(sin * d);
                graphics.fill(x, y, x + 1, y + 1, WHEEL_LINE);
            }
        }
    }

    private void drawSectorLabel(GuiGraphicsExtractor graphics, int index, String label, ItemStack icon, boolean hovered) {
        double angle = Math.toRadians(112.5 + index * 45.0);
        int cx = this.width / 2;
        int cy = this.height / 2;
        int radius = this.wheelRadius();
        int textRadius = Math.round(radius * 0.72F);
        int textX = cx + (int) Math.round(Math.cos(angle) * textRadius);
        int textY = cy + (int) Math.round(Math.sin(angle) * textRadius) - this.font.lineHeight / 2;
        graphics.item(icon, textX - 8, textY - 17);
        int maxWidth = this.sectorLabelMaxWidth(angle, textRadius, radius);
        graphics.centeredText(this.font, this.shorten(label, maxWidth), textX, textY, hovered ? TEXT_WHITE : 0xFFE4E8ED);
    }

    /** Largest axis-aligned text width whose corners all remain inside the wedge and circle. */
    private int sectorLabelMaxWidth(double angle, int textRadius, int radius) {
        double centerX = Math.cos(angle) * textRadius;
        double centerY = Math.sin(angle) * textRadius;
        int low = 0;
        int high = 2 * radius;
        while (low < high) {
            int mid = low + (high - low + 1) / 2;
            if (this.labelFits(centerX, centerY, mid, angle, radius)) {
                low = mid;
            } else {
                high = mid - 1;
            }
        }
        return low;
    }

    private boolean labelFits(double centerX, double centerY, int width, double angle, int radius) {
        double halfWidth = width / 2.0;
        double halfHeight = this.font.lineHeight / 2.0;
        double outer = radius - 1.0;
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                double x = centerX + sx * halfWidth;
                double y = centerY + sy * halfHeight;
                if (x * x + y * y > outer * outer) {
                    return false;
                }
                double delta = Math.toDegrees(Math.atan2(y, x) - angle);
                delta = ((delta % 360.0) + 360.0) % 360.0;
                if (delta > 180.0) {
                    delta -= 360.0;
                }
                if (Math.abs(delta) > 22.0) {
                    return false;
                }
            }
        }
        return true;
    }

    private void drawAllPhrases(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        this.scrollOffset = Math.max(0, Math.min(this.maxScroll(), this.scrollOffset));
        int visible = this.visibleRows();
        graphics.centeredText(this.font,
                Component.translatable("screen.silentvoicer.all_phrases", this.phrases.size()).getString(),
                this.width / 2, 14, TEXT_WHITE);
        graphics.centeredText(this.font,
                Component.translatable(this.context.translationKey()).getString(),
                this.width / 2, 32, TEXT_DIM);
        this.drawBackButton(graphics, mouseX, mouseY);

        for (int row = 0; row < visible; row++) {
            int index = this.scrollOffset + row;
            if (index >= this.phrases.size()) {
                break;
            }
            Phrase phrase = this.phrases.get(index);
            Rect rect = this.rowRect(row);
            Rect categoryRect = this.drawPhrasePlate(graphics, rect, phrase, rect.contains(mouseX, mouseY));
            if (categoryRect.contains(mouseX, mouseY)) {
                this.showCategoryTooltip(graphics, phrase.category(), mouseX, mouseY);
            }
        }
        if (this.phrases.size() > visible) {
            this.drawScrollbar(graphics, visible);
        }
    }

    private void drawBackButton(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        Rect rect = this.backRect();
        this.drawPlate(graphics, rect, rect.contains(mouseX, mouseY));
        graphics.centeredText(this.font, Component.translatable("screen.silentvoicer.back").getString(),
                rect.x() + rect.w() / 2, rect.y() + (rect.h() - this.font.lineHeight) / 2, TEXT_WHITE);
    }

    private void drawScrollbar(GuiGraphicsExtractor graphics, int visible) {
        int trackHeight = visible * ROW_HEIGHT - 4;
        int x = this.rowLeft() + this.rowWidth() + 5;
        if (x + 3 >= this.width || trackHeight <= 0) {
            return;
        }
        graphics.fill(x, this.listTop(), x + 3, this.listTop() + trackHeight, 0x40000000);
        int thumbHeight = Math.max(10, Math.min(trackHeight, trackHeight * visible / Math.max(1, this.phrases.size())));
        int range = trackHeight - thumbHeight;
        int pos = this.maxScroll() == 0 ? 0 : range * this.scrollOffset / this.maxScroll();
        graphics.fill(x, this.listTop() + pos, x + 3, this.listTop() + pos + thumbHeight, 0xFFAAAAAA);
    }

    private void drawFooterMessage(GuiGraphicsExtractor graphics) {
        if (this.errorMessage != null) {
            graphics.centeredText(this.font, this.shorten(this.errorMessage, this.width - 24),
                    this.width / 2, this.height - 16, TEXT_ERROR);
        } else if (!this.showingAll && this.phrases.isEmpty()) {
            graphics.centeredText(this.font,
                    Component.translatable("screen.silentvoicer.no_available_phrases").getString(),
                    this.width / 2, this.height - 16, TEXT_DIM);
        } else if (this.showingAll && this.maxScroll() > 0) {
            graphics.centeredText(this.font,
                    Component.translatable("screen.silentvoicer.scroll_hint").getString(),
                    this.width / 2, this.height - 16, TEXT_DIM);
        }
    }

    /** Draws one phrase row and returns the category tag rectangle used for hover help. */
    private Rect drawPhrasePlate(GuiGraphicsExtractor graphics, Rect rect, Phrase phrase, boolean hovered) {
        this.drawPlate(graphics, rect, hovered);
        graphics.item(this.resolveIcon(phrase.icon()), rect.x() + 4, rect.y() + (rect.h() - 16) / 2);
        int textY = rect.y() + (rect.h() - this.font.lineHeight) / 2;
        String categoryLabel = "[" + Component.translatable(phrase.category().translationKey()).getString() + "]";
        int categoryWidth = this.font.width(categoryLabel);
        int categoryX = rect.x() + rect.w() - 8 - categoryWidth;
        graphics.text(this.font, categoryLabel, categoryX, textY, TEXT_DIM);
        int labelMaxWidth = Math.max(0, categoryX - 8 - (rect.x() + 24));
        graphics.text(this.font, this.shorten(phrase.displayName(), labelMaxWidth), rect.x() + 24, textY, TEXT_WHITE);
        return new Rect(categoryX, textY, categoryWidth, this.font.lineHeight);
    }

    /** Category explanations only: the target-name tooltip in the wheel hub is independent. */
    private void showCategoryTooltip(GuiGraphicsExtractor graphics, PhraseCategory category, int mouseX, int mouseY) {
        if (!ConfigManager.get().showCategoryTooltips) {
            return;
        }
        graphics.setComponentTooltipForNextFrame(this.font, List.of(
                Component.translatable(category.descriptionKey()),
                Component.translatable("screen.silentvoicer.phrase_category.tooltip_footer")
                        .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)
        ), mouseX, mouseY);
    }

    private void drawPlate(GuiGraphicsExtractor graphics, Rect rect, boolean hovered) {
        int border = hovered ? 0xFFFFFFFF : PLATE_BORDER;
        int fill = hovered ? PLATE_HOVER : PLATE_NORMAL;
        graphics.fill(rect.x() - 1, rect.y() - 1, rect.x() + rect.w() + 1, rect.y() + rect.h() + 1, border);
        graphics.fill(rect.x(), rect.y(), rect.x() + rect.w(), rect.y() + rect.h(), fill);
    }

    private void drawRing(GuiGraphicsExtractor graphics, int cx, int cy, int outer, int inner, int color) {
        for (int dy = -outer; dy < outer; dy++) {
            double offsetY = dy + 0.5;
            int outerHalf = (int) Math.sqrt((double) outer * outer - offsetY * offsetY);
            double innerReach = (double) inner * inner - offsetY * offsetY;
            if (innerReach <= 0.0) {
                graphics.fill(cx - outerHalf, cy + dy, cx + outerHalf + 1, cy + dy + 1, color);
            } else {
                int innerHalf = (int) Math.sqrt(innerReach);
                graphics.fill(cx - outerHalf, cy + dy, cx - innerHalf, cy + dy + 1, color);
                graphics.fill(cx + innerHalf + 1, cy + dy, cx + outerHalf + 1, cy + dy + 1, color);
            }
        }
    }

    private void drawDisc(GuiGraphicsExtractor graphics, int cx, int cy, int radius, int color) {
        int radiusSquared = radius * radius;
        for (int dy = -radius; dy < radius; dy++) {
            double offsetY = dy + 0.5;
            int dx = (int) Math.sqrt((double) radiusSquared - offsetY * offsetY);
            graphics.fill(cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, color);
        }
    }

    private ItemStack resolveIcon(String iconId) {
        Identifier id = Identifier.tryParse(iconId);
        if (id != null && BuiltInRegistries.ITEM.containsKey(id)) {
            return new ItemStack(BuiltInRegistries.ITEM.getValue(id));
        }
        return new ItemStack(Items.PAPER);
    }

    private String shorten(String text, int maxWidth) {
        if (maxWidth <= 0) {
            return "";
        }
        if (this.font.width(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "…";
        int remaining = maxWidth - this.font.width(ellipsis);
        if (remaining <= 0) {
            return ellipsis;
        }
        return this.font.plainSubstrByWidth(text, remaining) + ellipsis;
    }

    private int centerRadius() {
        return Math.max(29, Math.min(37, Math.round(Math.min(this.width, this.height) * 0.155F) - 1));
    }

    private int wheelRadius() {
        return Math.round(Math.min(this.width, this.height) * 0.34F);
    }

    private int backgroundTint() {
        int opacity = switch (this.context) {
            case WORLD -> ConfigManager.get().worldBackdropOpacity;
            case INVENTORY -> ConfigManager.get().inventoryBackdropOpacity;
        };
        opacity = Math.max(0, Math.min(100, opacity));
        return Math.round(opacity * 255.0F / 100.0F) << 24;
    }

    private int surfaceAlpha() {
        int opacity = switch (this.context) {
            case WORLD -> ConfigManager.get().worldSurfaceOpacity;
            case INVENTORY -> ConfigManager.get().inventorySurfaceOpacity;
        };
        opacity = Math.max(0, Math.min(100, opacity));
        return Math.round(opacity * 255.0F / 100.0F);
    }

    private int surfaceColor(int rgb) {
        return (this.surfaceAlpha() << 24) | (rgb & 0xFFFFFF);
    }

    private int sectorIndex(double dx, double dy) {
        if (dx == 0.0 && dy == 0.0) {
            return -1;
        }
        double shifted = (Math.toDegrees(Math.atan2(dy, dx)) + 90.0) % 360.0;
        if (shifted < 0.0) {
            shifted += 360.0;
        }
        // Slot 0 is bottom-left (the cancel slot); numbering continues clockwise from it.
        return ((int) (shifted / 45.0) + 4) % 8;
    }

    private Rect backRect() {
        String label = Component.translatable("screen.silentvoicer.back").getString();
        return new Rect(12, 12, this.font.width(label) + 16, 18);
    }

    private boolean hasAllSlot() {
        return this.phrases.size() >= 8;
    }

    private int directPhraseCount() {
        return this.hasAllSlot() ? 6 : this.phrases.size();
    }

    /** Phrase index for a sector in clockwise order, skipping the fixed cancel and all-phrases slots. */
    private int phraseIndexForSector(int sector) {
        int[] order = this.hasAllSlot() ? PHRASE_SLOTS_WITH_ALL : PHRASE_SLOTS_NO_ALL;
        for (int index = 0; index < order.length; index++) {
            if (order[index] == sector) {
                return index < this.directPhraseCount() ? index : -1;
            }
        }
        return -1;
    }

    private int slotAt(double mouseX, double mouseY) {
        double dx = mouseX - this.width / 2.0;
        double dy = mouseY - this.height / 2.0;
        double distanceSquared = dx * dx + dy * dy;
        double outer = this.wheelRadius();
        double inner = this.centerRadius();
        if (distanceSquared > outer * outer || distanceSquared < inner * inner) {
            return -1;
        }
        int index = this.sectorIndex(dx, dy);
        if (index < 0) {
            return -1;
        }
        if (index == CANCEL_SLOT || (this.hasAllSlot() && index == ALL_PHRASES_SLOT)
                || this.phraseIndexForSector(index) >= 0) {
            return index;
        }
        return -1;
    }

    private int rowWidth() {
        return Math.min(400, this.width - 40);
    }

    private int rowLeft() {
        return (this.width - this.rowWidth()) / 2;
    }

    private int listTop() {
        return 58;
    }

    private int listBottom() {
        return this.height - 32;
    }

    private int visibleRows() {
        return Math.max(1, (this.listBottom() - this.listTop()) / ROW_HEIGHT);
    }

    private int maxScroll() {
        return Math.max(0, this.phrases.size() - this.visibleRows());
    }

    private Rect rowRect(int visibleIndex) {
        return new Rect(this.rowLeft(), this.listTop() + visibleIndex * ROW_HEIGHT, this.rowWidth(), ROW_CONTENT_HEIGHT);
    }

    private int rowIndexAt(double mouseX, double mouseY) {
        for (int row = 0; row < this.visibleRows(); row++) {
            int index = this.scrollOffset + row;
            if (index >= this.phrases.size()) {
                break;
            }
            if (this.rowRect(row).contains(mouseX, mouseY)) {
                return index;
            }
        }
        return -1;
    }

    private record Rect(int x, int y, int w, int h) {
        boolean contains(double px, double py) {
            return px >= this.x && px < this.x + this.w && py >= this.y && py < this.y + this.h;
        }
    }
}
