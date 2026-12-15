package com.kuronami.sophisticatedextras.autodisplay;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * どの箱の前面表示を自動で選んだかを、ワールド（次元）ごとに覚えておく。
 *
 * <p>ホストの設定 NBT には「自動で選んだ」かどうかを書く場所が無いため、バニラの SavedData に
 * BlockPos 単位で残す。中身 UUID も併せて持ち、箱を置き換えた時に前の記録を自動選択として
 * 引き継がないようにする。エントリがある＝自動管理下、無い＝プレイヤーが手で選んだ、という区別。
 */
public class AutoDisplaySavedData extends SavedData {

    private static final String DATA_NAME = "sophisticatedextras_auto_display";
    private static final String ENTRIES_TAG = "Entries";
    private static final String POS_TAG = "Pos";
    private static final String CONTENTS_TAG = "Contents";
    private static final String SLOTS_TAG = "Slots";
    private static final String DISABLED_TAG = "DisabledEntries";

    private static final SavedData.Factory<AutoDisplaySavedData> FACTORY =
            new SavedData.Factory<>(AutoDisplaySavedData::new, AutoDisplaySavedData::load, null);

    /** 自動管理下の箱1つ分の記録。 */
    public record Entry(UUID contentsId, List<Integer> lastAutoSlots) {
        public Entry {
            lastAutoSlots = List.copyOf(lastAutoSlots);
        }
    }

    private final Map<BlockPos, Entry> entries = new HashMap<>();

    /** 自動ラベル表示をオフにした箱の記録。箱を置き換えた時に前の記録を引き継がないよう中身 UUID を持つ。 */
    private final Map<BlockPos, UUID> disabledEntries = new HashMap<>();

    public static AutoDisplaySavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public Entry get(BlockPos pos) {
        return entries.get(pos);
    }

    public void put(BlockPos pos, UUID contentsId, List<Integer> lastAutoSlots) {
        entries.put(pos.immutable(), new Entry(contentsId, lastAutoSlots));
        setDirty();
    }

    public void remove(BlockPos pos) {
        if (entries.remove(pos) != null) {
            setDirty();
        }
    }

    /** 記録のある位置の一覧（写し）。壊した箱の記録を掃除する時に使う。 */
    public java.util.Set<BlockPos> positions() {
        return java.util.Set.copyOf(entries.keySet());
    }

    /** 自動ラベル表示をオフにした箱の位置の一覧（写し）。壊した箱の記録を掃除する時に使う。 */
    public java.util.Set<BlockPos> disabledPositions() {
        return java.util.Set.copyOf(disabledEntries.keySet());
    }

    /** 自動ラベル表示をオフにした記録があるか。中身 UUID が一致する時だけオフとして扱う。 */
    public boolean isDisabled(BlockPos pos, UUID contentsId) {
        return contentsId != null && contentsId.equals(disabledEntries.get(pos));
    }

    public void setDisabled(BlockPos pos, UUID contentsId, boolean disabled) {
        boolean changed = false;
        if (disabled) {
            if (!contentsId.equals(disabledEntries.get(pos))) {
                disabledEntries.put(pos.immutable(), contentsId);
                changed = true;
            }
            if (entries.remove(pos) != null) {
                changed = true;
            }
        } else if (disabledEntries.remove(pos) != null) {
            changed = true;
        }
        if (changed) {
            setDirty();
        }
    }

    public void removeDisabled(BlockPos pos) {
        if (disabledEntries.remove(pos) != null) {
            setDirty();
        }
    }

    public static AutoDisplaySavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        AutoDisplaySavedData data = new AutoDisplaySavedData();
        ListTag list = tag.getList(ENTRIES_TAG, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entryTag = list.getCompound(i);
            if (!entryTag.contains(POS_TAG, Tag.TAG_LONG) || !entryTag.hasUUID(CONTENTS_TAG)) {
                continue;
            }
            BlockPos pos = BlockPos.of(entryTag.getLong(POS_TAG));
            int[] slotArray = entryTag.getIntArray(SLOTS_TAG);
            List<Integer> slots = new ArrayList<>(slotArray.length);
            for (int slot : slotArray) {
                slots.add(slot);
            }
            data.entries.put(pos, new Entry(entryTag.getUUID(CONTENTS_TAG), slots));
        }
        if (tag.contains(DISABLED_TAG, Tag.TAG_LIST)) {
            ListTag disabledList = tag.getList(DISABLED_TAG, Tag.TAG_COMPOUND);
            for (int i = 0; i < disabledList.size(); i++) {
                CompoundTag entryTag = disabledList.getCompound(i);
                if (!entryTag.contains(POS_TAG, Tag.TAG_LONG) || !entryTag.hasUUID(CONTENTS_TAG)) {
                    continue;
                }
                data.disabledEntries.put(BlockPos.of(entryTag.getLong(POS_TAG)),
                        entryTag.getUUID(CONTENTS_TAG));
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        entries.forEach((pos, entry) -> {
            CompoundTag entryTag = new CompoundTag();
            entryTag.putLong(POS_TAG, pos.asLong());
            entryTag.putUUID(CONTENTS_TAG, entry.contentsId());
            int[] slotArray = new int[entry.lastAutoSlots().size()];
            for (int i = 0; i < slotArray.length; i++) {
                slotArray[i] = entry.lastAutoSlots().get(i);
            }
            entryTag.putIntArray(SLOTS_TAG, slotArray);
            list.add(entryTag);
        });
        tag.put(ENTRIES_TAG, list);
        ListTag disabledList = new ListTag();
        disabledEntries.forEach((pos, contentsId) -> {
            CompoundTag entryTag = new CompoundTag();
            entryTag.putLong(POS_TAG, pos.asLong());
            entryTag.putUUID(CONTENTS_TAG, contentsId);
            disabledList.add(entryTag);
        });
        tag.put(DISABLED_TAG, disabledList);
        return tag;
    }
}
