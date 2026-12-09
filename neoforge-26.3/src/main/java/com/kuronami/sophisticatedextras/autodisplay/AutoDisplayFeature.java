package com.kuronami.sophisticatedextras.autodisplay;

import com.kuronami.sophisticatedextras.Constants;
import com.kuronami.sophisticatedextras.MixinState;
import com.kuronami.sophisticatedextras.platform.Services;
import com.kuronami.sophisticatedextras.platform.services.IStorageDisplayAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * 箱の中身から「一番多いアイテム」を選び、前面表示のスロットを自動で切り替える。
 *
 * <p>処理はサーバー側だけで完結させ、インベントリの変更通知（{@code BlockEntity#setChanged}）で
 * 箱をキューに積み、tick の終わりに1回だけまとめて反映する。同じ tick に何度変わっても
 * 同じ箱は1回しか処理しない。
 *
 * <p>プレイヤーが設定画面で選んだ箱には触らない。自動で選んだ印は {@link AutoDisplaySavedData}
 * に箱ごとに保存し、プレイヤーが選択を全部外したら自動へ戻す。
 */
public final class AutoDisplayFeature {

    private static final IStorageDisplayAccess STORAGE = Services.load(IStorageDisplayAccess.class);

    private static final Set<BlockEntity> PENDING =
            Collections.newSetFromMap(new IdentityHashMap<>());

    /** 自動処理中に起きた変更通知を無視するための再入ガード。 */
    private static boolean applying;

    private AutoDisplayFeature() {
    }

    /**
     * ブロックエンティティの保存要求から呼ばれる。ホストのインベントリ変更は
     * ここを通るので、内容が変わった箱だけをキューへ積む。
     */
    public static void onBlockEntityChanged(BlockEntity blockEntity) {
        if (applying) {
            return;
        }
        if (!(blockEntity.getLevel() instanceof ServerLevel)) {
            return;
        }
        if (blockEntity.isRemoved()) {
            return;
        }
        if (!Services.PLATFORM.isAutoDisplayEnabled()) {
            return;
        }
        if (!STORAGE.isSupported(blockEntity)) {
            return;
        }
        PENDING.add(blockEntity);
    }

    /** サーバー tick の終わりに1回呼ぶ。 */
    public static void endServerTick() {
        // 変更を拾う Mixin が入っていない時はキューが積まれることもない。
        if (!MixinState.blockEntityChangedApplied()) {
            PENDING.clear();
            return;
        }
        if (!Services.PLATFORM.isAutoDisplayEnabled()) {
            PENDING.clear();
            return;
        }
        if (PENDING.isEmpty()) {
            return;
        }
        List<BlockEntity> batch = new ArrayList<>(PENDING);
        PENDING.clear();

        applying = true;
        try {
            for (BlockEntity blockEntity : batch) {
                if (blockEntity.isRemoved() || !(blockEntity.getLevel() instanceof ServerLevel level)) {
                    continue;
                }
                try {
                    update(level, blockEntity);
                } catch (RuntimeException e) {
                    Constants.LOG.warn("Failed to update the automatic item display at {}",
                            blockEntity.getBlockPos(), e);
                }
            }
        } finally {
            applying = false;
        }
    }

    private static void update(ServerLevel level, BlockEntity blockEntity) {
        if (!STORAGE.isSupported(blockEntity)) {
            return;
        }
        BlockPos pos = blockEntity.getBlockPos();
        AutoDisplaySavedData data = AutoDisplaySavedData.get(level);
        cleanMissingRecords(level, data);

        // 中身の識別が取れない時は、記録も表示も変えずにそのまま止める。
        // 以前はここで記録だけ消え、次回から手選択扱いになって自動が止まっていた。
        if (STORAGE.contentsId(blockEntity).isEmpty()) {
            return;
        }

        Map<Item, Long> totals = countItems(blockEntity);
        List<Integer> current = new ArrayList<>(STORAGE.displaySlots(blockEntity));
        AutoDisplaySavedData.Entry entry = data.get(pos);

        if (totals.isEmpty()) {
            // 空になった箱は、自動で選んでいた表示だけを外す。手で選んだ表示は残す。
            if (entry != null) {
                if (sameSlots(current, entry.lastAutoSlots())) {
                    for (int slot : current) {
                        STORAGE.unselectSlot(blockEntity, slot);
                    }
                }
                data.remove(pos);
            }
            return;
        }

        boolean autoManaged = current.isEmpty()
                || (entry != null && matchesAuto(entry, blockEntity, current));
        if (!autoManaged) {
            // プレイヤーが選んだ表示。記録が残っていれば自動管理から外す。
            if (entry != null) {
                data.remove(pos);
            }
            return;
        }

        int chosen = chooseSlot(blockEntity, totals);
        if (chosen < 0) {
            return;
        }

        if (!sameSlots(current, List.of(chosen))) {
            for (int slot : current) {
                STORAGE.unselectSlot(blockEntity, slot);
            }
            STORAGE.selectSlot(blockEntity, chosen);
        }

        Optional<UUID> contentsId = STORAGE.contentsId(blockEntity);
        if (contentsId.isEmpty()) {
            return;
        }
        data.put(pos, contentsId.get(), List.of(chosen));
    }

    /**
     * 壊して無くなった箱の記録を掃除する。チャンクが読み込まれていない位置は
     * 「無くなった」と決めつけず残す。
     */
    private static void cleanMissingRecords(ServerLevel level, AutoDisplaySavedData data) {
        for (BlockPos recorded : data.positions()) {
            if (level.hasChunkAt(recorded) && level.getBlockEntity(recorded) == null) {
                data.remove(recorded);
            }
        }
    }

    private static Map<Item, Long> countItems(BlockEntity blockEntity) {
        Map<Item, Long> totals = new LinkedHashMap<>();
        int slots = STORAGE.slotCount(blockEntity);
        for (int slot = 0; slot < slots; slot++) {
            ItemStack stack = STORAGE.stackInSlot(blockEntity, slot);
            if (stack.isEmpty()) {
                continue;
            }
            totals.merge(stack.getItem(), (long) stack.getCount(), Long::sum);
        }
        return totals;
    }

    /** 合計数が一番多いアイテムの、最初に入っているスロット。同数なら先に現れたアイテムを採る。 */
    private static int chooseSlot(BlockEntity blockEntity, Map<Item, Long> totals) {
        Item bestItem = null;
        long bestCount = 0;
        for (Map.Entry<Item, Long> entry : totals.entrySet()) {
            if (entry.getValue() > bestCount) {
                bestItem = entry.getKey();
                bestCount = entry.getValue();
            }
        }
        if (bestItem == null) {
            return -1;
        }
        int slots = STORAGE.slotCount(blockEntity);
        for (int slot = 0; slot < slots; slot++) {
            ItemStack stack = STORAGE.stackInSlot(blockEntity, slot);
            if (!stack.isEmpty() && stack.getItem() == bestItem) {
                return slot;
            }
        }
        return -1;
    }

    private static boolean matchesAuto(AutoDisplaySavedData.Entry entry, BlockEntity blockEntity,
                                       List<Integer> current) {
        if (!sameSlots(current, entry.lastAutoSlots())) {
            return false;
        }
        return STORAGE.contentsId(blockEntity).map(entry.contentsId()::equals).orElse(false);
    }

    private static boolean sameSlots(List<Integer> first, List<Integer> second) {
        if (first.size() != second.size()) {
            return false;
        }
        return new HashSet<>(first).equals(new HashSet<>(second));
    }
}
