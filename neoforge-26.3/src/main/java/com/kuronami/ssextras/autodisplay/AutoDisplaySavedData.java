package com.kuronami.ssextras.autodisplay;

import com.kuronami.ssextras.Constants;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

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
 *
 * <p>26.3 では {@code SavedData.Factory} と {@code save(CompoundTag, ...)} が無いため、
 * Codec 型の {@link SavedDataType} で持つ。物理名（path）は 1.21.1 と同じ
 * {@code ssextras_auto_display} にそろえてある。
 */
public class AutoDisplaySavedData extends SavedData {

    private static final Identifier DATA_ID =
            Identifier.fromNamespaceAndPath(Constants.MOD_ID, "ssextras_auto_display");

    /** 自動管理下の箱1つ分の記録。 */
    public record Entry(UUID contentsId, List<Integer> lastAutoSlots) {

        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                UUIDUtil.CODEC.fieldOf("Contents").forGetter(Entry::contentsId),
                Codec.INT.listOf().fieldOf("Slots").forGetter(Entry::lastAutoSlots)
        ).apply(instance, Entry::new));

        public Entry {
            lastAutoSlots = List.copyOf(lastAutoSlots);
        }
    }

    /** NBT では map のキーが文字列でなければならないため、記録は位置つきエントリの一覧として持つ。 */
    private record StoredEntry(BlockPos pos, Entry entry) {

        private static final Codec<StoredEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockPos.CODEC.fieldOf("Pos").forGetter(StoredEntry::pos),
                Entry.CODEC.fieldOf("Entry").forGetter(StoredEntry::entry)
        ).apply(instance, StoredEntry::new));
    }

    /** 保存の根は CompoundTag でなければならないため、一覧をレコードで包む。 */
    private record StoredData(java.util.List<StoredEntry> entries) {

        private static final Codec<StoredData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                StoredEntry.CODEC.listOf().fieldOf("Entries").forGetter(StoredData::entries)
        ).apply(instance, StoredData::new));
    }

    public static final Codec<AutoDisplaySavedData> CODEC =
            StoredData.CODEC.xmap(
                    stored -> {
                        AutoDisplaySavedData data = new AutoDisplaySavedData();
                        for (StoredEntry entry : stored.entries()) {
                            data.entries.put(entry.pos(), entry.entry());
                        }
                        return data;
                    },
                    data -> new StoredData(data.entries.entrySet().stream()
                            .map(entry -> new StoredEntry(entry.getKey(), entry.getValue()))
                            .toList()));

    public static final SavedDataType<AutoDisplaySavedData> TYPE =
            new SavedDataType<>(DATA_ID, AutoDisplaySavedData::new, CODEC, null);

    private final Map<BlockPos, Entry> entries = new HashMap<>();

    public AutoDisplaySavedData() {
    }

    public static AutoDisplaySavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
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

    /** Codec 経由の NBT への出し入れ（テストの往復確認用）。 */
    public CompoundTag saveToTag() {
        return (CompoundTag) CODEC.encodeStart(NbtOps.INSTANCE, this).getOrThrow();
    }

    public static AutoDisplaySavedData loadFromTag(CompoundTag tag) {
        return CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
    }
}
