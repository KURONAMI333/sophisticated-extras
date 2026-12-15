package com.kuronami.sophisticatedextras.gametest;

import com.kuronami.sophisticatedextras.Constants;
import com.kuronami.sophisticatedextras.autodisplay.AutoDisplayFeature;
import com.kuronami.sophisticatedextras.autodisplay.AutoDisplaySavedData;
import com.kuronami.sophisticatedextras.platform.Services;
import com.kuronami.sophisticatedextras.platform.services.IStorageDisplayAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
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
@GameTestHolder(Constants.MOD_ID)
public class AutoDisplayGameTests {

    private static final BlockPos POS = new BlockPos(1, 1, 1);
    private static final IStorageDisplayAccess DISPLAY = Services.load(IStorageDisplayAccess.class);

    private static StorageBlockEntity place(GameTestHelper helper, net.minecraft.world.level.block.Block block) {
        helper.setBlock(POS, block);
        if (!(helper.getBlockEntity(POS) instanceof StorageBlockEntity storage)) {
            helper.fail("no storage block entity after placing " + block, POS);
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
                .insertItem(slot, new ItemStack(item, count), false);
        if (!remainder.isEmpty()) {
            throw new IllegalStateException("could not put " + count + " of " + item + " into slot " + slot);
        }
    }

    private static void flush() {
        AutoDisplayFeature.endServerTick();
    }

    /** (a) 中身を入れ替えると、合計数が最多のアイテムのスロットへ表示が移る。 */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty3x3x3")
    public static void switchesToMostAbundantItem(GameTestHelper helper) {
        StorageBlockEntity storage = place(helper, ModBlocks.CHEST.get());
        put(storage, 0, Items.STONE, 40);
        put(storage, 1, Items.DIRT, 5);
        flush();

        if (!DISPLAY.displaySlots(storage).equals(List.of(0))) {
            helper.fail("stone (40) should be shown in slot 0, got " + DISPLAY.displaySlots(storage), POS);
        }

        put(storage, 1, Items.DIRT, 50);
        flush();

        if (!DISPLAY.displaySlots(storage).equals(List.of(1))) {
            helper.fail("dirt (55) should take over slot 1, got " + DISPLAY.displaySlots(storage), POS);
        }
        helper.succeed();
    }

    /** (b) プレイヤーが設定画面で選んだ表示は、自動処理に上書きされない。 */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty3x3x3")
    public static void keepsManuallySelectedSlot(GameTestHelper helper) {
        StorageBlockEntity storage = place(helper, ModBlocks.CHEST.get());
        put(storage, 0, Items.STONE, 40);
        put(storage, 1, Items.DIRT, 5);

        display(storage).selectSlot(1);
        flush();

        if (!DISPLAY.displaySlots(storage).equals(List.of(1))) {
            helper.fail("manual slot 1 must stay selected, got " + DISPLAY.displaySlots(storage), POS);
        }
        if (AutoDisplaySavedData.get(helper.getLevel()).get(storage.getBlockPos()) != null) {
            helper.fail("a manually selected chest must not be recorded as auto-managed", POS);
        }
        helper.succeed();
    }

    /** (c) 選択を全部外すと、自動表示に戻る。 */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty3x3x3")
    public static void returnsToAutoWhenAllSelectionsRemoved(GameTestHelper helper) {
        StorageBlockEntity storage = place(helper, ModBlocks.CHEST.get());
        put(storage, 0, Items.STONE, 40);
        put(storage, 1, Items.DIRT, 5);
        flush();

        if (!DISPLAY.displaySlots(storage).equals(List.of(0))) {
            helper.fail("setup: stone should be shown first, got " + DISPLAY.displaySlots(storage), POS);
        }
        if (AutoDisplaySavedData.get(helper.getLevel()).get(storage.getBlockPos()) == null) {
            helper.fail("setup: first auto selection should be recorded", POS);
        }
        display(storage).unselectSlot(0);
        if (!DISPLAY.displaySlots(storage).isEmpty()) {
            helper.fail("setup: all selections should be removed", POS);
        }

        flush();

        if (!DISPLAY.displaySlots(storage).equals(List.of(0))) {
            helper.fail("auto display should come back at slot 0, got " + DISPLAY.displaySlots(storage), POS);
        }
        if (AutoDisplaySavedData.get(helper.getLevel()).get(storage.getBlockPos()) == null) {
            helper.fail("the returned slot should be recorded as auto-managed", POS);
        }
        helper.succeed();
    }

    /** (g) 自動ラベル表示をオフにした箱は表示が消え、中身が変わってもオンに戻らない。 */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty3x3x3")
    public static void disabledChestStaysOffWhenItemsChange(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        StorageBlockEntity storage = place(helper, ModBlocks.CHEST.get());
        put(storage, 0, Items.STONE, 40);
        put(storage, 1, Items.DIRT, 5);
        flush();
        if (!DISPLAY.displaySlots(storage).equals(List.of(0))) {
            helper.fail("setup: stone should be shown first, got " + DISPLAY.displaySlots(storage), POS);
        }

        AutoDisplayFeature.setAutoDisplayDisabled(level, storage, true);

        if (!DISPLAY.displaySlots(storage).isEmpty()) {
            helper.fail("disabling must clear the automatic selection, got " + DISPLAY.displaySlots(storage), POS);
        }
        if (!AutoDisplayFeature.isAutoDisplayDisabled(level, storage)) {
            helper.fail("the chest must report auto display as disabled", POS);
        }
        if (AutoDisplaySavedData.get(level).get(storage.getBlockPos()) != null) {
            helper.fail("disabling must drop the automatic entry", POS);
        }

        put(storage, 1, Items.DIRT, 50);
        flush();

        if (!DISPLAY.displaySlots(storage).isEmpty()) {
            helper.fail("a disabled chest must stay off when items change, got " + DISPLAY.displaySlots(storage), POS);
        }
        if (!AutoDisplayFeature.isAutoDisplayDisabled(level, storage)) {
            helper.fail("the chest must still report auto display as disabled", POS);
        }
        helper.succeed();
    }

    /** (h) オンに戻すと、その場で一番多いアイテムのスロットが選ばれる。 */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty3x3x3")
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
            helper.fail("re-enabling must clear the disabled record", POS);
        }
        if (!DISPLAY.displaySlots(storage).equals(List.of(1))) {
            helper.fail("dirt (55) should be selected again, got " + DISPLAY.displaySlots(storage), POS);
        }
        if (AutoDisplaySavedData.get(level).get(storage.getBlockPos()) == null) {
            helper.fail("the restored selection should be recorded as auto-managed", POS);
        }
        helper.succeed();
    }

    /** (i) 同じ位置に置いた別の箱は、前の箱のオフを引き継がない。 */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty3x3x3")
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
            helper.fail("a replacement chest must have its own contents id", POS);
        }
        if (AutoDisplayFeature.isAutoDisplayDisabled(level, replacement)) {
            helper.fail("a replacement chest must not inherit the disabled state", POS);
        }

        flush();

        if (!DISPLAY.displaySlots(replacement).equals(List.of(0))) {
            helper.fail("auto display should work on the replacement chest, got " + DISPLAY.displaySlots(replacement), POS);
        }
        helper.succeed();
    }

    /** (d) SavedData の save→load 往復で、自動（記録あり）と手動（記録なし）の区別が保たれる。 */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty3x3x3")
    public static void savedDataRoundTripKeepsAutoAndManualDistinct(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AutoDisplaySavedData data = AutoDisplaySavedData.get(level);
        UUID contentsId = UUID.randomUUID();
        data.put(POS, contentsId, List.of(3));

        AutoDisplaySavedData loaded = AutoDisplaySavedData.load(
                data.save(new CompoundTag(), level.registryAccess()), level.registryAccess());
        AutoDisplaySavedData.Entry entry = loaded.get(POS);
        if (entry == null) {
            helper.fail("auto entry disappeared after save/load", POS);
        } else if (!entry.contentsId().equals(contentsId) || !entry.lastAutoSlots().equals(List.of(3))) {
            helper.fail("auto entry changed after save/load: " + entry, POS);
        }

        data.remove(POS);
        AutoDisplaySavedData manual = AutoDisplaySavedData.load(
                data.save(new CompoundTag(), level.registryAccess()), level.registryAccess());
        if (manual.get(POS) != null) {
            helper.fail("a manually selected chest must have no entry after save/load", POS);
        }
        helper.succeed();
    }

    /** (e) Limited Barrel は対象外。中身を変えても前面表示は触らない。 */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty3x3x3")
    public static void ignoresLimitedBarrel(GameTestHelper helper) {
        BlockEntity blockEntity = place(helper, ModBlocks.LIMITED_BARREL_4.get());
        if (!(blockEntity instanceof LimitedBarrelBlockEntity)) {
            helper.fail("expected a LimitedBarrelBlockEntity", POS);
        }
        if (DISPLAY.isSupported(blockEntity)) {
            helper.fail("Limited Barrel must not be supported", POS);
        }

        List<Integer> before = DISPLAY.displaySlots(blockEntity);
        StorageBlockEntity storage = (StorageBlockEntity) blockEntity;
        put(storage, 0, Items.STONE, 4);
        put(storage, 1, Items.DIRT, 1);
        flush();

        if (!DISPLAY.displaySlots(blockEntity).equals(before)) {
            helper.fail("Limited Barrel display changed from " + before + " to "
                    + DISPLAY.displaySlots(blockEntity), POS);
        }
        helper.succeed();
    }
}
