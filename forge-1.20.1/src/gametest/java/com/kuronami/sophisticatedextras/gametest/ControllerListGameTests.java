package com.kuronami.sophisticatedextras.gametest;

import com.kuronami.sophisticatedextras.Constants;
import com.kuronami.sophisticatedextras.controllerlist.ControllerListEntry;
import com.kuronami.sophisticatedextras.controllerlist.ControllerListService;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.p3pp3rf1y.sophisticatedcore.controller.ControllerBlockEntityBase;
import net.p3pp3rf1y.sophisticatedstorage.block.ControllerBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.init.ModBlocks;

import java.util.Map;

/**
 * コントローラ合算一覧のサーバー処理（合算・取り出し・投入）を実物の本体で確かめる。
 */
@GameTestHolder(Constants.MOD_ID)
public class ControllerListGameTests {

    private static final BlockPos CONTROLLER = new BlockPos(0, 1, 1);
    private static final BlockPos CHEST_A = new BlockPos(1, 1, 1);
    private static final BlockPos CHEST_B = new BlockPos(2, 1, 1);

    private record Rig(ControllerBlockEntity controller, StorageBlockEntity chestA, StorageBlockEntity chestB) {
    }

    /** Forge 1.20.1 には makeMockPlayer が無いため FakePlayer を持ち物クリアで使い回す。 */
    private static Player cleanFakePlayer(GameTestHelper helper) {
        Player player = net.minecraftforge.common.util.FakePlayerFactory.get(helper.getLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("sophisticatedextras-gametest".getBytes(java.nio.charset.StandardCharsets.UTF_8)), "sophisticatedextras-gametest"));
        for (int slot = 0; slot < 36; slot++) {
            player.getInventory().setItem(slot, ItemStack.EMPTY);
        }
        return player;
    }

    private static Rig place(GameTestHelper helper) {
        helper.setBlock(CONTROLLER, ModBlocks.CONTROLLER.get());
        helper.setBlock(CHEST_A, ModBlocks.CHEST.get());
        helper.setBlock(CHEST_B, ModBlocks.CHEST.get());
        BlockEntity controllerEntity = helper.getBlockEntity(CONTROLLER);
        BlockEntity chestAEntity = helper.getBlockEntity(CHEST_A);
        BlockEntity chestBEntity = helper.getBlockEntity(CHEST_B);
        if (!(controllerEntity instanceof ControllerBlockEntity controller)
                || !(chestAEntity instanceof StorageBlockEntity chestA)
                || !(chestBEntity instanceof StorageBlockEntity chestB)) {
            throw new IllegalStateException("expected controller and two storage block entities");
        }
        controller.searchAndAddBoundables();
        link(controller, chestA);
        link(controller, chestB);
        return new Rig(controller, chestA, chestB);
    }

    private static void link(ControllerBlockEntity controller, StorageBlockEntity chest) {
        chest.linkToController(controller.getBlockPos());
        controller.addStorage(chest.getBlockPos());
    }

    private static void put(StorageBlockEntity chest, int slot, Item item, int count) {
        ItemStack remainder = chest.getStorageWrapper().getInventoryHandler()
                .insertItem(slot, new ItemStack(item, count), false);
        if (!remainder.isEmpty()) {
            throw new IllegalStateException("could not put " + count + " of " + item + " in slot " + slot);
        }
    }

    private static long total(ControllerBlockEntityBase controller, Item item) {
        Map<ControllerListEntry.StackKey, ControllerListEntry> totals = ControllerListService.aggregate(controller);
        long sum = 0;
        for (ControllerListEntry entry : totals.values()) {
            if (entry.template().getItem() == item) {
                sum += entry.count();
            }
        }
        return sum;
    }

    private static int countIn(StorageBlockEntity chest, Item item) {
        int total = 0;
        var inventory = chest.getStorageWrapper().getInventoryHandler();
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
    public static void aggregateSumsBothChests(GameTestHelper helper) {
        Rig rig = place(helper);
        put(rig.chestA(), 0, Items.IRON_INGOT, 64);
        put(rig.chestA(), 1, Items.IRON_INGOT, 13);
        put(rig.chestB(), 0, Items.IRON_INGOT, 32);
        put(rig.chestB(), 1, Items.GOLD_INGOT, 5);
        long iron = total(rig.controller(), Items.IRON_INGOT);
        long gold = total(rig.controller(), Items.GOLD_INGOT);
        if (iron != 109) {
            helper.fail("iron should aggregate to 109 across both chests, got " + iron, CONTROLLER);
        }
        if (gold != 5) {
            helper.fail("gold should aggregate to 5, got " + gold, CONTROLLER);
        }
        helper.succeed();
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty3x3x3")
    public static void extractToPlayerInventoryMovesOneStack(GameTestHelper helper) {
        Rig rig = place(helper);
        put(rig.chestA(), 0, Items.IRON_INGOT, 64);
        put(rig.chestB(), 0, Items.IRON_INGOT, 40);
        Player player = cleanFakePlayer(helper);
        int moved = ControllerListService.moveToPlayerInventory(rig.controller(), player,
                new ItemStack(Items.IRON_INGOT), 64);
        if (moved != 64) {
            helper.fail("one stack of 64 should move to the player, got " + moved, CONTROLLER);
        }
        int inPlayer = 0;
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(Items.IRON_INGOT)) {
                inPlayer += stack.getCount();
            }
        }
        if (inPlayer != 64) {
            helper.fail("player should hold 64 iron, got " + inPlayer, CONTROLLER);
        }
        if (countIn(rig.chestA(), Items.IRON_INGOT) + countIn(rig.chestB(), Items.IRON_INGOT) != 40) {
            helper.fail("chests should keep the other 40 iron", CONTROLLER);
        }
        helper.succeed();
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty3x3x3")
    public static void requestsBeyondStockMoveNothing(GameTestHelper helper) {
        Rig rig = place(helper);
        put(rig.chestA(), 0, Items.IRON_INGOT, 10);
        // 持っていない物を要求する。
        Player player = cleanFakePlayer(helper);
        ItemStack absent = ControllerListService.extractMatching(rig.controller(), new ItemStack(Items.DIAMOND), 64);
        if (!absent.isEmpty()) {
            helper.fail("extracting an absent item must return empty", CONTROLLER);
        }
        int movedAbsent = ControllerListService.moveToPlayerInventory(rig.controller(), player,
                new ItemStack(Items.DIAMOND), 64);
        if (movedAbsent != 0) {
            helper.fail("moving an absent item must move 0, got " + movedAbsent, CONTROLLER);
        }
        // ある物の要求が手持ちより多い時は、手持ち分だけ動く。
        ItemStack taken = ControllerListService.extractMatching(rig.controller(), new ItemStack(Items.IRON_INGOT), 64);
        if (taken.getCount() != 10) {
            helper.fail("extracting more than stock should take only the 10 in stock, got " + taken.getCount(), CONTROLLER);
        }
        if (total(rig.controller(), Items.IRON_INGOT) != 0) {
            helper.fail("all 10 iron should be gone after extracting the whole stock", CONTROLLER);
        }
        helper.succeed();
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty3x3x3")
    public static void insertIntoControllerAddsToAggregate(GameTestHelper helper) {
        Rig rig = place(helper);
        put(rig.chestA(), 0, Items.IRON_INGOT, 20);
        ItemStack remainder = ControllerListService.insertToController(rig.controller(), new ItemStack(Items.IRON_INGOT, 44));
        if (!remainder.isEmpty()) {
            helper.fail("44 iron should fully insert, remainder " + remainder, CONTROLLER);
        }
        if (total(rig.controller(), Items.IRON_INGOT) != 64) {
            helper.fail("aggregate should be 64 after insert, got " + total(rig.controller(), Items.IRON_INGOT), CONTROLLER);
        }
        helper.succeed();
    }
}
