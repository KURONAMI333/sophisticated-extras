package com.kuronami.sophisticatedextras.compost;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.component.Compostable;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;
import net.p3pp3rf1y.sophisticatedcore.upgrades.FilterLogic;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IFilteredUpgrade;
import net.p3pp3rf1y.sophisticatedcore.upgrades.ITickableUpgrade;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeWrapperBase;

import java.util.Optional;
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
        CompoundTag tag = upgrade.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (tag.contains(STAGE_TAG)) {
            return tag.getInt(STAGE_TAG).orElse(0);
        }
        if (tag.contains(LEGACY_STAGE_TAG)) {
            int legacy = tag.getInt(LEGACY_STAGE_TAG).orElse(0);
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
        if (level == null || level.isClientSide() || !isEnabled()) {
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
            int result = compostResult(stack, level, pos, entity, stage);
            if (result < 0) {
                continue;
            }
            if (CompostHostAccess.extract(inventory, slot).isEmpty()) {
                continue;
            }
            if (result > 0) {
                setStage(stage + 1);
            }
            return;
        }
    }

    /**
     * 26.3 のバニラでは堆肥化できるかはアイテムの {@code COMPOSTABLE} コンポーネントが持ち、
     * 値は現在の層数で変わる。段 0 では必ず1段進み、それ以外は元の確率で進む
     * （バニラの数値配分 {@code always_add_one} / {@code low} 等の重みそのもの）。
     * 現在の段を模したコンポスターの BlockState を文脈へ渡して判定し、
     * 「対象外（-1）」「消費するが進まない（0）」「消費して進む（1）」を返す。
     */
    private static int compostResult(ItemStack stack, Level level, BlockPos pos, Entity entity, int stage) {
        Compostable compostable = stack.get(DataComponents.COMPOSTABLE);
        if (compostable == null || !(level instanceof ServerLevel serverLevel)) {
            return -1;
        }
        BlockState simulated = Blocks.COMPOSTER.defaultBlockState()
                .setValue(ComposterBlock.LEVEL, Math.min(stage, CompostUpgradeWrapper.MAX_STAGE));
        LootContext context = new LootContext.Builder(new LootParams.Builder(serverLevel)
                .withParameter(LootContextParams.BLOCK_STATE, simulated)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                .withOptionalParameter(LootContextParams.INTERACTING_ENTITY, entity)
                .create(LootContextParamSets.BLOCK_INTERACT))
                .create(Optional.empty());
        return compostable.layers().get(context, 0) > 0 ? 1 : 0;
    }

}
