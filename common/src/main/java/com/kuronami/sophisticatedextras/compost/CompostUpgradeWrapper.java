package com.kuronami.sophisticatedextras.compost;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ComposterBlock;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;
import net.p3pp3rf1y.sophisticatedcore.upgrades.FilterLogic;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IFilteredUpgrade;
import net.p3pp3rf1y.sophisticatedcore.upgrades.ITickableUpgrade;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeWrapperBase;

import java.util.function.Consumer;

public class CompostUpgradeWrapper extends UpgradeWrapperBase<CompostUpgradeWrapper, CompostUpgradeItem>
        implements ITickableUpgrade, IFilteredUpgrade {

    public static final int MAX_STAGE = 7;

    private static final int TICKS_PER_ACTION = 8;
    private static final String STAGE_TAG = "sophisticatedextrasCompostStage";
    /** 名前空間を付ける前のキー。残っていれば読んで新しいキーへ移す。 */
    private static final String LEGACY_STAGE_TAG = "compost_stage";

    private final FilterLogic filterLogic;
    private int ticks;

    public CompostUpgradeWrapper(IStorageWrapper storageWrapper, ItemStack upgrade,
                                 Consumer<ItemStack> upgradeSaveHandler) {
        super(storageWrapper, upgrade, upgradeSaveHandler);
        // 本体の入口が使えない時はフィルタ無しで持ち、tick で何もしない（落とさない）。
        FilterLogic created = CompostHostAccess.AVAILABLE
                ? CompostHostAccess.newFilterLogic(
                        upgrade, upgradeSaveHandler, upgradeItem.getFilterSlotCount())
                : null;
        if (created != null) {
            CompostHostAccess.ensureFilterSlotCount(created, upgradeItem.getFilterSlotCount());
            if (!created.isAllowList()) {
                created.setAllowList(true);
            }
        }
        this.filterLogic = created;
    }

    @Override
    public FilterLogic getFilterLogic() {
        return filterLogic;
    }

    public int getStage() {
        CustomData data = upgrade.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        if (data.contains(STAGE_TAG)) {
            return data.getUnsafe().getInt(STAGE_TAG);
        }
        if (data.contains(LEGACY_STAGE_TAG)) {
            int legacy = data.getUnsafe().getInt(LEGACY_STAGE_TAG);
            setStage(legacy);
            return legacy;
        }
        return 0;
    }

    private void setStage(int stage) {
        CustomData data = upgrade.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        CompoundTag tag = data.copyTag();
        tag.putInt(STAGE_TAG, stage);
        tag.remove(LEGACY_STAGE_TAG);
        upgrade.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        save();
    }

    @Override
    public void tick(Entity entity, Level level, BlockPos pos) {
        if (level == null || level.isClientSide || !isEnabled()) {
            return;
        }
        if (!CompostHostAccess.AVAILABLE || filterLogic == null) {
            return;
        }
        if (++ticks < TICKS_PER_ACTION) {
            return;
        }
        ticks = 0;

        // 対象は SS の箱だけ。リュック等に入れられた場合は何もしない
        // （以前の無条件キャストは ClassCastException の原因だった）。
        if (!(storageWrapper instanceof StorageWrapper storage)) {
            return;
        }
        if (CompostHostAccess.isFilterEmpty(filterLogic)) {
            return;
        }

        InventoryHandler inventory = storageWrapper.getInventoryHandler();
        int slots = storage.getNumberOfInventorySlots();
        int stage = getStage();
        if (stage >= MAX_STAGE) {
            ItemStack remainder = CompostHostAccess.insert(inventory, new ItemStack(Items.BONE_MEAL));
            if (remainder.isEmpty()) {
                setStage(0);
            }
            return;
        }

        for (int slot = 0; slot < slots; slot++) {
            ItemStack stack = CompostHostAccess.stackInSlot(inventory, slot);
            if (stack.isEmpty() || !filterLogic.matchesFilter(stack)) {
                continue;
            }
            Float chance = ComposterBlock.COMPOSTABLES.get(stack.getItem());
            if (chance == null) {
                continue;
            }
            if (CompostHostAccess.extract(inventory, slot).isEmpty()) {
                continue;
            }
            // Same rule as ComposterBlock.addItem: an empty composter always rises.
            if (stage == 0 || level.random.nextFloat() < chance) {
                setStage(stage + 1);
            }
            return;
        }
    }
}
