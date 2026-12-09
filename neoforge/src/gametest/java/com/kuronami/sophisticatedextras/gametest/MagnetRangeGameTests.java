package com.kuronami.sophisticatedextras.gametest;

import com.kuronami.sophisticatedextras.Constants;
import com.kuronami.sophisticatedextras.magnetrange.MagnetRangeAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.init.ModBlocks;
import net.p3pp3rf1y.sophisticatedstorage.init.ModItems;

import java.util.List;

@GameTestHolder(Constants.MOD_ID)
public class MagnetRangeGameTests {

    private static final BlockPos POS = new BlockPos(1, 1, 1);

    private static StorageBlockEntity place(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.CHEST.get());
        BlockEntity blockEntity = helper.getBlockEntity(POS);
        if (!(blockEntity instanceof StorageBlockEntity storage)) {
            throw new IllegalStateException("no storage block entity");
        }
        ItemStack remainder = storage.getStorageWrapper().getUpgradeHandler()
                .insertItem(0, new ItemStack(ModItems.MAGNET_UPGRADE.get()), false);
        if (!remainder.isEmpty()) {
            throw new IllegalStateException("could not insert the magnet upgrade");
        }
        return storage;
    }

    private static MagnetUpgradeWrapper wrapper(StorageBlockEntity storage) {
        List<MagnetUpgradeWrapper> wrappers = storage.getStorageWrapper().getUpgradeHandler()
                .getWrappersThatImplement(MagnetUpgradeWrapper.class);
        return wrappers.isEmpty() ? null : wrappers.get(0);
    }

    private static int count(StorageBlockEntity storage, Item item) {
        int total = 0;
        var inventory = storage.getStorageWrapper().getInventoryHandler();
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.getItem() == item) {
                total += stack.getCount();
            }
        }
        return total;
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty3x3x3")
    public static void rangeTwoPicksUpNearItemButNotFarItem(GameTestHelper helper) {
        if (helper.getLevel().isClientSide()) {
            helper.fail("server only", POS);
        }
        StorageBlockEntity storage = place(helper);
        MagnetUpgradeWrapper wrapper = wrapper(storage);
        if (wrapper == null) {
            helper.fail("no magnet upgrade wrapper", POS);
            return;
        }
        int vanilla = MagnetRangeAccess.vanillaRadius(wrapper.getUpgradeStack());
        if (vanilla < 3) {
            helper.fail("the basic magnet range should be at least 3, got " + vanilla, POS);
            return;
        }
        MagnetRangeAccess.setRange(wrapper, 2);

        // 保存値がアップグレードのスタックに残ること（箱を壊しても抜いても残る保存先）。
        if (MagnetRangeAccess.savedRange(wrapper.getUpgradeStack()).orElse(-1) != 2
                || MagnetRangeAccess.effectiveRadius(wrapper.getUpgradeStack()) != 2) {
            helper.fail("range 2 should be saved on the upgrade stack", POS);
            return;
        }
        // 本来値を超える保存値は本来値に丸める。
        MagnetRangeAccess.setRange(wrapper, 99);
        if (MagnetRangeAccess.effectiveRadius(wrapper.getUpgradeStack()) != vanilla) {
            helper.fail("a saved range above the vanilla range should clamp to " + vanilla, POS);
            return;
        }
        MagnetRangeAccess.setRange(wrapper, 2);

        BlockPos abs = helper.absolutePos(POS);
        // ブロックの角を基準に +2 と +4。半径2では +4 は届かず、本来値3では届く位置。
        ItemEntity near = new ItemEntity(helper.getLevel(),
                abs.getX() + 2.0, abs.getY() + 1.0, abs.getZ() + 0.5, new ItemStack(Items.DIAMOND));
        ItemEntity far = new ItemEntity(helper.getLevel(),
                abs.getX() + 4.0, abs.getY() + 1.0, abs.getZ() + 0.5, new ItemStack(Items.EMERALD));
        helper.getLevel().addFreshEntity(near);
        helper.getLevel().addFreshEntity(far);

        wrapper.tick(null, helper.getLevel(), abs);

        if (count(storage, Items.DIAMOND) != 1) {
            helper.fail("the item at distance 2 should be picked up, diamonds in chest = "
                    + count(storage, Items.DIAMOND), POS);
        }
        if (count(storage, Items.EMERALD) != 0) {
            helper.fail("the item at distance 4 must not be picked up with range 2, emeralds in chest = "
                    + count(storage, Items.EMERALD), POS);
        }
        helper.succeed();
    }
}
