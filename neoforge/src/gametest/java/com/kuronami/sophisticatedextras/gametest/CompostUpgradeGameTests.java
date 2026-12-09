package com.kuronami.sophisticatedextras.gametest;

import com.kuronami.sophisticatedextras.Constants;
import com.kuronami.sophisticatedextras.compost.CompostUpgradeItem;
import com.kuronami.sophisticatedextras.compost.CompostUpgradeWrapper;
import com.kuronami.sophisticatedextras.compost.NeoForgeCompostItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.tags.TagKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.init.ModBlocks;
import net.p3pp3rf1y.sophisticatedstorage.init.ModItems;

import java.lang.reflect.Proxy;
import java.util.List;

@GameTestHolder(Constants.MOD_ID)
public class CompostUpgradeGameTests {

    private static final BlockPos POS = new BlockPos(1, 1, 1);

    private static StorageBlockEntity place(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.CHEST.get());
        BlockEntity blockEntity = helper.getBlockEntity(POS);
        if (!(blockEntity instanceof StorageBlockEntity storage)) {
            throw new IllegalStateException("no storage block entity");
        }
        ItemStack remainder = storage.getStorageWrapper().getUpgradeHandler()
                .insertItem(0, new ItemStack(NeoForgeCompostItems.COMPOST_UPGRADE.get()), false);
        if (!remainder.isEmpty()) {
            throw new IllegalStateException("could not insert the compost upgrade");
        }
        return storage;
    }

    private static CompostUpgradeWrapper wrapper(StorageBlockEntity storage) {
        List<CompostUpgradeWrapper> wrappers = storage.getStorageWrapper().getUpgradeHandler()
                .getTypeWrappers(CompostUpgradeItem.TYPE);
        return wrappers.isEmpty() ? null : wrappers.get(0);
    }

    private static void filter(StorageBlockEntity storage, Item item) {
        CompostUpgradeWrapper wrapper = wrapper(storage);
        if (wrapper == null) {
            throw new IllegalStateException("no compost upgrade wrapper");
        }
        wrapper.getFilterLogic().getFilterHandler().setStackInSlot(0, new ItemStack(item));
    }

    private static void put(StorageBlockEntity storage, int slot, Item item, int count) {
        ItemStack remainder = storage.getStorageWrapper().getInventoryHandler()
                .insertItem(slot, new ItemStack(item, count), false);
        if (!remainder.isEmpty()) {
            throw new IllegalStateException("could not put " + count + " of " + item + " in slot " + slot);
        }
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

    private static void tick(GameTestHelper helper, StorageBlockEntity storage, int cycles) {
        for (int i = 0; i < cycles * 8; i++) {
            CompostUpgradeWrapper wrapper = wrapper(storage);
            if (wrapper == null) {
                throw new IllegalStateException("no compost upgrade wrapper during tick " + i);
            }
            wrapper.tick(null, helper.getLevel(), POS);
        }
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty3x3x3")
    public static void emptyFilterDoesNothing(GameTestHelper helper) {
        StorageBlockEntity storage = place(helper);
        put(storage, 0, Items.CAKE, 8);
        tick(helper, storage, 8);
        if (count(storage, Items.CAKE) != 8 || wrapper(storage).getStage() != 0) {
            helper.fail("an empty filter must not consume anything", POS);
        }
        helper.succeed();
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty3x3x3")
    public static void cakeRaisesStageAndOutputsBoneMeal(GameTestHelper helper) {
        if (ComposterBlock.COMPOSTABLES.get(Items.CAKE) != 1.0f) {
            helper.fail("cake must have a compost chance of 1.0 on 1.21.1", POS);
        }
        StorageBlockEntity storage = place(helper);
        put(storage, 0, Items.CAKE, 8);
        filter(storage, Items.CAKE);
        tick(helper, storage, 8);
        if (count(storage, Items.CAKE) != 1) {
            helper.fail("seven cakes should be consumed and the eighth left for the next cycle, got "
                    + count(storage, Items.CAKE), POS);
        }
        if (count(storage, Items.BONE_MEAL) != 1) {
            helper.fail("exactly one bone meal should have been produced, got "
                    + count(storage, Items.BONE_MEAL), POS);
        }
        if (wrapper(storage).getStage() != 0) {
            helper.fail("the stage should be back to 0, got " + wrapper(storage).getStage(), POS);
        }
        helper.succeed();
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty3x3x3")
    public static void matchingButNotCompostableItemStays(GameTestHelper helper) {
        StorageBlockEntity storage = place(helper);
        put(storage, 0, Items.STONE, 8);
        filter(storage, Items.STONE);
        tick(helper, storage, 8);
        if (count(storage, Items.STONE) != 8 || wrapper(storage).getStage() != 0) {
            helper.fail("stone matches the filter but must not be consumed", POS);
        }
        helper.succeed();
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty3x3x3")
    public static void fullChestWaitsBeforeConsuming(GameTestHelper helper) {
        StorageBlockEntity storage = place(helper);
        put(storage, 0, Items.CAKE, 7);
        filter(storage, Items.CAKE);
        tick(helper, storage, 7);
        if (wrapper(storage).getStage() != CompostUpgradeWrapper.MAX_STAGE) {
            helper.fail("setup: the stage should be 7, got " + wrapper(storage).getStage(), POS);
        }

        var inventory = storage.getStorageWrapper().getInventoryHandler();
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            inventory.setStackInSlot(slot, new ItemStack(Items.DIRT, 64));
        }
        inventory.setStackInSlot(0, new ItemStack(Items.CAKE));
        tick(helper, storage, 8);

        if (count(storage, Items.CAKE) != 1) {
            helper.fail("a full chest must not consume the compostable item", POS);
        }
        if (count(storage, Items.BONE_MEAL) != 0) {
            helper.fail("a full chest must not receive bone meal", POS);
        }
        if (wrapper(storage).getStage() != CompostUpgradeWrapper.MAX_STAGE) {
            helper.fail("the stage must stay at 7 while waiting", POS);
        }
        helper.succeed();
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty3x3x3")
    public static void compatibleOnlyWithStorageChest(GameTestHelper helper) {
        StorageBlockEntity storage = place(helper);
        CompostUpgradeItem item = NeoForgeCompostItems.COMPOST_UPGRADE.get();
        if (!item.isCompatibleWith(storage.getStorageWrapper())) {
            helper.fail("the compost upgrade must be compatible with a storage chest", POS);
        }
        // リュック等の別種の IStorageWrapper では互換にしない（型だけの偽物で確かめる）。
        IStorageWrapper other = (IStorageWrapper) Proxy.newProxyInstance(
                CompostUpgradeGameTests.class.getClassLoader(),
                new Class<?>[]{IStorageWrapper.class},
                (proxy, method, args) -> {
                    throw new UnsupportedOperationException(method.getName());
                });
        if (item.isCompatibleWith(other)) {
            helper.fail("the compost upgrade must not be compatible with non-storage wrappers", POS);
        }
        helper.succeed();
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty3x3x3")
    public static void compostAndMagnetShareAChest(GameTestHelper helper) {
        // 木の箱はアップグレード枠が1つしかないため、枠の多いダイヤの箱で同居を確かめる。
        helper.setBlock(POS, ModBlocks.DIAMOND_CHEST.get());
        BlockEntity blockEntity = helper.getBlockEntity(POS);
        if (!(blockEntity instanceof StorageBlockEntity storage)) {
            helper.fail("no storage block entity", POS);
            return;
        }
        var upgrades = storage.getStorageWrapper().getUpgradeHandler();
        if (upgrades.getSlots() < 2) {
            helper.fail("the diamond chest should have at least two upgrade slots", POS);
            return;
        }
        ItemStack compostRemainder = upgrades.insertItem(0,
                new ItemStack(NeoForgeCompostItems.COMPOST_UPGRADE.get()), false);
        if (!compostRemainder.isEmpty()) {
            helper.fail("could not insert the compost upgrade", POS);
            return;
        }
        int magnetSlot = -1;
        for (int slot = 1; slot < upgrades.getSlots(); slot++) {
            if (upgrades.getStackInSlot(slot).isEmpty()) {
                magnetSlot = slot;
                break;
            }
        }
        if (magnetSlot < 0) {
            helper.fail("no free upgrade slot next to the compost upgrade", POS);
            return;
        }
        ItemStack remainder = upgrades.insertItem(magnetSlot,
                new ItemStack(ModItems.MAGNET_UPGRADE.get()), false);
        if (!remainder.isEmpty()
                || upgrades.getStackInSlot(0).isEmpty()
                || upgrades.getStackInSlot(magnetSlot).isEmpty()) {
            helper.fail("the magnet upgrade should fit next to the compost upgrade", POS);
        }
        helper.succeed();
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty3x3x3")
    public static void compostStaysInStorageUpgradeTag(GameTestHelper helper) {
        TagKey<Item> tag = TagKey.create(Registries.ITEM,
                ResourceLocation.fromNamespaceAndPath("sophisticatedstorage", "upgrade"));
        if (!new ItemStack(NeoForgeCompostItems.COMPOST_UPGRADE.get()).is(tag)) {
            helper.fail("the compost upgrade must stay in the sophisticatedstorage:upgrade tag", POS);
        }
        helper.succeed();
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty3x3x3")
    public static void legacyStageKeyIsInherited(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.CHEST.get());
        BlockEntity blockEntity = helper.getBlockEntity(POS);
        if (!(blockEntity instanceof StorageBlockEntity storage)) {
            helper.fail("no storage block entity", POS);
            return;
        }
        ItemStack legacyStack = new ItemStack(NeoForgeCompostItems.COMPOST_UPGRADE.get());
        CompoundTag legacyTag = new CompoundTag();
        legacyTag.putInt("compost_stage", 3);
        legacyStack.set(DataComponents.CUSTOM_DATA, CustomData.of(legacyTag));
        ItemStack remainder = storage.getStorageWrapper().getUpgradeHandler()
                .insertItem(0, legacyStack, false);
        if (!remainder.isEmpty()) {
            helper.fail("could not insert the compost upgrade with a legacy stage", POS);
            return;
        }
        CompostUpgradeWrapper compostWrapper = wrapper(storage);
        if (compostWrapper == null || compostWrapper.getStage() != 3) {
            helper.fail("the stage should be inherited from the legacy key, got "
                    + (compostWrapper == null ? "no wrapper" : compostWrapper.getStage()), POS);
            return;
        }
        CustomData migrated = compostWrapper.getUpgradeStack()
                .getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        if (!migrated.contains("sophisticatedextrasCompostStage")
                || migrated.getUnsafe().getInt("sophisticatedextrasCompostStage") != 3
                || migrated.contains("compost_stage")) {
            helper.fail("the legacy stage should be migrated to sophisticatedextrasCompostStage", POS);
            return;
        }
        helper.succeed();
    }
}
