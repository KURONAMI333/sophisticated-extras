package com.kuronami.sophisticatedextras.gametest;

import com.kuronami.sophisticatedextras.Constants;
import com.kuronami.sophisticatedextras.filterfaces.FilterFaceAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;
import net.p3pp3rf1y.sophisticatedcore.upgrades.filter.FilterUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.init.ModBlocks;
import net.p3pp3rf1y.sophisticatedstorage.init.ModItems;

import java.util.EnumSet;
import java.util.List;

@GameTestHolder(Constants.MOD_ID)
public class FilterFaceGameTests {

    private static final BlockPos POS = new BlockPos(1, 1, 1);

    private static StorageBlockEntity place(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.CHEST.get());
        BlockEntity blockEntity = helper.getBlockEntity(POS);
        if (!(blockEntity instanceof StorageBlockEntity storage)) {
            throw new IllegalStateException("no storage block entity");
        }
        ItemStack remainder = storage.getStorageWrapper().getUpgradeHandler()
                .insertItem(0, new ItemStack(ModItems.FILTER_UPGRADE.get()), false);
        if (!remainder.isEmpty()) {
            throw new IllegalStateException("could not insert the filter upgrade");
        }
        return storage;
    }

    private static FilterUpgradeWrapper wrapper(StorageBlockEntity storage) {
        List<FilterUpgradeWrapper> wrappers = storage.getStorageWrapper().getUpgradeHandler()
                .getWrappersThatImplement(FilterUpgradeWrapper.class);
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

    /** 面ハンドラで1つ入れてみて、残り（弾かれたら入れたもの）を返す。 */
    private static ItemStack insertFrom(StorageBlockEntity storage, Direction face, Item item) {
        IItemHandler handler = storage.getCapability(ForgeCapabilities.ITEM_HANDLER, face)
                .orElseThrow(() -> new IllegalStateException("no external handler for face " + face));
        return handler.insertItem(0, new ItemStack(item), false);
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty3x3x3")
    public static void selectedFaceFiltersOtherFacesDoNot(GameTestHelper helper) {
        StorageBlockEntity storage = place(helper);
        FilterUpgradeWrapper wrapper = wrapper(storage);
        if (wrapper == null) {
            helper.fail("no filter upgrade wrapper", POS);
            return;
        }
        wrapper.getFilterLogic().setAllowList(true);
        wrapper.getFilterLogic().getFilterHandler().setStackInSlot(0, new ItemStack(Items.STONE));
        FilterFaceAccess.setFaces(wrapper, EnumSet.of(Direction.DOWN));

        if (FilterFaceAccess.getFaces(wrapper.getUpgradeStack())
                .equals(EnumSet.of(Direction.DOWN)) == false) {
            helper.fail("the face selection should be saved on the upgrade stack", POS);
            return;
        }

        // 下面だけが対象：土は弾かれ、石は入る。
        if (insertFrom(storage, Direction.DOWN, Items.DIRT).isEmpty()) {
            helper.fail("dirt from below must be blocked by the stone filter", POS);
            return;
        }
        if (!insertFrom(storage, Direction.DOWN, Items.STONE).isEmpty()
                || count(storage, Items.STONE) != 1) {
            helper.fail("stone from below should be accepted", POS);
            return;
        }
        // 横の面は対象外：土も入る。
        if (!insertFrom(storage, Direction.NORTH, Items.DIRT).isEmpty()
                || count(storage, Items.DIRT) != 1) {
            helper.fail("dirt from the side should be accepted when only DOWN is selected", POS);
            return;
        }

        // 面を0個に戻すと全部の面に効く。
        FilterFaceAccess.setFaces(wrapper, EnumSet.noneOf(Direction.class));
        if (insertFrom(storage, Direction.DOWN, Items.EMERALD).isEmpty()) {
            helper.fail("with no faces selected the filter should block below, emeralds=" + count(storage, Items.EMERALD), POS);
            return;
        }
        if (insertFrom(storage, Direction.NORTH, Items.EMERALD).isEmpty()
                || count(storage, Items.EMERALD) != 0) {
            helper.fail("with no faces selected the filter should block the side, emeralds=" + count(storage, Items.EMERALD), POS);
            return;
        }
        helper.succeed();
    }
}
