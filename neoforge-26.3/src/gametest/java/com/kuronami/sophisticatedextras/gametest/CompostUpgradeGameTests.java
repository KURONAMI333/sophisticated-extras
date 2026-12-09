package com.kuronami.sophisticatedextras.gametest;

import com.kuronami.sophisticatedextras.compost.CompostUpgradeItem;
import com.kuronami.sophisticatedextras.compost.CompostUpgradeWrapper;
import com.kuronami.sophisticatedextras.compost.NeoForgeCompostItems;
import com.kuronami.sophisticatedextras.Constants;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.tags.TagKey;
import net.minecraft.resources.Identifier;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.init.ModBlocks;
import net.p3pp3rf1y.sophisticatedstorage.init.ModItems;

import java.lang.reflect.Proxy;
import java.util.List;

public class CompostUpgradeGameTests {

    private static final BlockPos POS = new BlockPos(1, 1, 1);

    private static StorageBlockEntity place(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.CHEST.get());
        BlockEntity blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(POS));
        if (!(blockEntity instanceof StorageBlockEntity storage)) {
            throw new IllegalStateException("no storage block entity");
        }
        storage.getStorageWrapper().getUpgradeHandler()
                .setStackInSlot(0, new ItemStack(NeoForgeCompostItems.COMPOST_UPGRADE.get()));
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
        // ケーキは1スタック上限のアイテムなので、投入ではなく直接置く（上限を超えた個数で確かめるため）。
        storage.getStorageWrapper().getInventoryHandler().setStackInSlot(slot, new ItemStack(item, count));
    }

    private static int count(StorageBlockEntity storage, Item item) {
        int total = 0;
        var inventory = storage.getStorageWrapper().getInventoryHandler();
        for (int slot = 0; slot < inventory.size(); slot++) {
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

    public static void emptyFilterDoesNothing(GameTestHelper helper) {
        StorageBlockEntity storage = place(helper);
        put(storage, 0, Items.CAKE, 8);
        tick(helper, storage, 8);
        if (count(storage, Items.CAKE) != 8 || wrapper(storage).getStage() != 0) {
            fail(helper, "an empty filter must not consume anything", POS);
        }
        helper.succeed();
    }

    public static void cakeRaisesStageAndOutputsBoneMeal(GameTestHelper helper) {
        if (new ItemStack(Items.CAKE).get(DataComponents.COMPOSTABLE) == null) {
            fail(helper, "cake must be compostable", POS);
        }
        StorageBlockEntity storage = place(helper);
        put(storage, 0, Items.CAKE, 8);
        filter(storage, Items.CAKE);
        tick(helper, storage, 8);
        if (count(storage, Items.CAKE) != 1) {
            fail(helper, "seven cakes should be consumed and the eighth left for the next cycle, got "
                    + count(storage, Items.CAKE), POS);
        }
        if (count(storage, Items.BONE_MEAL) != 1) {
            fail(helper, "exactly one bone meal should have been produced, got "
                    + count(storage, Items.BONE_MEAL), POS);
        }
        if (wrapper(storage).getStage() != 0) {
            fail(helper, "the stage should be back to 0, got " + wrapper(storage).getStage(), POS);
        }
        helper.succeed();
    }

    public static void matchingButNotCompostableItemStays(GameTestHelper helper) {
        StorageBlockEntity storage = place(helper);
        put(storage, 0, Items.STONE, 8);
        filter(storage, Items.STONE);
        tick(helper, storage, 8);
        if (count(storage, Items.STONE) != 8 || wrapper(storage).getStage() != 0) {
            fail(helper, "stone matches the filter but must not be consumed", POS);
        }
        helper.succeed();
    }

    public static void fullChestWaitsBeforeConsuming(GameTestHelper helper) {
        StorageBlockEntity storage = place(helper);
        put(storage, 0, Items.CAKE, 7);
        filter(storage, Items.CAKE);
        tick(helper, storage, 7);
        if (wrapper(storage).getStage() != CompostUpgradeWrapper.MAX_STAGE) {
            fail(helper, "setup: the stage should be 7, got " + wrapper(storage).getStage(), POS);
        }

        var inventory = storage.getStorageWrapper().getInventoryHandler();
        for (int slot = 0; slot < inventory.size(); slot++) {
            inventory.setStackInSlot(slot, new ItemStack(Items.DIRT, 64));
        }
        inventory.setStackInSlot(0, new ItemStack(Items.CAKE));
        tick(helper, storage, 8);

        if (count(storage, Items.CAKE) != 1) {
            fail(helper, "a full chest must not consume the compostable item", POS);
        }
        if (count(storage, Items.BONE_MEAL) != 0) {
            fail(helper, "a full chest must not receive bone meal", POS);
        }
        if (wrapper(storage).getStage() != CompostUpgradeWrapper.MAX_STAGE) {
            fail(helper, "the stage must stay at 7 while waiting", POS);
        }
        helper.succeed();
    }

    public static void compatibleOnlyWithStorageChest(GameTestHelper helper) {
        StorageBlockEntity storage = place(helper);
        CompostUpgradeItem item = NeoForgeCompostItems.COMPOST_UPGRADE.get();
        if (!item.isCompatibleWith(storage.getStorageWrapper())) {
            fail(helper, "the compost upgrade must be compatible with a storage chest", POS);
        }
        // リュック等の別種の IStorageWrapper では互換にしない（型だけの偽物で確かめる）。
        IStorageWrapper other = (IStorageWrapper) Proxy.newProxyInstance(
                CompostUpgradeGameTests.class.getClassLoader(),
                new Class<?>[]{IStorageWrapper.class},
                (proxy, method, args) -> {
                    throw new UnsupportedOperationException(method.getName());
                });
        if (item.isCompatibleWith(other)) {
            fail(helper, "the compost upgrade must not be compatible with non-storage wrappers", POS);
        }
        helper.succeed();
    }

    public static void compostAndMagnetShareAChest(GameTestHelper helper) {
        // 木の箱はアップグレード枠が1つしかないため、枠の多いダイヤの箱で同居を確かめる。
        helper.setBlock(POS, ModBlocks.DIAMOND_CHEST.get());
        BlockEntity blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(POS));
        if (!(blockEntity instanceof StorageBlockEntity storage)) {
            fail(helper, "no storage block entity", POS);
            return;
        }
        var upgrades = storage.getStorageWrapper().getUpgradeHandler();
        if (upgrades.size() < 2) {
            fail(helper, "the diamond chest should have at least two upgrade slots", POS);
            return;
        }
        upgrades.setStackInSlot(0, new ItemStack(NeoForgeCompostItems.COMPOST_UPGRADE.get()));
        int magnetSlot = -1;
        for (int slot = 1; slot < upgrades.size(); slot++) {
            if (upgrades.getStackInSlot(slot).isEmpty()) {
                magnetSlot = slot;
                break;
            }
        }
        if (magnetSlot < 0) {
            fail(helper, "no free upgrade slot next to the compost upgrade", POS);
            return;
        }
        upgrades.setStackInSlot(magnetSlot, new ItemStack(ModItems.MAGNET_UPGRADE.get()));
        if (upgrades.getStackInSlot(0).isEmpty()
                || upgrades.getStackInSlot(magnetSlot).isEmpty()) {
            fail(helper, "the magnet upgrade should fit next to the compost upgrade", POS);
        }
        helper.succeed();
    }

    /** 配布 jar の data が読まれていること（レシピとタグ）の確認。pack.mcmeta が無いと読まれない。 */
    public static void compostRecipeAndUpgradeTagAreLoaded(GameTestHelper helper) {
        var recipeId = ResourceKey.create(Registries.RECIPE,
                Identifier.fromNamespaceAndPath(Constants.MOD_ID, "compost_upgrade"));
        if (helper.getLevel().recipeAccess().byKey(recipeId).isEmpty()) {
            fail(helper, "the compost upgrade recipe sophisticatedextras:compost_upgrade was not loaded", POS);
            return;
        }
        TagKey<Item> tag = TagKey.create(Registries.ITEM,
                Identifier.fromNamespaceAndPath("sophisticatedstorage", "upgrade"));
        if (!new ItemStack(NeoForgeCompostItems.COMPOST_UPGRADE.get()).is(tag)) {
            fail(helper, "the compost upgrade must be in the sophisticatedstorage:upgrade tag", POS);
            return;
        }
        helper.succeed();
    }

    public static void compostStaysInStorageUpgradeTag(GameTestHelper helper) {
        TagKey<Item> tag = TagKey.create(Registries.ITEM,
                Identifier.fromNamespaceAndPath("sophisticatedstorage", "upgrade"));
        if (!new ItemStack(NeoForgeCompostItems.COMPOST_UPGRADE.get()).is(tag)) {
            fail(helper, "the compost upgrade must stay in the sophisticatedstorage:upgrade tag", POS);
        }
        helper.succeed();
    }

    public static void legacyStageKeyIsInherited(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.CHEST.get());
        BlockEntity blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(POS));
        if (!(blockEntity instanceof StorageBlockEntity storage)) {
            fail(helper, "no storage block entity", POS);
            return;
        }
        ItemStack legacyStack = new ItemStack(NeoForgeCompostItems.COMPOST_UPGRADE.get());
        CompoundTag legacyTag = new CompoundTag();
        legacyTag.putInt("compost_stage", 3);
        legacyStack.set(DataComponents.CUSTOM_DATA, CustomData.of(legacyTag));
        storage.getStorageWrapper().getUpgradeHandler().setStackInSlot(0, legacyStack);
        CompostUpgradeWrapper compostWrapper = wrapper(storage);
        if (compostWrapper == null || compostWrapper.getStage() != 3) {
            fail(helper, "the stage should be inherited from the legacy key, got "
                    + (compostWrapper == null ? "no wrapper" : compostWrapper.getStage()), POS);
            return;
        }
        CompoundTag migratedTag = compostWrapper.getUpgradeStack()
                .getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!migratedTag.contains("sophisticatedextrasCompostStage")
                || migratedTag.getInt("sophisticatedextrasCompostStage").orElse(0) != 3
                || migratedTag.contains("compost_stage")) {
            fail(helper, "the legacy stage should be migrated to sophisticatedextrasCompostStage", POS);
            return;
        }
        helper.succeed();
    }

    /** 26.3 では {@code fail(String, BlockPos)} が無いため、Component へ包んで渡す。 */
    private static void fail(GameTestHelper helper, String message, BlockPos pos) {
        helper.fail(Component.literal(message), pos);
    }
}
