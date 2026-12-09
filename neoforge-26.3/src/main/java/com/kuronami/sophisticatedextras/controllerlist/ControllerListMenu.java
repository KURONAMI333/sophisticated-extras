package com.kuronami.sophisticatedextras.controllerlist;

import com.kuronami.sophisticatedextras.controllerlist.client.ControllerListRows;
import com.kuronami.sophisticatedextras.controllerlist.net.ControllerListActionPayload;
import com.kuronami.sophisticatedextras.controllerlist.net.ControllerListSyncPayload;
import com.kuronami.sophisticatedextras.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * コントローラの合算一覧画面のメニュー。
 *
 * <p>格子は実スロットを持たず「種類と合計数」の一覧だけを同期する。実際の出し入れは
 * {@link ControllerListActionPayload} で要求し、サーバーが個数を決めて本体のハンドラを通す。
 * プレイヤーの持ち物スロットはバニラのスロットとして置く。
 */
public class ControllerListMenu extends AbstractContainerMenu {

    public static final int IMAGE_WIDTH = 182;
    public static final int COLUMNS = 9;
    public static final int PLAYER_SLOT_X = 11;
    private static final int DEFAULT_ROWS = 6;
    private static final int SYNC_INTERVAL_TICKS = 10;
    private static final double MAX_DISTANCE = 32.0;

    /** サーバー側で openMenu の直前に置くコントローラ位置。createMenu の同期呼び出しで読む。 */
    private static final ThreadLocal<BlockPos> PENDING_POS = new ThreadLocal<>();

    public static void setPendingPos(BlockPos pos) {
        PENDING_POS.set(pos);
    }

    public static void clearPendingPos() {
        PENDING_POS.remove();
    }

    /** 画面の高さから収まる行数（3〜）。本体の画面と同じく 114 + 行数×18 が画像の高さ。 */
    public static int rowsForHeight(int guiScaledHeight) {
        int rows = (guiScaledHeight - 114 - 8) / 18;
        return Math.max(3, rows);
    }

    public static int imageHeightForRows(int rows) {
        return 114 + rows * 18;
    }

    private final Player player;
    private BlockPos controllerPos;
    private final int rows;

    // クライアント側の写し（同期で更新する）
    private final Map<ControllerListEntry.StackKey, ControllerListEntry> clientEntries = new LinkedHashMap<>();

    // サーバー側の最終送信分（差分計算用）
    private Map<ControllerListEntry.StackKey, ControllerListEntry> lastSent;
    private int ticksSinceSync;
    private boolean forceSync = true;
    private boolean carriedChanged;

    public ControllerListMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, pendingPos(inventory), rowsFor(inventory));
    }

    public ControllerListMenu(int containerId, Inventory inventory, BlockPos controllerPos, int rows) {
        super(ControllerListMenus.type(), containerId);
        this.player = inventory.player;
        this.controllerPos = controllerPos;
        this.rows = rows;
        int imageHeight = imageHeightForRows(rows);
        // ホットバー（0〜8）のあと本体（9〜35）。位置は本体の画面に合わせる（wider の背景では本体も +3 ずらす）。
        for (int i = 0; i < 9; i++) {
            addSlot(new Slot(inventory, i, PLAYER_SLOT_X + i * 18, imageHeight - 24));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                int index = 9 + col + row * 9;
                addSlot(new Slot(inventory, index, PLAYER_SLOT_X + col * 18, imageHeight - 82 + row * 18));
            }
        }
    }

    private static BlockPos pendingPos(Inventory inventory) {
        BlockPos pos = PENDING_POS.get();
        return pos != null ? pos : inventory.player.blockPosition();
    }

    private static int rowsFor(Inventory inventory) {
        if (inventory.player.level().isClientSide()) {
            return ControllerListRows.clientRows();
        }
        return DEFAULT_ROWS;
    }

    public BlockPos controllerPos() {
        return controllerPos;
    }

    public int rows() {
        return rows;
    }

    public int imageHeight() {
        return imageHeightForRows(rows);
    }

    public List<ControllerListEntry> clientEntries() {
        return new ArrayList<>(clientEntries.values());
    }

    /** クライアント側: 同期パケットを写しへ反映する。 */
    public void applySync(ControllerListSyncPayload payload) {
        this.controllerPos = payload.pos();
        if (payload.full()) {
            clientEntries.clear();
        }
        for (ControllerListEntry entry : payload.upserts()) {
            clientEntries.put(entry.key(), entry);
        }
        for (ItemStack removal : payload.removals()) {
            clientEntries.remove(ControllerListEntry.StackKey.of(removal));
        }
        setCarried(payload.carried() == null ? ItemStack.EMPTY : payload.carried().copy());
    }

    @Override
    public boolean stillValid(Player player) {
        if (player.level().isClientSide()) {
            return true;
        }
        return controller(player) != null;
    }

    /** サーバー側: 位置からコントローラを取り出す。壊れた・遠ざかったら null。 */
    public Object controller(Player player) {
        Object candidate = player.level().getBlockEntity(controllerPos);
        if (ControllerHostAccess.isController(candidate)
                && player.blockPosition().closerThan(controllerPos, MAX_DISTANCE)) {
            return candidate;
        }
        return null;
    }

    /** サーバー側: 最後に送った分との差（初回は全量）を1パケットで送る。 */
    public void syncNow() {
        forceSync = false;
        ticksSinceSync = 0;
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        Object controller = controller(player);
        if (controller == null) {
            serverPlayer.closeContainer();
            return;
        }
        Map<ControllerListEntry.StackKey, ControllerListEntry> current = ControllerListService.aggregate(controller);
        boolean full = lastSent == null;
        List<ControllerListEntry> upserts = new ArrayList<>();
        List<ItemStack> removals = new ArrayList<>();
        if (full) {
            upserts.addAll(current.values());
        } else {
            for (Map.Entry<ControllerListEntry.StackKey, ControllerListEntry> entry : current.entrySet()) {
                ControllerListEntry previous = lastSent.get(entry.getKey());
                if (previous == null || previous.count() != entry.getValue().count()) {
                    upserts.add(entry.getValue());
                }
            }
            for (Map.Entry<ControllerListEntry.StackKey, ControllerListEntry> entry : lastSent.entrySet()) {
                if (!current.containsKey(entry.getKey())) {
                    removals.add(entry.getValue().template());
                }
            }
        }
        if (!full && upserts.isEmpty() && removals.isEmpty() && !carriedChanged) {
            lastSent = current;
            return;
        }
        Services.CONTROLLER_LIST_NETWORKING.sendSync(serverPlayer,
                new ControllerListSyncPayload(controllerPos, full, upserts, removals, getCarried().copy()));
        // 送れた後にだけ「送信済み」にする。送信で例外が出たら次回も同じ差分を送り直す。
        lastSent = current;
        carriedChanged = false;
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (player.level().isClientSide()) {
            return;
        }
        if (++ticksSinceSync < SYNC_INTERVAL_TICKS && !forceSync) {
            return;
        }
        syncNow();
    }

    /** サーバー側: クライアントからの取り出し・投入要求を処理する。 */
    public void handleAction(ServerPlayer serverPlayer, ControllerListActionPayload payload) {
        if (!payload.pos().equals(controllerPos)) {
            return;
        }
        Object controller = controller(serverPlayer);
        if (controller == null) {
            serverPlayer.closeContainer();
            return;
        }
        ItemStack carriedBefore = getCarried().copy();
        switch (payload.action()) {
            case INSERT_CARRIED -> {
                if (!getCarried().isEmpty()) {
                    setCarried(ControllerListService.insertToController(controller, getCarried().copy()));
                }
            }
            case EXTRACT_FULL -> {
                if (getCarried().isEmpty()) {
                    setCarried(ControllerListService.extractMatching(controller, payload.template(),
                            ControllerListService.oneStackOf(payload.template())));
                }
            }
            case EXTRACT_HALF -> {
                if (getCarried().isEmpty()) {
                    setCarried(ControllerListService.extractMatching(controller, payload.template(),
                            ControllerListService.halfStackOf(payload.template())));
                }
            }
            case EXTRACT_TO_INVENTORY -> ControllerListService.moveToPlayerInventory(controller, serverPlayer,
                    payload.template(), ControllerListService.oneStackOf(payload.template()));
            // 知らない要求は丸めずに無視する。
            case UNKNOWN -> {
            }
        }
        ItemStack carriedAfter = getCarried();
        if (carriedBefore.isEmpty() != carriedAfter.isEmpty()
                || carriedBefore.getCount() != carriedAfter.getCount()
                || !ItemStack.isSameItemSameComponents(carriedBefore, carriedAfter)) {
            carriedChanged = true;
        }
        forceSync = true;
        syncNow();
    }

    @Override
    public void clicked(int slotId, int dragType, ContainerInput input, Player player) {
        // 持ち物でのシフトクリックはコントローラへ入れる（カーソルが空の時だけ）。
        if (!player.level().isClientSide() && input == ContainerInput.QUICK_MOVE && slotId >= 0
                && getCarried().isEmpty()) {
            Slot slot = getSlot(slotId);
            if (slot.container == player.getInventory()) {
                ItemStack stack = slot.getItem();
                Object candidate = player.level().getBlockEntity(controllerPos);
                if (!stack.isEmpty() && ControllerHostAccess.isController(candidate)) {
                    Object controller = candidate;
                    ItemStack remainder = ControllerListService.insertToController(controller, stack.copy());
                    slot.set(remainder);
                    slot.setChanged();
                    carriedChanged = true;
                    forceSync = true;
                    return;
                }
            }
        }
        super.clicked(slotId, dragType, input, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotId) {
        return ItemStack.EMPTY;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide() && !getCarried().isEmpty()) {
            // 閉じる時にカーソルへ残った物は持ち物へ戻す（画面を閉じて消えないように）。
            ItemStack carried = getCarried().copy();
            setCarried(ItemStack.EMPTY);
            player.getInventory().placeItemBackInInventory(carried, Prediction.SERVER_ONLY);
        }
    }

    /** パケット側の処理から開いているメニューを辿るための口。 */
    public static ControllerListMenu menuOf(Player player) {
        return player.containerMenu instanceof ControllerListMenu menu ? menu : null;
    }
}
