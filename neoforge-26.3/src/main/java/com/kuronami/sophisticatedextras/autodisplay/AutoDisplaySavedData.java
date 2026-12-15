package com.kuronami.sophisticatedextras.autodisplay;

import com.kuronami.sophisticatedextras.Constants;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Decoder;
import com.mojang.serialization.Encoder;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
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
 * {@code sophisticatedextras_auto_display} にそろえてある。
 *
 * <p>保存形は現行の {@code {Entries:[{Pos:<BlockPos codec>, Entry:{Contents, Slots:[int]}}]}}
 * だが、1.21.1 の形 {@code {Entries:[{Pos:long, Contents:uuid, Slots:int[]}]}} で書かれた
 * ワールドを 26.3 で開くと現行形の parse が失敗して記録が静かに消えるため、
 * 読み込みでは旧形も読む fallback を持つ（書き込みは常に現行形）。
 */
public class AutoDisplaySavedData extends SavedData {

    private static final Identifier DATA_ID =
            Identifier.fromNamespaceAndPath(Constants.MOD_ID, "sophisticatedextras_auto_display");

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

    /** 自動ラベル表示をオフにした箱1つ分の記録。位置と中身 UUID を持つ。 */
    private record StoredDisabledEntry(BlockPos pos, UUID contentsId) {

        private static final Codec<StoredDisabledEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockPos.CODEC.fieldOf("Pos").forGetter(StoredDisabledEntry::pos),
                UUIDUtil.CODEC.fieldOf("Contents").forGetter(StoredDisabledEntry::contentsId)
        ).apply(instance, StoredDisabledEntry::new));
    }

    /** 保存の根は CompoundTag でなければならないため、一覧をレコードで包む。 */
    private record StoredData(java.util.List<StoredEntry> entries,
                              java.util.List<StoredDisabledEntry> disabledEntries) {

        private static final Codec<StoredData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                StoredEntry.CODEC.listOf().fieldOf("Entries").forGetter(StoredData::entries),
                StoredDisabledEntry.CODEC.listOf().fieldOf("DisabledEntries").forGetter(StoredData::disabledEntries)
        ).apply(instance, StoredData::new));
    }

    /**
     * 自動ラベル表示のオフ記録が入る前の現行形 {@code {Entries:[...]}}。読み込み専用。
     * この形で書かれたワールドを新しい形で読むと parse が失敗するため fallback に持つ。
     * {@code DisabledEntries} キーがあるデータでは失敗する。キーがあれば現行形ではなく
     * 1.21.1 の旧形であり、黙ってオフ記録を捨てると旧形の読み込みへ進めなくなるため。
     */
    private record StoredDataWithoutDisabled(java.util.List<StoredEntry> entries) {

        private static final Codec<StoredDataWithoutDisabled> RECORD_CODEC = RecordCodecBuilder.create(instance -> instance.group(
                StoredEntry.CODEC.listOf().fieldOf("Entries").forGetter(StoredDataWithoutDisabled::entries)
        ).apply(instance, StoredDataWithoutDisabled::new));

        private static final Codec<StoredDataWithoutDisabled> CODEC = Codec.of(
                RECORD_CODEC,
                new Decoder<StoredDataWithoutDisabled>() {
                    @Override
                    public <T> DataResult<Pair<StoredDataWithoutDisabled, T>> decode(
                            com.mojang.serialization.DynamicOps<T> ops, T input) {
                        if (input instanceof CompoundTag tag && tag.contains("DisabledEntries")) {
                            return DataResult.error(() -> "DisabledEntries present: not the without-disabled format");
                        }
                        return RECORD_CODEC.decode(ops, input);
                    }
                });
    }

    /**
     * 1.21.1 の保存形 {@code {Entries:[{Pos:long, Contents:uuid(int[4]), Slots:int[]}]}}。
     * 読み込み専用（書き込みは現行形だけ）。
     */
    private record LegacyEntry(long pos, UUID contentsId, List<Integer> slots) {
    }

    private record LegacyDisabledEntry(long pos, UUID contentsId) {
    }

    private record LegacyData(List<LegacyEntry> entries, List<LegacyDisabledEntry> disabledEntries) {

        private static final Codec<LegacyData> CODEC = Codec.of(
                new Encoder<LegacyData>() {
                    @Override
                    public <T> DataResult<T> encode(LegacyData value,
                             com.mojang.serialization.DynamicOps<T> ops, T prefix) {
                        return DataResult.error(() -> "legacy auto-display format is read-only");
                    }
                },
                new Decoder<LegacyData>() {
                    @Override
                    public <T> DataResult<Pair<LegacyData, T>> decode(
                            com.mojang.serialization.DynamicOps<T> ops, T input) {
                        if (!(input instanceof CompoundTag tag)) {
                            return DataResult.error(() -> "legacy auto-display data is not a compound tag");
                        }
                        LegacyData parsed = parseLegacy(tag);
                        if (parsed == null) {
                            return DataResult.error(() -> "legacy auto-display data has no Entries list");
                        }
                        return DataResult.success(Pair.of(parsed, input));
                    }
                });

        /** 1.21.1 の {@code AutoDisplaySavedData.load} と同じ読み方（壊れたエントリは飛ばす）。 */
        private static LegacyData parseLegacy(CompoundTag tag) {
            java.util.Optional<ListTag> entries = tag.getList("Entries");
            if (entries.isEmpty()) {
                return null;
            }
            ListTag list = entries.get();
            List<LegacyEntry> parsed = new java.util.ArrayList<>();
            for (int i = 0; i < list.size(); i++) {
                java.util.Optional<CompoundTag> entryTag = list.getCompound(i);
                if (entryTag.isEmpty()) {
                    continue;
                }
                CompoundTag entry = entryTag.get();
                java.util.Optional<Long> pos = entry.getLong("Pos");
                java.util.Optional<int[]> contents = entry.getIntArray("Contents");
                if (pos.isEmpty() || contents.isEmpty() || contents.get().length != 4) {
                    continue;
                }
                int[] slotArray = entry.getIntArray("Slots").orElseGet(() -> new int[0]);
                List<Integer> slots = new java.util.ArrayList<>(slotArray.length);
                for (int slot : slotArray) {
                    slots.add(slot);
                }
                parsed.add(new LegacyEntry(pos.get(), UUIDUtil.uuidFromIntArray(contents.get()), slots));
            }
            List<LegacyDisabledEntry> parsedDisabled = new java.util.ArrayList<>();
            java.util.Optional<ListTag> disabledEntries = tag.getList("DisabledEntries");
            if (disabledEntries.isPresent()) {
                ListTag disabledList = disabledEntries.get();
                for (int i = 0; i < disabledList.size(); i++) {
                    java.util.Optional<CompoundTag> entryTag = disabledList.getCompound(i);
                    if (entryTag.isEmpty()) {
                        continue;
                    }
                    CompoundTag entry = entryTag.get();
                    java.util.Optional<Long> pos = entry.getLong("Pos");
                    java.util.Optional<int[]> contents = entry.getIntArray("Contents");
                    if (pos.isEmpty() || contents.isEmpty() || contents.get().length != 4) {
                        continue;
                    }
                    parsedDisabled.add(new LegacyDisabledEntry(pos.get(),
                            UUIDUtil.uuidFromIntArray(contents.get())));
                }
            }
            return new LegacyData(parsed, parsedDisabled);
        }
    }

    private static final Codec<AutoDisplaySavedData> CURRENT_CODEC = Codec.withAlternative(
            StoredData.CODEC.xmap(
                    stored -> {
                        AutoDisplaySavedData data = new AutoDisplaySavedData();
                        for (StoredEntry entry : stored.entries()) {
                            data.entries.put(entry.pos(), entry.entry());
                        }
                        for (StoredDisabledEntry entry : stored.disabledEntries()) {
                            data.disabledEntries.put(entry.pos(), entry.contentsId());
                        }
                        return data;
                    },
                    data -> new StoredData(data.entries.entrySet().stream()
                            .map(entry -> new StoredEntry(entry.getKey(), entry.getValue()))
                            .toList(),
                            data.disabledEntries.entrySet().stream()
                            .map(entry -> new StoredDisabledEntry(entry.getKey(), entry.getValue()))
                            .toList())),
            StoredDataWithoutDisabled.CODEC,
            stored -> {
                AutoDisplaySavedData data = new AutoDisplaySavedData();
                for (StoredEntry entry : stored.entries()) {
                    data.entries.put(entry.pos(), entry.entry());
                }
                return data;
            });

    /** 現行形を書き、読み込みは現行形が失敗した時に 1.21.1 の旧形へ fallback する。 */
    public static final Codec<AutoDisplaySavedData> CODEC = Codec.withAlternative(
            CURRENT_CODEC,
            LegacyData.CODEC,
            legacy -> {
                AutoDisplaySavedData data = new AutoDisplaySavedData();
                for (LegacyEntry entry : legacy.entries()) {
                    data.entries.put(BlockPos.of(entry.pos()), new Entry(entry.contentsId(), entry.slots()));
                }
                for (LegacyDisabledEntry entry : legacy.disabledEntries()) {
                    data.disabledEntries.put(BlockPos.of(entry.pos()), entry.contentsId());
                }
                return data;
            });

    public static final SavedDataType<AutoDisplaySavedData> TYPE =
            new SavedDataType<>(DATA_ID, AutoDisplaySavedData::new, CODEC, null);

    private final Map<BlockPos, Entry> entries = new HashMap<>();

    /** 自動ラベル表示をオフにした箱の記録。箱を置き換えた時に前の記録を引き継がないよう中身 UUID を持つ。 */
    private final Map<BlockPos, UUID> disabledEntries = new HashMap<>();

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

    /** Codec 経由の NBT への出し入れ（テストの往復確認用）。 */
    public CompoundTag saveToTag() {
        return (CompoundTag) CODEC.encodeStart(NbtOps.INSTANCE, this).getOrThrow();
    }

    public static AutoDisplaySavedData loadFromTag(CompoundTag tag) {
        return CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
    }
}
