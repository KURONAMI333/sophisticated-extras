package com.kuronami.sophisticatedextras.controllerlist.client;

import com.kuronami.sophisticatedextras.controllerlist.ControllerListEntry;
import com.kuronami.sophisticatedextras.controllerlist.ControllerListMenu;
import com.kuronami.sophisticatedextras.controllerlist.net.ControllerListActionPayload;
import com.kuronami.sophisticatedextras.platform.Services;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.p3pp3rf1y.sophisticatedcore.util.CountAbbreviator;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * コントローラの合算一覧画面。
 *
 * <p>背景・升・ボタンは本体（sophisticatedcore）のチェスト画面と同じ部品を使う。
 * 検索欄は本体の SearchBox と同じく題名の行に置き、空の時は虫眼鏡だけに畳む。
 * スクロールバーは本体の一覧と同じ 6px 幅。プレイヤーの持ち物はバニラのスロット。
 */
public class ControllerListScreen extends net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<ControllerListMenu> {

    private static final ResourceLocation BACKGROUND =
            new ResourceLocation("sophisticatedcore", "textures/gui/storage_background_9.png");
    private static final ResourceLocation BACKGROUND_WIDER =
            new ResourceLocation("sophisticatedcore", "textures/gui/storage_background_9_wider.png");
    private static final ResourceLocation SLOTS_BACKGROUND =
            new ResourceLocation("sophisticatedcore", "textures/gui/slots_background.png");

    private static final int GRID_X = 8;
    private static final int GRID_Y = 18;
    private static final int CELL = 18;
    private static final int SEARCH_X = 7;
    private static final int SEARCH_Y = 5;
    private static final int SEARCH_HEIGHT = 10;
    private static final int SEARCH_MIN_WIDTH = 10;
    private static final int SEARCH_MAX_WIDTH = ControllerListMenu.IMAGE_WIDTH - 31 - 3 - SEARCH_X;
    private static final int SEARCH_ANIMATION_MS = 200;
    private static final int SEARCH_BACKGROUND = 0xFF777777;
    private static final int SEARCH_TEXT = 0xBBBBBB;
    private static final String MAGNIFYING_GLASS = "\uD83D\uDD0D";
    private static final int SORT_BUTTON_X = ControllerListMenu.IMAGE_WIDTH - 31;
    private static final int SORT_BUTTON_Y = 4;
    private static final int SCROLL_BAR_X = 169;
    private static final int SCROLL_BAR_Y = 17;
    private static final int SCROLL_BAR_WIDTH = 6;
    private static final int SCROLLER_MIN_HEIGHT = 32;

    // 本体の一覧はバニラの ScrollPanel をそのまま使い、バーは画像でなく平らな色で描く。
    private static final int SCROLL_TRACK_COLOR = 0xFF000000;
    private static final int SCROLL_THUMB_COLOR = 0xFF808080;
    private static final int SCROLL_THUMB_INNER_COLOR = 0xFFC0C0C0;
    /** 本体と同じ: 一覧が溢れる時だけ板を 6px 広げ、バーを板の内側に置く。 */
    private static final int WIDE_EXTRA = 6;
    /** 本体と同じ: 99 を超える個数は短縮表記を縮小フォントで描く。 */
    private static final int SPECIAL_COUNT_THRESHOLD = 99;

    private EditBox searchBox;
    private int searchBoxWidth = SEARCH_MIN_WIDTH;
    private int searchTargetWidth = SEARCH_MIN_WIDTH;
    private int searchAnimationFrom = SEARCH_MIN_WIDTH;
    private long searchAnimationStart;
    private ControllerListSortButton sortTypeButton;
    private ControllerListSortButton sortDirectionButton;
    private int scrollOffset;
    private boolean draggingScroll;

    public ControllerListScreen(ControllerListMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = ControllerListMenu.IMAGE_WIDTH;
        this.imageHeight = menu.imageHeight();
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = ControllerListMenu.PLAYER_SLOT_X;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        searchBox = new EditBox(font, leftPos + SEARCH_X + 1, topPos + SEARCH_Y + 1, SEARCH_MIN_WIDTH - 6, SEARCH_HEIGHT, Component.empty());
        searchBox.setBordered(false);
        searchBox.setTextColor(SEARCH_TEXT);
        searchBox.setMaxLength(100);
        searchBox.setResponder(text -> scrollOffset = 0);
        addRenderableWidget(searchBox);

        sortTypeButton = new ControllerListSortButton(leftPos + SORT_BUTTON_X, topPos + SORT_BUTTON_Y, () -> {
            ControllerListPrefs.cycleSortType();
            scrollOffset = 0;
            refreshSortButtons();
        });
        sortDirectionButton = new ControllerListSortButton(leftPos + SORT_BUTTON_X + 12, topPos + SORT_BUTTON_Y, () -> {
            ControllerListPrefs.toggleDirection();
            scrollOffset = 0;
            refreshSortButtons();
        });
        addRenderableWidget(sortTypeButton);
        addRenderableWidget(sortDirectionButton);
        refreshSortButtons();
    }

    private void refreshSortButtons() {
        int glyphColumn;
        int glyphRow;
        Component typeTooltip;
        switch (ControllerListPrefs.sortType()) {
            case NAME -> {
                glyphColumn = 2;
                glyphRow = 0;
                typeTooltip = Component.translatable("gui.sophisticatedextras.controller_list.sort.name");
            }
            case MOD -> {
                glyphColumn = 0;
                glyphRow = 1;
                typeTooltip = Component.translatable("gui.sophisticatedextras.controller_list.sort.mod");
            }
            default -> {
                glyphColumn = 3;
                glyphRow = 0;
                typeTooltip = Component.translatable("gui.sophisticatedextras.controller_list.sort.count");
            }
        }
        sortTypeButton.setGlyph(glyphColumn, glyphRow);
        sortTypeButton.setTooltip(Tooltip.create(typeTooltip));

        boolean ascending = ControllerListPrefs.ascending();
        sortDirectionButton.setGlyph(ascending ? 0 : 1, ascending ? 0 : 1);
        sortDirectionButton.setTooltip(Tooltip.create(Component.translatable(ascending
                ? "gui.sophisticatedextras.controller_list.sort.ascending"
                : "gui.sophisticatedextras.controller_list.sort.descending")));
    }

    private List<ControllerListEntry> displayEntries() {
        String query = searchBox == null ? "" : searchBox.getValue().trim().toLowerCase(Locale.ROOT);
        List<ControllerListEntry> result = new ArrayList<>();
        for (ControllerListEntry entry : menu.clientEntries()) {
            if (matches(entry, query)) {
                result.add(entry);
            }
        }
        Comparator<ControllerListEntry> base = switch (ControllerListPrefs.sortType()) {
            case NAME -> Comparator.comparing((ControllerListEntry e) -> e.template().getHoverName().getString().toLowerCase(Locale.ROOT));
            case MOD -> Comparator.comparing((ControllerListEntry e) -> modIdOf(e))
                    .thenComparing(e -> e.template().getHoverName().getString().toLowerCase(Locale.ROOT));
            case COUNT -> Comparator.comparingLong((ControllerListEntry e) -> e.count())
                    .thenComparing(e -> e.template().getHoverName().getString().toLowerCase(Locale.ROOT));
        };
        result.sort(ControllerListPrefs.ascending() ? base : base.reversed());
        return result;
    }

    private boolean matches(ControllerListEntry entry, String query) {
        if (query.isEmpty()) {
            return true;
        }
        if (query.startsWith("@")) {
            String modQuery = query.substring(1);
            if (modQuery.isEmpty()) {
                return true;
            }
            String modId = modIdOf(entry);
            if (modId.contains(modQuery)) {
                return true;
            }
            String modName = Services.MOD_NAMES.displayName(modId);
            return modName != null && modName.toLowerCase(Locale.ROOT).contains(modQuery);
        }
        return entry.template().getHoverName().getString().toLowerCase(Locale.ROOT).contains(query);
    }

    private static String modIdOf(ControllerListEntry entry) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(entry.template().getItem());
        return id == null ? "" : id.getNamespace();
    }

    private int maxScroll(List<ControllerListEntry> entries) {
        return Math.max(0, (entries.size() + ControllerListMenu.COLUMNS - 1) / ControllerListMenu.COLUMNS - menu.rows())
                * ControllerListMenu.COLUMNS;
    }

    private int clampScroll(List<ControllerListEntry> entries) {
        scrollOffset = Mth.clamp((scrollOffset / ControllerListMenu.COLUMNS) * ControllerListMenu.COLUMNS, 0, maxScroll(entries));
        return scrollOffset;
    }

    private boolean hasScrollBar(int totalEntries) {
        return totalEntries > menu.rows() * ControllerListMenu.COLUMNS;
    }

    private int scrollThumbHeight(int totalEntries) {
        int trackHeight = menu.rows() * CELL;
        int visible = menu.rows() * ControllerListMenu.COLUMNS;
        return Math.min(trackHeight, Math.max(SCROLLER_MIN_HEIGHT, trackHeight * visible / Math.max(visible, totalEntries)));
    }

    private void updateSearchBoxLayout() {
        int target = searchBox.isFocused() || !searchBox.getValue().isEmpty() ? SEARCH_MAX_WIDTH : SEARCH_MIN_WIDTH;
        long now = System.currentTimeMillis();
        if (target != searchTargetWidth) {
            searchAnimationFrom = searchBoxWidth;
            searchTargetWidth = target;
            searchAnimationStart = now;
        }
        if (searchBoxWidth != target) {
            float progress = Math.min(1.0f, (now - searchAnimationStart) / (float) SEARCH_ANIMATION_MS);
            float eased = progress < 0.5f
                    ? 4.0f * progress * progress * progress
                    : 1.0f - (float) Math.pow(-2.0f * progress + 2.0f, 3.0f) / 2.0f;
            searchBoxWidth = searchAnimationFrom + Math.round((target - searchAnimationFrom) * eased);
        }
        searchBox.setTextColor(searchBox.isFocused() ? 0xFFFFFF : SEARCH_TEXT);
        int x = leftPos + SEARCH_X + (SEARCH_MAX_WIDTH - searchBoxWidth);
        searchBox.setX(x + 1);
        searchBox.setY(topPos + SEARCH_Y + 1);
        searchBox.setWidth(Math.max(1, searchBoxWidth - 6));
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        updateSearchBoxLayout();
        List<ControllerListEntry> entries = displayEntries();
        boolean wider = hasScrollBar(entries.size());
        renderStorageBackground(graphics, leftPos, topPos,
                wider ? ControllerListMenu.IMAGE_WIDTH + WIDE_EXTRA : ControllerListMenu.IMAGE_WIDTH, imageHeight - 114,
                wider ? BACKGROUND_WIDER : BACKGROUND);
        graphics.blit(SLOTS_BACKGROUND, leftPos + 7, topPos + 17,
                0, 0, ControllerListMenu.COLUMNS * CELL, menu.rows() * CELL, 256, 256);

        int offset = clampScroll(entries);
        int visibleCells = menu.rows() * ControllerListMenu.COLUMNS;
        for (int i = 0; i < visibleCells; i++) {
            int index = offset + i;
            if (index >= entries.size()) {
                break;
            }
            ControllerListEntry entry = entries.get(index);
            int col = i % ControllerListMenu.COLUMNS;
            int row = i / ControllerListMenu.COLUMNS;
            int x = leftPos + GRID_X + col * CELL;
            int y = topPos + GRID_Y + row * CELL;
            ItemStack display = entry.template().copy();
            display.setCount((int) Math.min(entry.count(), Integer.MAX_VALUE));
            graphics.renderItem(display, x + 1, y + 1);
            if (entry.count() > SPECIAL_COUNT_THRESHOLD) {
                graphics.renderItemDecorations(font, display, x + 1, y + 1, "");
                renderSpecialCount(graphics, CountAbbreviator.abbreviate(display.getCount()), x + 1, y + 1);
            } else {
                graphics.renderItemDecorations(font, display, x + 1, y + 1, null);
            }
        }
        renderScrollbar(graphics, entries.size());
        renderSearchField(graphics);
    }

    /** 本体と同じ: 升の幅に収まるよう横に縮めて右下揃えで描く。 */
    private void renderSpecialCount(GuiGraphics graphics, String countText, int x, int y) {
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(0, 0, 200);
        float scale = Math.min(1.0f, 16.0f / font.width(countText));
        if (scale < 1.0f) {
            pose.scale(scale, scale, 1.0f);
        }
        graphics.drawString(font, countText,
                Math.round(((x + 17) - font.width(countText) * scale) / scale),
                Math.round((y + 9 + (1.0f / (scale * scale) - 1.0f)) / scale),
                0xFFFFFF, true);
        pose.popPose();
    }

    /** 本体の StorageGuiHelper と同じ3分割で背景を縦に伸ばす。 */
    private void renderStorageBackground(GuiGraphics graphics, int x, int y, int width, int height, ResourceLocation texture) {
        int half = Math.min(height / 2, 150);
        graphics.blit(texture, x, y, 0, 0, width, 17 + half, 256, 256);
        int middle = 0;
        if (height / 2 > 150) {
            middle = (height / 2 - 150) * 2;
            graphics.blit(texture, x, y + 17 + half, 0, 17, width, middle, 256, 256);
        }
        int bottomY = y + 17 + half + middle;
        int bottomTop = 256 - (97 + half);
        graphics.blit(texture, x, bottomY, 0, bottomTop, width, 256 - bottomTop, 256, 256);
    }

    /** 本体の SearchBox と同じ見た目: 灰色の帯に虫眼鏡だけを畳んで置く。 */
    private void renderSearchField(GuiGraphics graphics) {
        int x = leftPos + SEARCH_X + (SEARCH_MAX_WIDTH - searchBoxWidth);
        int y = topPos + SEARCH_Y;
        graphics.fill(x, y, x + searchBoxWidth, y + SEARCH_HEIGHT, SEARCH_BACKGROUND);
        if (searchBox.getValue().isEmpty() && !searchBox.isFocused()) {
            graphics.drawCenteredString(font, MAGNIFYING_GLASS,
                    searchBox.getX() + searchBox.getWidth() / 2 + 2, searchBox.getY(), SEARCH_TEXT);
        }
    }

    private void renderScrollbar(GuiGraphics graphics, int totalEntries) {
        if (!hasScrollBar(totalEntries)) {
            return;
        }
        int trackX = leftPos + SCROLL_BAR_X;
        int trackY = topPos + SCROLL_BAR_Y;
        int trackHeight = menu.rows() * CELL;
        int thumbHeight = scrollThumbHeight(totalEntries);
        int maxScroll = maxScroll(displayEntries());
        int thumbOffset = maxScroll <= 0 ? 0
                : (trackHeight - thumbHeight) * Math.min(scrollOffset, maxScroll) / maxScroll;
        graphics.fill(trackX, trackY, trackX + SCROLL_BAR_WIDTH, trackY + trackHeight, SCROLL_TRACK_COLOR);
        graphics.fill(trackX, trackY + thumbOffset, trackX + SCROLL_BAR_WIDTH, trackY + thumbOffset + thumbHeight, SCROLL_THUMB_COLOR);
        graphics.fill(trackX, trackY + thumbOffset, trackX + SCROLL_BAR_WIDTH - 1, trackY + thumbOffset + thumbHeight - 1, SCROLL_THUMB_INNER_COLOR);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        int searchLeft = leftPos + SEARCH_X + (SEARCH_MAX_WIDTH - searchBoxWidth);
        if (searchLeft >= leftPos + titleLabelX + font.width(title) + 4) {
            graphics.drawString(font, title, titleLabelX, titleLabelY, 0x404040, false);
        }
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int index = hoveredGridIndex(mouseX, mouseY);
        if (index >= 0) {
            List<ControllerListEntry> entries = displayEntries();
            if (index < entries.size()) {
                int col = index % ControllerListMenu.COLUMNS;
                int row = index / ControllerListMenu.COLUMNS;
                int x = leftPos + GRID_X + col * CELL;
                int y = topPos + GRID_Y + row * CELL;
                graphics.fill(x, y, x + CELL, y + CELL, 0x40FFFFFF);
                graphics.renderTooltip(font, entries.get(index).displayStack(), mouseX, mouseY);
            }
        }
    }

    private int hoveredGridIndex(double mouseX, double mouseY) {
        double gx = mouseX - leftPos - 7;
        double gy = mouseY - topPos - 17;
        if (gx < 0 || gy < 0) {
            return -1;
        }
        int col = (int) (gx / CELL);
        int row = (int) (gy / CELL);
        if (col >= ControllerListMenu.COLUMNS || row >= menu.rows()) {
            return -1;
        }
        return clampScroll(displayEntries()) + row * ControllerListMenu.COLUMNS + col;
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop, int mouseButton) {
        int effectiveWidth = this.imageWidth + (hasScrollBar(displayEntries().size()) ? WIDE_EXTRA : 0);
        return mouseX < guiLeft || mouseY < guiTop || mouseX >= guiLeft + effectiveWidth || mouseY >= guiTop + this.imageHeight;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isOverSearchField(mouseX, mouseY)) {
            searchBox.setFocused(true);
            setFocused(searchBox);
            super.mouseClicked(mouseX, mouseY, button);
            return true;
        }
        int gridIndex = hoveredGridIndex(mouseX, mouseY);
        if (gridIndex >= 0 && (button == 0 || button == 1)) {
            List<ControllerListEntry> entries = displayEntries();
            if (gridIndex < entries.size()) {
                ControllerListEntry entry = entries.get(gridIndex);
                ControllerListActionPayload.Action action;
                if (!menu.getCarried().isEmpty()) {
                    action = ControllerListActionPayload.Action.INSERT_CARRIED;
                } else if (hasShiftDown()) {
                    action = ControllerListActionPayload.Action.EXTRACT_TO_INVENTORY;
                } else if (button == 1) {
                    action = ControllerListActionPayload.Action.EXTRACT_HALF;
                } else {
                    action = ControllerListActionPayload.Action.EXTRACT_FULL;
                }
                Services.CONTROLLER_LIST_NETWORKING.sendAction(new ControllerListActionPayload(
                        menu.controllerPos(), action, entry.template().copy()));
                return true;
            }
        }
        double sx = mouseX - leftPos - SCROLL_BAR_X;
        double sy = mouseY - topPos - SCROLL_BAR_Y;
        int trackHeight = menu.rows() * CELL;
        if (hasScrollBar(displayEntries().size()) && sx >= 0 && sx < SCROLL_BAR_WIDTH && sy >= 0 && sy < trackHeight && button == 0) {
            draggingScroll = true;
            scrollToMouseY(sy);
            return true;
        }
        boolean handled = super.mouseClicked(mouseX, mouseY, button);
        if (searchBox != null && isOverPlayerSlots(mouseX, mouseY)) {
            searchBox.setFocused(true);
        }
        return handled;
    }

    private boolean isOverSearchField(double mouseX, double mouseY) {
        return mouseX >= leftPos + SEARCH_X && mouseX < leftPos + SEARCH_X + SEARCH_MAX_WIDTH
                && mouseY >= topPos + SEARCH_Y && mouseY < topPos + SEARCH_Y + SEARCH_HEIGHT;
    }

    private boolean isOverPlayerSlots(double mouseX, double mouseY) {
        double gx = mouseX - leftPos;
        double gy = mouseY - topPos;
        return gx >= ControllerListMenu.PLAYER_SLOT_X - 1 && gx < ControllerListMenu.PLAYER_SLOT_X + 9 * CELL
                && gy >= imageHeight - 82 - 1 && gy < imageHeight - 6;
    }

    private void scrollToMouseY(double relativeY) {
        List<ControllerListEntry> entries = displayEntries();
        int maxScroll = maxScroll(entries);
        if (maxScroll <= 0) {
            scrollOffset = 0;
            return;
        }
        int trackHeight = menu.rows() * CELL;
        int thumbHeight = scrollThumbHeight(entries.size());
        int thumbTop = (int) Math.max(0, Math.min(trackHeight - thumbHeight, relativeY - thumbHeight / 2.0));
        double ratio = thumbTop / (double) Math.max(1, trackHeight - thumbHeight);
        int maxRows = maxScroll / ControllerListMenu.COLUMNS;
        int row = (int) Math.round(ratio * maxRows);
        scrollOffset = Mth.clamp(row * ControllerListMenu.COLUMNS, 0, maxScroll);
        clampScroll(entries);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingScroll) {
            scrollToMouseY(mouseY - topPos - SCROLL_BAR_Y);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (draggingScroll && button == 0) {
            draggingScroll = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
        List<ControllerListEntry> entries = displayEntries();
        int delta = scrollY > 0 ? -ControllerListMenu.COLUMNS : ControllerListMenu.COLUMNS;
        scrollOffset = Math.max(0, Math.min(maxScroll(entries), scrollOffset + delta));
        return true;
    }

    @Override
    public ControllerListMenu getMenu() {
        return menu;
    }
}
