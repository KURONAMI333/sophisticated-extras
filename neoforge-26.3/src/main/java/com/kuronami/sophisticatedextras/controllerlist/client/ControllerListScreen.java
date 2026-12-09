package com.kuronami.sophisticatedextras.controllerlist.client;

import com.kuronami.sophisticatedextras.controllerlist.ControllerListEntry;
import com.kuronami.sophisticatedextras.controllerlist.ControllerListMenu;
import com.kuronami.sophisticatedextras.controllerlist.net.ControllerListActionPayload;
import com.kuronami.sophisticatedextras.platform.Services;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.AbstractContainerMenu;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * コントローラの合算一覧画面。
 *
 * <p>背景は本体の {@code storage_background_9_wider.png} を本体と同じ3分割で縦に伸ばし、
 * 下の板だけ左端をそろえて描く。検索欄はバニラの creative 検索タブの欄の絵の上に枠なしの
 * EditBox を置く。升は本体の {@code slots_background.png}、スクロールバーはバニラの
 * creative の溝と scroller。プレイヤーの持ち物はバニラのスロット（メニュー側が置く）。
 */
public class ControllerListScreen extends net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<ControllerListMenu> {

    private static final Identifier BACKGROUND =
            Identifier.fromNamespaceAndPath("sophisticatedcore", "textures/gui/storage_background_9_wider.png");
    private static final Identifier SLOTS_BACKGROUND =
            Identifier.fromNamespaceAndPath("sophisticatedcore", "textures/gui/slots_background.png");
    private static final Identifier SEARCH_TAB =
            Identifier.withDefaultNamespace("textures/gui/container/creative_inventory/tab_item_search.png");
    private static final Identifier SCROLLER_SPRITE =
            Identifier.withDefaultNamespace("container/creative_inventory/scroller");

    private static final int GRID_X = 8;
    private static final int GRID_Y = 18;
    private static final int CELL = 18;
    private static final int SEARCH_FIELD_X = 62;
    private static final int SEARCH_FIELD_Y = 4;
    private static final int SEARCH_FIELD_WIDTH = 86;
    private static final int SEARCH_FIELD_HEIGHT = 12;
    private static final int SCROLL_BAR_X = 169;
    private static final int SCROLL_BAR_Y = 18;
    private static final int SCROLLER_HEIGHT = 15;

    private EditBox searchBox;
    private ControllerListSortButton sortTypeButton;
    private ControllerListSortButton sortDirectionButton;
    private int scrollOffset;
    private boolean draggingScroll;

    public ControllerListScreen(ControllerListMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, ControllerListMenu.IMAGE_WIDTH, menu.imageHeight());
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = ControllerListMenu.PLAYER_SLOT_X;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        // バニラのクリエイティブ検索と同じく、欄の絵の上に枠なしで置く（文字位置は欄の左上から +3,+2）。
        searchBox = new EditBox(font, leftPos + SEARCH_FIELD_X + 3, topPos + SEARCH_FIELD_Y + 2, 80, 9, Component.empty());
        searchBox.setBordered(false);
        searchBox.setTextColor(0xFFFFFFFF);
        searchBox.setMaxLength(100);
        searchBox.setResponder(text -> scrollOffset = 0);
        addRenderableWidget(searchBox);
        searchBox.setFocused(true);

        sortTypeButton = new ControllerListSortButton(leftPos + 151, topPos + 5, () -> {
            ControllerListPrefs.cycleSortType();
            scrollOffset = 0;
            refreshSortButtons();
        });
        sortDirectionButton = new ControllerListSortButton(leftPos + 163, topPos + 5, () -> {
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
        sortDirectionButton.setGlyph(ascending ? 3 : 1, 1);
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
        Identifier id = BuiltInRegistries.ITEM.getKey(entry.template().getItem());
        return id == null ? "" : id.getNamespace();
    }

    private int maxScroll(List<ControllerListEntry> entries) {
        return Math.max(0, entries.size() - menu.rows() * ControllerListMenu.COLUMNS);
    }

    private int clampScroll(List<ControllerListEntry> entries) {
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll(entries)));
        return scrollOffset;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        renderStorageBackground(graphics, leftPos, topPos, ControllerListMenu.IMAGE_WIDTH, imageHeight - 114);
        renderSearchField(graphics);
        // 升は本体の slots_background から (7,17) に敷く。
        int visibleCells = menu.rows() * ControllerListMenu.COLUMNS;
        for (int i = 0; i < visibleCells; i++) {
            int col = i % ControllerListMenu.COLUMNS;
            int row = i / ControllerListMenu.COLUMNS;
            graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, SLOTS_BACKGROUND, leftPos + 7 + col * CELL, topPos + 17 + row * CELL, 0, 0, CELL, CELL, 256, 256);
        }

        List<ControllerListEntry> entries = displayEntries();
        int offset = clampScroll(entries);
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
            display.setCount(1);
            graphics.item(display, x + 1, y + 1);
        }
        // 個数は全部のアイテムを描いた後にまとめて描く（右隣のアイテムに上書きされないように）。
        for (int i = 0; i < visibleCells; i++) {
            int index = offset + i;
            if (index >= entries.size()) {
                break;
            }
            ControllerListEntry entry = entries.get(index);
            if (entry.count() > 1) {
                int col = i % ControllerListMenu.COLUMNS;
                int row = i / ControllerListMenu.COLUMNS;
                drawScaledCount(graphics, formatCount(entry.count()),
                        leftPos + GRID_X + col * CELL, topPos + GRID_Y + row * CELL);
            }
        }
        renderScrollbar(graphics, entries.size());
    }

    /** 本体の StorageGuiHelper と同じ3分割で背景を縦に伸ばす。 */
    private void renderStorageBackground(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        int half = Math.min(height / 2, 150);
        graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, BACKGROUND, x, y, 0, 0, width, 17 + half, 256, 256);
        int middle = 0;
        if (height / 2 > 150) {
            middle = (height / 2 - 150) * 2;
            graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, BACKGROUND, x, y + 17 + half, 0, 17, width, middle, 256, 256);
        }
        int bottomY = y + 17 + half + middle;
        int bottomTop = 256 - (97 + half);
        // 本体の StorageGuiHelper と同じ3分割。wider の絵の下の板は左右3px内側にあり、本体と同じ見た目になる。
        graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, BACKGROUND, x, bottomY, 0, bottomTop, width, 256 - bottomTop, 256, 256);
    }

    /** バニラのクリエイティブ検索タブの欄の絵 (80,4) の90x12を、端を保ったまま幅86へ伸ばす。 */
    private void renderSearchField(GuiGraphicsExtractor graphics) {
        int x = leftPos + SEARCH_FIELD_X;
        int y = topPos + SEARCH_FIELD_Y;
        graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, SEARCH_TAB, x, y, 80, 4, 2, SEARCH_FIELD_HEIGHT, 256, 256);
        for (int i = 2; i < SEARCH_FIELD_WIDTH - 2; i++) {
            graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, SEARCH_TAB, x + i, y, 90, 4, 1, SEARCH_FIELD_HEIGHT, 256, 256);
        }
        graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, SEARCH_TAB, x + SEARCH_FIELD_WIDTH - 2, y, 168, 4, 2, SEARCH_FIELD_HEIGHT, 256, 256);
    }

    private void renderScrollbar(GuiGraphicsExtractor graphics, int totalEntries) {
        int trackX = leftPos + SCROLL_BAR_X;
        int trackY = topPos + SCROLL_BAR_Y;
        int trackHeight = menu.rows() * CELL - 2;
        // バニラの検索タブの溝を縦に伸ばす。中段は溝の中の1行を繰り返す
        // （溝の絵より下の行まで伸ばすと、タブ画像の別の絵が溝の下半分に漏れる）。
        graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, SEARCH_TAB, trackX, trackY, 175, 17, 12, 2, 256, 256);
        if (trackHeight > 4) {
            for (int i = 0; i < trackHeight - 4; i++) {
                graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, SEARCH_TAB, trackX, trackY + 2 + i, 175, 57, 12, 1, 256, 256);
            }
        }
        graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, SEARCH_TAB, trackX, trackY + trackHeight - 2, 175, 127, 12, 2, 256, 256);

        int visible = menu.rows() * ControllerListMenu.COLUMNS;
        int thumbHeight = totalEntries <= visible ? trackHeight
                : Math.max(SCROLLER_HEIGHT, trackHeight * visible / totalEntries);
        int maxScroll = Math.max(1, totalEntries - visible);
        int thumbOffset = totalEntries <= visible ? 0
                : (trackHeight - thumbHeight) * scrollOffset / maxScroll;
        graphics.blitSprite(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,
                SCROLLER_SPRITE, trackX, trackY + 1 + thumbOffset, 12, SCROLLER_HEIGHT);
    }

    private static String formatCount(long count) {
        if (count >= 1_000_000) {
            return trimDecimal(count / 1_000_000.0) + "M";
        }
        if (count >= 1_000) {
            return trimDecimal(count / 1_000.0) + "k";
        }
        return Long.toString(count);
    }

    private static String trimDecimal(double value) {
        String text = String.format(Locale.ROOT, "%.1f", value);
        return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
    }

    private void drawScaledCount(GuiGraphicsExtractor graphics, String text, int cellX, int cellY) {
        graphics.pose().pushMatrix();
        float scale = 0.5f;
        int textWidth = font.width(text);
        float drawX = cellX + 17 - textWidth * scale;
        float drawY = cellY + 17 - 9 * scale;
        graphics.pose().translate(drawX, drawY);
        graphics.pose().scale(scale, scale);
        graphics.text(font, text, 0, 0, 0xFFFFFFFF, true);
        graphics.pose().popMatrix();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        int index = hoveredGridIndex(mouseX, mouseY);
        if (index >= 0) {
            List<ControllerListEntry> entries = displayEntries();
            if (index < entries.size()) {
                int col = index % ControllerListMenu.COLUMNS;
                int row = index / ControllerListMenu.COLUMNS;
                int x = leftPos + GRID_X + col * CELL;
                int y = topPos + GRID_Y + row * CELL;
                graphics.fill(x, y, x + CELL, y + CELL, 0x40FFFFFF);
            }
        }
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractTooltip(graphics, mouseX, mouseY);
        int index = hoveredGridIndex(mouseX, mouseY);
        if (index >= 0) {
            List<ControllerListEntry> entries = displayEntries();
            if (index < entries.size()) {
                graphics.setTooltipForNextFrame(font, entries.get(index).displayStack(), mouseX, mouseY);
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
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();
        int gridIndex = hoveredGridIndex(mouseX, mouseY);
        if (gridIndex >= 0 && (button == 0 || button == 1)) {
            List<ControllerListEntry> entries = displayEntries();
            if (gridIndex < entries.size()) {
                ControllerListEntry entry = entries.get(gridIndex);
                ControllerListActionPayload.Action action;
                if (!menu.getCarried().isEmpty()) {
                    action = ControllerListActionPayload.Action.INSERT_CARRIED;
                } else if (InputConstants.isKeyDown(InputConstants.KEY_LSHIFT)
                        || InputConstants.isKeyDown(InputConstants.KEY_RSHIFT)) {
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
        // スクロールバーの溝をクリックしたら、そこへつまみを寄せる。
        double sx = mouseX - leftPos - SCROLL_BAR_X;
        double sy = mouseY - topPos - SCROLL_BAR_Y;
        int trackHeight = menu.rows() * CELL - 2;
        if (sx >= 0 && sx < 12 && sy >= 0 && sy < trackHeight && button == 0) {
            draggingScroll = true;
            scrollToMouseY(sy);
            return true;
        }
        boolean handled = super.mouseClicked(event, doubleClick);
        // 持ち物スロットを触った後も、検索欄へすぐ打てるようにする。
        if (searchBox != null && isOverPlayerSlots(mouseX, mouseY)) {
            searchBox.setFocused(true);
        }
        return handled;
    }

    private boolean isOverPlayerSlots(double mouseX, double mouseY) {
        double gx = mouseX - leftPos;
        double gy = mouseY - topPos;
        return gx >= ControllerListMenu.PLAYER_SLOT_X - 1 && gx < ControllerListMenu.PLAYER_SLOT_X + 9 * CELL
                && gy >= imageHeight - 82 - 1 && gy < imageHeight - 6;
    }

    private void scrollToMouseY(double relativeY) {
        List<ControllerListEntry> entries = displayEntries();
        int visible = menu.rows() * ControllerListMenu.COLUMNS;
        int maxScroll = maxScroll(entries);
        if (maxScroll <= 0) {
            scrollOffset = 0;
            return;
        }
        int trackHeight = menu.rows() * CELL - 2;
        int thumbHeight = Math.max(SCROLLER_HEIGHT, trackHeight * visible / Math.max(visible, entries.size()));
        int thumbTop = (int) Math.max(0, Math.min(trackHeight - thumbHeight, relativeY - thumbHeight / 2.0));
        scrollOffset = thumbTop * maxScroll / Math.max(1, trackHeight - thumbHeight);
        clampScroll(entries);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (draggingScroll) {
            scrollToMouseY(event.y() - topPos - SCROLL_BAR_Y);
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (draggingScroll && event.button() == 0) {
            draggingScroll = false;
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        List<ControllerListEntry> entries = displayEntries();
        int delta = scrollY > 0 ? -3 : 3;
        scrollOffset = Math.max(0, Math.min(maxScroll(entries), scrollOffset + delta));
        return true;
    }

    @Override
    public ControllerListMenu getMenu() {
        return menu;
    }
}
