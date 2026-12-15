package com.kuronami.sophisticatedextras.gametest;

import com.kuronami.sophisticatedextras.autodisplay.AutoDisplayFeature;
import com.kuronami.sophisticatedextras.autodisplay.AutoDisplaySavedData;
import com.kuronami.sophisticatedextras.platform.Services;
import com.kuronami.sophisticatedextras.platform.services.IStorageDisplayAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.p3pp3rf1y.sophisticatedcore.settings.itemdisplay.ItemDisplaySettingsCategory;
import net.p3pp3rf1y.sophisticatedstorage.block.LimitedBarrelBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.init.ModBlocks;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * 前面表示の自動化のゲーム内挙動。ワールド上の実ブロックエンティティとホストの設定を使う。
 *
 * <p>Tick の待ちに依存せず、中身を触った後に {@link AutoDisplayFeature#endServerTick()} を
 * 明示してキューを flush する。これで「同じ tick の変化は1回」の分だけ結果が決まり、
 * サーバのタイミングでテストが揺れない。
 */
public class AutoDisplayGameTests {

    private static final BlockPos POS = new BlockPos(1, 1, 1);
    private static final IStorageDisplayAccess DISPLAY = Services.load(IStorageDisplayAccess.class);

    private static StorageBlockEntity place(GameTestHelper helper, net.minecraft.world.level.block.Block block) {
        helper.setBlock(POS, block);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(POS)) instanceof StorageBlockEntity storage)) {
            fail(helper, "no storage block entity after placing " + block, POS);
            throw new IllegalStateException("unreachable");
        }
        return storage;
    }

    private static ItemDisplaySettingsCategory display(StorageBlockEntity storage) {
        ItemDisplaySettingsCategory category = storage.getStorageWrapper().getSettingsHandler()
                .getTypeCategory(ItemDisplaySettingsCategory.class);
        if (category == null) {
            throw new IllegalStateException("no item display settings category");
        }
        return category;
    }

    private static void put(StorageBlockEntity storage, int slot,
                            net.minecraft.world.item.Item item, int count) {
        ItemStack remainder = storage.getStorageWrapper().getInventoryHandler()
                .insertItemOnlyToSlot(slot, new ItemStack(item, count));
        if (!remainder.isEmpty()) {
            throw new IllegalStateException("could not put " + count + " of " + item + " into slot " + slot);
        }
    }

    private static void flush() {
        AutoDisplayFeature.endServerTick();
    }

    /** (a) 中身を入れ替えると、合計数が最多のアイテムのスロットへ表示が移る。 */
    public static void switchesToMostAbundantItem(GameTestHelper helper) {
        StorageBlockEntity storage = place(helper, ModBlocks.CHEST.get());
        put(storage, 0, Items.STONE, 40);
        put(storage, 1, Items.DIRT, 5);
        flush();

        if (!DISPLAY.displaySlots(storage).equals(List.of(0))) {
            fail(helper, "stone (40) should be shown in slot 0, got " + DISPLAY.displaySlots(storage), POS);
        }

        put(storage, 1, Items.DIRT, 50);
        flush();

        if (!DISPLAY.displaySlots(storage).equals(List.of(1))) {
            fail(helper, "dirt (55) should take over slot 1, got " + DISPLAY.displaySlots(storage), POS);
        }
        helper.succeed();
    }

    /** (b) プレイヤーが設定画面で選んだ表示は、自動処理に上書きされない。 */
    public static void keepsManuallySelectedSlot(GameTestHelper helper) {
        StorageBlockEntity storage = place(helper, ModBlocks.CHEST.get());
        put(storage, 0, Items.STONE, 40);
        put(storage, 1, Items.DIRT, 5);

        display(storage).selectSlot(1);
        flush();

        if (!DISPLAY.displaySlots(storage).equals(List.of(1))) {
            fail(helper, "manual slot 1 must stay selected, got " + DISPLAY.displaySlots(storage), POS);
        }
        if (AutoDisplaySavedData.get(helper.getLevel()).get(storage.getBlockPos()) != null) {
            fail(helper, "a manually selected chest must not be recorded as auto-managed", POS);
        }
        helper.succeed();
    }

    /** (c) 選択を全部外すと、自動表示に戻る。 */
    public static void returnsToAutoWhenAllSelectionsRemoved(GameTestHelper helper) {
        StorageBlockEntity storage = place(helper, ModBlocks.CHEST.get());
        put(storage, 0, Items.STONE, 40);
        put(storage, 1, Items.DIRT, 5);
        flush();

        if (!DISPLAY.displaySlots(storage).equals(List.of(0))) {
            fail(helper, "setup: stone should be shown first, got " + DISPLAY.displaySlots(storage), POS);
        }
        if (AutoDisplaySavedData.get(helper.getLevel()).get(storage.getBlockPos()) == null) {
            fail(helper, "setup: first auto selection should be recorded", POS);
        }
        display(storage).unselectSlot(0);
        if (!DISPLAY.displaySlots(storage).isEmpty()) {
            fail(helper, "setup: all selections should be removed", POS);
        }

        flush();

        if (!DISPLAY.displaySlots(storage).equals(List.of(0))) {
            fail(helper, "auto display should come back at slot 0, got " + DISPLAY.displaySlots(storage), POS);
        }
        if (AutoDisplaySavedData.get(helper.getLevel()).get(storage.getBlockPos()) == null) {
            fail(helper, "the returned slot should be recorded as auto-managed", POS);
        }
        helper.succeed();
    }

    /** (g) 自動ラベル表示をオフにした箱は表示が消え、中身が変わってもオンに戻らない。 */
    public static void disabledChestStaysOffWhenItemsChange(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        StorageBlockEntity storage = place(helper, ModBlocks.CHEST.get());
        put(storage, 0, Items.STONE, 40);
        put(storage, 1, Items.DIRT, 5);
        flush();
        if (!DISPLAY.displaySlots(storage).equals(List.of(0))) {
            fail(helper, "setup: stone should be shown first, got " + DISPLAY.displaySlots(storage), POS);
        }

        AutoDisplayFeature.setAutoDisplayDisabled(level, storage, true);

        if (!DISPLAY.displaySlots(storage).isEmpty()) {
            fail(helper, "disabling must clear the automatic selection, got " + DISPLAY.displaySlots(storage), POS);
        }
        if (!AutoDisplayFeature.isAutoDisplayDisabled(level, storage)) {
            fail(helper, "the chest must report auto display as disabled", POS);
        }
        if (AutoDisplaySavedData.get(level).get(storage.getBlockPos()) != null) {
            fail(helper, "disabling must drop the automatic entry", POS);
        }

        put(storage, 1, Items.DIRT, 50);
        flush();

        if (!DISPLAY.displaySlots(storage).isEmpty()) {
            fail(helper, "a disabled chest must stay off when items change, got " + DISPLAY.displaySlots(storage), POS);
        }
        if (!AutoDisplayFeature.isAutoDisplayDisabled(level, storage)) {
            fail(helper, "the chest must still report auto display as disabled", POS);
        }
        helper.succeed();
    }

    /** (h) オンに戻すと、その場で一番多いアイテムのスロットが選ばれる。 */
    public static void reenablingRestoresMostAbundantItem(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        StorageBlockEntity storage = place(helper, ModBlocks.CHEST.get());
        put(storage, 0, Items.STONE, 40);
        put(storage, 1, Items.DIRT, 5);
        flush();
        AutoDisplayFeature.setAutoDisplayDisabled(level, storage, true);
        put(storage, 1, Items.DIRT, 50);
        flush();

        AutoDisplayFeature.setAutoDisplayDisabled(level, storage, false);

        if (AutoDisplayFeature.isAutoDisplayDisabled(level, storage)) {
            fail(helper, "re-enabling must clear the disabled record", POS);
        }
        if (!DISPLAY.displaySlots(storage).equals(List.of(1))) {
            fail(helper, "dirt (55) should be selected again, got " + DISPLAY.displaySlots(storage), POS);
        }
        if (AutoDisplaySavedData.get(level).get(storage.getBlockPos()) == null) {
            fail(helper, "the restored selection should be recorded as auto-managed", POS);
        }
        helper.succeed();
    }

    /** (i) 同じ位置に置いた別の箱は、前の箱のオフを引き継がない。 */
    public static void replacementChestDoesNotInheritDisabledState(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        StorageBlockEntity storage = place(helper, ModBlocks.CHEST.get());
        put(storage, 0, Items.STONE, 40);
        flush();
        Optional<UUID> firstContentsId = DISPLAY.contentsId(storage);
        AutoDisplayFeature.setAutoDisplayDisabled(level, storage, true);

        helper.setBlock(POS, net.minecraft.world.level.block.Blocks.AIR);
        StorageBlockEntity replacement = place(helper, ModBlocks.CHEST.get());
        put(replacement, 0, Items.STONE, 40);

        if (DISPLAY.contentsId(replacement).equals(firstContentsId)) {
            fail(helper, "a replacement chest must have its own contents id", POS);
        }
        if (AutoDisplayFeature.isAutoDisplayDisabled(level, replacement)) {
            fail(helper, "a replacement chest must not inherit the disabled state", POS);
        }

        flush();

        if (!DISPLAY.displaySlots(replacement).equals(List.of(0))) {
            fail(helper, "auto display should work on the replacement chest, got " + DISPLAY.displaySlots(replacement), POS);
        }
        helper.succeed();
    }

    /** (d) SavedData の save→load 往復で、自動（記録あり）と手動（記録なし）の区別が保たれる。 */
    public static void savedDataRoundTripKeepsAutoAndManualDistinct(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AutoDisplaySavedData data = AutoDisplaySavedData.get(level);
        UUID contentsId = UUID.randomUUID();
        data.put(POS, contentsId, List.of(3));

        AutoDisplaySavedData loaded = AutoDisplaySavedData.loadFromTag(data.saveToTag());
        AutoDisplaySavedData.Entry entry = loaded.get(POS);
        if (entry == null) {
            fail(helper, "auto entry disappeared after save/load", POS);
        } else if (!entry.contentsId().equals(contentsId) || !entry.lastAutoSlots().equals(List.of(3))) {
            fail(helper, "auto entry changed after save/load: " + entry, POS);
        }

        data.remove(POS);
        AutoDisplaySavedData manual = AutoDisplaySavedData.loadFromTag(data.saveToTag());
        if (manual.get(POS) != null) {
            fail(helper, "a manually selected chest must have no entry after save/load", POS);
        }
        helper.succeed();
    }

    /** (f) 1.21.1 の形 {Entries:[{Pos:long, Contents:uuid, Slots:int[]}]} からも読める。 */
    public static void legacySavedDataFormatLoads(GameTestHelper helper) {
        UUID contentsId = UUID.randomUUID();
        BlockPos pos = new BlockPos(3, 64, -7);
        net.minecraft.nbt.CompoundTag entryTag = new net.minecraft.nbt.CompoundTag();
        entryTag.putLong("Pos", pos.asLong());
        entryTag.putIntArray("Contents", net.minecraft.core.UUIDUtil.uuidToIntArray(contentsId));
        entryTag.putIntArray("Slots", new int[]{2, 5});
        net.minecraft.nbt.ListTag entries = new net.minecraft.nbt.ListTag();
        entries.add(entryTag);
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        tag.put("Entries", entries);

        AutoDisplaySavedData loaded = AutoDisplaySavedData.loadFromTag(tag);
        AutoDisplaySavedData.Entry entry = loaded.get(pos);
        if (entry == null) {
            fail(helper, "legacy auto-display entry disappeared on load", POS);
        } else if (!entry.contentsId().equals(contentsId) || !entry.lastAutoSlots().equals(List.of(2, 5))) {
            fail(helper, "legacy auto-display entry changed on load: " + entry, POS);
        }
        helper.succeed();
    }

    /** (j) 1.21.1 の形で Entries が空でも DisabledEntries が復元される（黙殺されない）。 */
    public static void legacySavedDataWithEmptyEntriesRestoresDisabled(GameTestHelper helper) {
        UUID contentsId = UUID.randomUUID();
        BlockPos pos = new BlockPos(3, 64, -7);
        net.minecraft.nbt.CompoundTag disabledEntryTag = new net.minecraft.nbt.CompoundTag();
        disabledEntryTag.putLong("Pos", pos.asLong());
        disabledEntryTag.putIntArray("Contents", net.minecraft.core.UUIDUtil.uuidToIntArray(contentsId));
        net.minecraft.nbt.ListTag disabledEntries = new net.minecraft.nbt.ListTag();
        disabledEntries.add(disabledEntryTag);
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        tag.put("Entries", new net.minecraft.nbt.ListTag());
        tag.put("DisabledEntries", disabledEntries);

        AutoDisplaySavedData loaded = AutoDisplaySavedData.loadFromTag(tag);
        if (loaded.get(pos) != null) {
            fail(helper, "legacy empty Entries must not create an auto entry", POS);
        } else if (!loaded.isDisabled(pos, contentsId)) {
            fail(helper, "legacy DisabledEntries disappeared on load when Entries was empty", POS);
        } else if (!loaded.disabledPositions().contains(pos)) {
            fail(helper, "legacy disabled position missing after load", POS);
        }
        helper.succeed();
    }

    /** (e) Limited Barrel は対象外。中身を変えても前面表示は触らない。 */
    public static void ignoresLimitedBarrel(GameTestHelper helper) {
        BlockEntity blockEntity = place(helper, ModBlocks.LIMITED_BARREL_4.get());
        if (!(blockEntity instanceof LimitedBarrelBlockEntity)) {
            fail(helper, "expected a LimitedBarrelBlockEntity", POS);
        }
        if (DISPLAY.isSupported(blockEntity)) {
            fail(helper, "Limited Barrel must not be supported", POS);
        }

        List<Integer> before = DISPLAY.displaySlots(blockEntity);
        StorageBlockEntity storage = (StorageBlockEntity) blockEntity;
        put(storage, 0, Items.STONE, 4);
        put(storage, 1, Items.DIRT, 1);
        flush();

        if (!DISPLAY.displaySlots(blockEntity).equals(before)) {
            fail(helper, "Limited Barrel display changed from " + before + " to "
                    + DISPLAY.displaySlots(blockEntity), POS);
        }
        helper.succeed();
    }

    /** 26.3 では {@code fail(String, BlockPos)} が無いため、Component へ包んで渡す。 */
    private static void fail(GameTestHelper helper, String message, BlockPos pos) {
        helper.fail(Component.literal(message), pos);
    }
}
