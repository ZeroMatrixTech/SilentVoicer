package com.silentvoicer.ui;

import com.silentvoicer.config.ConfigManager;
import com.silentvoicer.config.Phrase;
import com.silentvoicer.config.WheelContext;
import com.silentvoicer.input.WheelController;
import net.minecraft.SharedConstants;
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

public final class WheelScreen extends Screen {
    private static final int ROW_HEIGHT = 24;
    private static final int ROW_CONTENT_HEIGHT = 22;
    private static final int TEXT_WHITE = 0xFFFFFFFF;
    private static final int TEXT_DIM = 0xFFB0B0B0;
    private static final int TEXT_ERROR = 0xFFFF5555;
    private static final int PLATE_BORDER = 0xFF4A4A4A;
    private static final int PLATE_NORMAL = 0xD01C1C1C;
    private static final int PLATE_HOVER = 0xD0355A82;
    private static final int CENTER_FILL = 0xE0181818;
    private static final int CENTER_BORDER = 0xFF565656;
    private static final int SECTOR_BORDER = 0xFF5E6874;
    private static final int SECTOR_LINE = 0xFF9DA6B2;
    private static final int SECTOR_BG_A = 0xD01B2028;
    private static final int SECTOR_BG_B = 0xD0212730;
    private static final int SECTOR_EMPTY = 0xC0131418;
    private static final double[] SECTOR_BOUNDARY_TANGENTS = {
            Math.tan(Math.toRadians(22.5)),
            Math.tan(Math.toRadians(67.5)),
            Math.tan(Math.toRadians(112.5)),
            Math.tan(Math.toRadians(157.5))
    };

    private final Screen parentScreen;
    private final WheelContext context;
    private final List<Phrase> phrases;
    private final float initialHealth;
    private final boolean overlayMode;

    private boolean showingAll;
    private int scrollOffset;
    private String errorMessage;

    public WheelScreen(Screen parentScreen, WheelContext context, List<Phrase> phrases) {
        this(parentScreen, context, phrases, false);
    }

    public WheelScreen(Screen parentScreen, WheelContext context, List<Phrase> phrases, boolean overlayMode) {
        super(Component.translatable("screen.silentvoicer.wheel"));
        this.parentScreen = parentScreen;
        this.context = context;
        this.phrases = phrases;
        LocalPlayer player = this.minecraft.player;
        this.initialHealth = player != null ? player.getHealth() : 0.0F;
        this.overlayMode = overlayMode;
    }

    @Override
    protected void init() {
        super.init();
        this.warpPointerToCenter();
    }

    private void warpPointerToCenter() {
        var window = this.minecraft.getWindow();
        SDLMouse.SDL_WarpMouseInWindow(window.handle(), window.getWidth() / 2.0F, window.getHeight() / 2.0F);
    }

    /** Sets up overlay mode on an already-active Screen without replacing it. */
    public void startOverlay(int width, int height) {
        this.width = width;
        this.height = height;
        this.warpPointerToCenter();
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
        if (event.button() != 1) {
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
        if (this.cancelRect().contains(event.x(), event.y())) {
            this.closeToParent();
            return true;
        }
        int slot = this.slotAt(event.x(), event.y());
        if (slot >= 0) {
            if (this.hasAllSlot() && slot == 7) {
                this.showingAll = true;
                this.scrollOffset = 0;
                return true;
            }
            if (slot < this.directPhraseCount()) {
                this.usePhrase(this.phrases.get(slot));
            }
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
        String text = phrase.template();
        if (text.length() > SharedConstants.MAX_CHAT_LENGTH) {
            this.errorMessage = Component.translatable(
                    "screen.silentvoicer.too_long", text.length(), SharedConstants.MAX_CHAT_LENGTH).getString();
            return;
        }
        LocalPlayer player = this.minecraft.player;
        if (player == null) {
            return;
        }
        if (this.overlayMode) {
            WheelController.clearInventoryOverlay(this);
        } else {
            this.minecraft.gui.setScreen(null);
        }
        player.connection.sendChat(text);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, this.width, this.height, 0xA0000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        this.drawOverlayContents(graphics, mouseX, mouseY);
    }

    /** Renders this wheel on top of the still-active parent Screen. */
    public void renderOverlay(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.fill(0, 0, this.width, this.height, 0xA0000000);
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

        this.drawDisc(graphics, cx, cy, radius, SECTOR_BORDER);
        this.drawSectorFills(graphics, hovered, radius - 2);
        this.drawSectorLines(graphics, radius);

        this.drawDisc(graphics, cx, cy, cr + 2, CENTER_BORDER);
        this.drawDisc(graphics, cx, cy, cr, CENTER_FILL);

        graphics.centeredText(this.font,
                Component.translatable("screen.silentvoicer.current_context").getString(),
                cx, cy - 30, TEXT_DIM);
        graphics.centeredText(this.font,
                this.shorten(Component.translatable(this.context.translationKey()).getString(), cr * 2 - 8),
                cx, cy - 17, TEXT_WHITE);

        Rect cancel = this.cancelRect();
        this.drawPlate(graphics, cancel, cancel.contains(mouseX, mouseY));
        graphics.centeredText(this.font,
                Component.translatable("screen.silentvoicer.cancel").getString(),
                cx, cancel.y() + (cancel.h() - this.font.lineHeight) / 2, TEXT_WHITE);

        int direct = this.directPhraseCount();
        boolean hasAll = this.hasAllSlot();
        for (int i = 0; i < 8; i++) {
            if (i < direct) {
                Phrase phrase = this.phrases.get(i);
                this.drawSectorLabel(graphics, i, phrase.displayName(), this.resolveIcon(phrase.icon()), i == hovered);
            } else if (hasAll && i == 7) {
                String label = Component.translatable("screen.silentvoicer.all_phrases_short", this.phrases.size()).getString();
                this.drawSectorLabel(graphics, i, label, new ItemStack(Items.BOOK), i == hovered);
            }
        }
    }

    private void drawSectorFills(GuiGraphicsExtractor graphics, int hovered, int radius) {
        int cx = this.width / 2;
        int cy = this.height / 2;
        int direct = this.directPhraseCount();
        boolean hasAll = this.hasAllSlot();
        for (int dy = -radius; dy <= radius; dy++) {
            int half = (int) Math.sqrt((double) radius * radius - (double) dy * dy);
            int left = cx - half;
            int right = cx + half;
            double[] cuts = {
                    left, right,
                    cx + dy / SECTOR_BOUNDARY_TANGENTS[0],
                    cx + dy / SECTOR_BOUNDARY_TANGENTS[1],
                    cx + dy / SECTOR_BOUNDARY_TANGENTS[2],
                    cx + dy / SECTOR_BOUNDARY_TANGENTS[3]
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
                boolean active = index < direct || (hasAll && index == 7);
                int color;
                if (!active) {
                    color = SECTOR_EMPTY;
                } else if (index == hovered) {
                    color = PLATE_HOVER;
                } else {
                    color = (index & 1) == 0 ? SECTOR_BG_A : SECTOR_BG_B;
                }
                graphics.fill(x0, cy + dy, x1, cy + dy + 1, color);
            }
        }
    }

    private void drawSectorLines(GuiGraphicsExtractor graphics, int radius) {
        int cx = this.width / 2;
        int cy = this.height / 2;
        for (double degrees : new double[] {22.5, 67.5, 112.5, 157.5}) {
            double angle = Math.toRadians(degrees);
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            for (int d = -radius; d <= radius; d++) {
                int x = cx + (int) Math.round(cos * d);
                int y = cy + (int) Math.round(sin * d);
                graphics.fill(x, y, x + 1, y + 1, SECTOR_LINE);
            }
        }
    }

    private void drawSectorLabel(GuiGraphicsExtractor graphics, int index, String label, ItemStack icon, boolean hovered) {
        double angle = Math.toRadians(-90.0 + index * 45.0);
        int cx = this.width / 2;
        int cy = this.height / 2;
        int radius = this.wheelRadius();
        int textRadius = this.sectorTextRadius(index, radius);
        int textX = cx + (int) Math.round(Math.cos(angle) * textRadius);
        int textY = cy + (int) Math.round(Math.sin(angle) * textRadius) - this.font.lineHeight / 2;
        int iconX;
        int iconY;
        if (index == 2 || index == 6) {
            iconX = textX - 8;
            iconY = textY - 17;
        } else {
            int iconRadius = Math.round(radius * ((index & 1) == 1 ? 0.56F : 0.65F));
            iconX = cx + (int) Math.round(Math.cos(angle) * iconRadius) - 8;
            iconY = cy + (int) Math.round(Math.sin(angle) * iconRadius) - 8;
        }
        graphics.item(icon, iconX, iconY);
        int maxWidth = this.sectorLabelMaxWidth(index, radius, textRadius);
        graphics.centeredText(this.font, this.shorten(label, maxWidth), textX, textY, hovered ? TEXT_WHITE : 0xFFE4E8ED);
    }

    private int sectorTextRadius(int index, int radius) {
        if (index == 2 || index == 6) {
            return Math.round(radius * 0.70F);
        }
        return Math.round(radius * ((index & 1) == 1 ? 0.76F : 0.835F));
    }

    /** Maximum text width that keeps the label inside its wedge and circle. */
    private int sectorLabelMaxWidth(int index, int radius, int textRadius) {
        double halfLineHeight = this.font.lineHeight / 2.0;
        double maximum;
        if (index == 2 || index == 6) {
            maximum = 2.0 * (radius - 2.0 - textRadius);
        } else if ((index & 1) == 1) {
            double diagonal = textRadius / Math.sqrt(2.0);
            double reach = radius - halfLineHeight;
            double inner = reach * reach - (diagonal + halfLineHeight) * (diagonal + halfLineHeight);
            maximum = inner <= 0.0 ? 0.0 : 2.0 * (Math.sqrt(inner) - diagonal) - 1.0;
        } else {
            maximum = 2.0 * (textRadius - halfLineHeight) * Math.tan(Math.toRadians(22.5)) * 0.95;
        }
        return Math.max(20, (int) Math.floor(maximum));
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
            this.drawPhrasePlate(graphics, rect, phrase.displayName(), phrase.icon(), rect.contains(mouseX, mouseY));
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
        } else if (this.showingAll && this.maxScroll() > 0) {
            graphics.centeredText(this.font,
                    Component.translatable("screen.silentvoicer.scroll_hint").getString(),
                    this.width / 2, this.height - 16, TEXT_DIM);
        }
    }

    private void drawPhrasePlate(GuiGraphicsExtractor graphics, Rect rect, String label, String iconId, boolean hovered) {
        this.drawPlate(graphics, rect, hovered);
        graphics.item(this.resolveIcon(iconId), rect.x() + 4, rect.y() + (rect.h() - 16) / 2);
        graphics.text(this.font, this.shorten(label, rect.w() - 28), rect.x() + 24,
                rect.y() + (rect.h() - this.font.lineHeight) / 2, TEXT_WHITE);
    }

    private void drawPlate(GuiGraphicsExtractor graphics, Rect rect, boolean hovered) {
        int border = hovered ? 0xFFFFFFFF : PLATE_BORDER;
        int fill = hovered ? PLATE_HOVER : PLATE_NORMAL;
        graphics.fill(rect.x() - 1, rect.y() - 1, rect.x() + rect.w() + 1, rect.y() + rect.h() + 1, border);
        graphics.fill(rect.x(), rect.y(), rect.x() + rect.w(), rect.y() + rect.h(), fill);
    }

    private void drawDisc(GuiGraphicsExtractor graphics, int cx, int cy, int radius, int color) {
        int radiusSquared = radius * radius;
        for (int dy = -radius; dy <= radius; dy++) {
            int dx = (int) Math.sqrt((double) (radiusSquared - dy * dy));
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
        return Math.max(34, Math.min(48, Math.round(Math.min(this.width, this.height) * 0.17F)));
    }

    private int wheelRadius() {
        return Math.round(Math.min(this.width, this.height) * 0.42F);
    }

    private int sectorIndex(double dx, double dy) {
        if (dx == 0.0 && dy == 0.0) {
            return -1;
        }
        double shifted = (Math.toDegrees(Math.atan2(dy, dx)) + 90.0 + 22.5) % 360.0;
        if (shifted < 0.0) {
            shifted += 360.0;
        }
        return (int) (shifted / 45.0) % 8;
    }

    private Rect cancelRect() {
        String label = Component.translatable("screen.silentvoicer.cancel").getString();
        int w = Math.max(40, this.font.width(label) + 12);
        return new Rect(this.width / 2 - w / 2, this.height / 2 + 2, w, 16);
    }

    private Rect backRect() {
        String label = Component.translatable("screen.silentvoicer.back").getString();
        return new Rect(12, 12, this.font.width(label) + 16, 18);
    }

    private boolean hasAllSlot() {
        return this.phrases.size() > 8;
    }

    private int directPhraseCount() {
        return this.hasAllSlot() ? 7 : Math.min(this.phrases.size(), 8);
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
        if (index < this.directPhraseCount() || (this.hasAllSlot() && index == 7)) {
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
