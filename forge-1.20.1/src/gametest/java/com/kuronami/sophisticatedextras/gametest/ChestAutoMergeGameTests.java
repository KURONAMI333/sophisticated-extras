package com.kuronami.sophisticatedextras.gametest;

import com.kuronami.sophisticatedextras.Config;
import com.kuronami.sophisticatedextras.Constants;
import com.kuronami.sophisticatedextras.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlock;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.init.ModBlocks;

/**
 * chestAutoMerge の設置経路と、本体 issue #958 の水没経路を確かめる。
 *
 * <p>チェストの設置は mock player の手持ちアイテムの useOn から行い、state を直接作らない。
 * 梱包は梱包テープが入れる packed 状態を本体の公開 API で再現する。
 */
@GameTestHolder(Constants.MOD_ID)
public class ChestAutoMergeGameTests {

    private static final BlockPos FIRST = new BlockPos(1, 1, 1);
    private static final int DIAMONDS = 7;

    private record Pair(BlockPos first, BlockPos second) {
    }

    private static Player chestPlayer(GameTestHelper helper) {
        // Forge 1.20.1 には makeMockPlayer が無いため FakePlayer を使う。
        Player player = net.minecraftforge.common.util.FakePlayerFactory.get(helper.getLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("sophisticatedextras-gametest".getBytes(java.nio.charset.StandardCharsets.UTF_8)), "sophisticatedextras-gametest"));
        player.getInventory().setItem(0, new ItemStack(ModBlocks.DIAMOND_CHEST_ITEM.get()));
        player.getAbilities().instabuild = true;
        player.setYRot(0.0F);
        player.setXRot(0.0F);
        return player;
    }

    private static void place(GameTestHelper helper, Player player, BlockPos clicked, Direction face) {
        BlockPos clickedAbs = helper.absolutePos(clicked);
        Vec3 hitVec = new Vec3(
                clickedAbs.getX() + 0.5 + face.getStepX() * 0.5,
                clickedAbs.getY() + 0.5 + face.getStepY() * 0.5,
                clickedAbs.getZ() + 0.5 + face.getStepZ() * 0.5);
        BlockHitResult hit = new BlockHitResult(hitVec, face, clickedAbs, false);
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (held.isEmpty()) {
            // mock player はクリエイティブでも手持ちが減るため、設置のたびに補充する。
            held = new ItemStack(ModBlocks.DIAMOND_CHEST_ITEM.get());
            player.getInventory().setItem(0, held);
        }
        var result = held.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        if (!result.consumesAction()) {
            helper.fail("chest placement did not consume the action: result=" + result
                    + " heldBefore=" + held.getCount()
                    + " heldNow=" + player.getItemInHand(InteractionHand.MAIN_HAND).getCount()
                    + " clicked=" + clicked + " face=" + face
                    + " targetState=" + helper.getLevel().getBlockState(clickedAbs.relative(face)).getBlock().getDescriptionId(),
                    clicked);
        }
    }

    private static Pair placeTwoChests(GameTestHelper helper, Player player, boolean sneakOnSecond) {
        helper.setBlock(FIRST.below(), Blocks.STONE);
        place(helper, player, FIRST.below(), Direction.UP);
        Direction facing = helper.getBlockState(FIRST).getValue(ChestBlock.FACING);
        BlockPos second = FIRST.relative(facing.getClockWise());
        if (sneakOnSecond) {
            player.setShiftKeyDown(true);
            try {
                place(helper, player, FIRST, facing.getClockWise());
            } finally {
                player.setShiftKeyDown(false);
            }
        } else {
            helper.setBlock(second.below(), Blocks.STONE);
            place(helper, player, second.below(), Direction.UP);
        }
        return new Pair(FIRST, second);
    }

    private static String describe(BlockState state) {
        if (state.getBlock() instanceof ChestBlock) {
            return state.getBlock().getDescriptionId()
                    + " TYPE=" + state.getValue(ChestBlock.TYPE)
                    + " WATERLOGGED=" + state.getValue(ChestBlock.WATERLOGGED);
        }
        return state.getBlock().getDescriptionId();
    }

    private static ChestType typeAt(GameTestHelper helper, BlockPos pos) {
        BlockState state = helper.getBlockState(pos);
        if (!(state.getBlock() instanceof ChestBlock)) {
            return null;
        }
        return state.getValue(ChestBlock.TYPE);
    }

    private static ChestBlockEntity chestAt(GameTestHelper helper, BlockPos pos) {
        var blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        return blockEntity instanceof ChestBlockEntity chest ? chest : null;
    }

    private static int diamondCount(ChestBlockEntity chest) {
        var inventory = chest.getMainStorageWrapper().getInventoryHandler();
        int total = 0;
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.getItem() == Items.DIAMOND) {
                total += stack.getCount();
            }
        }
        return total;
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty3x3x3")
    public static void nonSneakPlacementStaysSingleWhenAutoMergeDisabled(GameTestHelper helper) {
        boolean original = Services.PLATFORM.isChestAutoMerge();
        Config.CHEST_AUTO_MERGE.set(false);
        Pair pair;
        try {
            pair = placeTwoChests(helper, chestPlayer(helper), false);
        } finally {
            Config.CHEST_AUTO_MERGE.set(original);
        }
        if (typeAt(helper, pair.first()) != ChestType.SINGLE
                || typeAt(helper, pair.second()) != ChestType.SINGLE) {
            helper.fail("with chestAutoMerge=false both chests should stay SINGLE, first="
                    + describe(helper.getBlockState(pair.first()))
                    + " second=" + describe(helper.getBlockState(pair.second())), pair.first());
        }
        helper.succeed();
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty3x3x3")
    public static void sneakSidePlacementMergesWhenAutoMergeDisabled(GameTestHelper helper) {
        boolean original = Services.PLATFORM.isChestAutoMerge();
        Config.CHEST_AUTO_MERGE.set(false);
        Pair pair;
        try {
            pair = placeTwoChests(helper, chestPlayer(helper), true);
        } finally {
            Config.CHEST_AUTO_MERGE.set(original);
        }
        ChestType firstType = typeAt(helper, pair.first());
        ChestType secondType = typeAt(helper, pair.second());
        if (firstType == null || secondType == null
                || firstType == ChestType.SINGLE || secondType == ChestType.SINGLE
                || firstType == secondType) {
            helper.fail("sneak side placement should merge as LEFT/RIGHT even with chestAutoMerge=false, first="
                    + describe(helper.getBlockState(pair.first()))
                    + " second=" + describe(helper.getBlockState(pair.second())), pair.first());
        }
        helper.succeed();
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty3x3x3")
    public static void nonSneakPlacementMergesWhenAutoMergeEnabled(GameTestHelper helper) {
        boolean original = Services.PLATFORM.isChestAutoMerge();
        Config.CHEST_AUTO_MERGE.set(true);
        Pair pair;
        try {
            pair = placeTwoChests(helper, chestPlayer(helper), false);
        } finally {
            Config.CHEST_AUTO_MERGE.set(original);
        }
        ChestType firstType = typeAt(helper, pair.first());
        ChestType secondType = typeAt(helper, pair.second());
        if (firstType == null || secondType == null
                || firstType == ChestType.SINGLE || secondType == ChestType.SINGLE) {
            helper.fail("with chestAutoMerge=true normal placement should merge like the base mod, first="
                    + describe(helper.getBlockState(pair.first()))
                    + " second=" + describe(helper.getBlockState(pair.second())), pair.first());
        }
        helper.succeed();
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty3x3x3")
    public static void packedDoubleChestSurvivesWaterlogging(GameTestHelper helper) {
        packedDoubleChestSurvivesWaterlogging(helper, true);
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty3x3x3")
    public static void packedDoubleChestSurvivesWaterloggingWhenAutoMergeDisabled(GameTestHelper helper) {
        packedDoubleChestSurvivesWaterlogging(helper, false);
    }

    private static void packedDoubleChestSurvivesWaterlogging(GameTestHelper helper, boolean autoMerge) {
        boolean original = Services.PLATFORM.isChestAutoMerge();
        Config.CHEST_AUTO_MERGE.set(autoMerge);
        try {
            // ダブルにするのはスニーク側の合体で、chestAutoMerge の値によらず成立する。
            Pair pair = placeTwoChests(helper, chestPlayer(helper), true);

            ChestBlockEntity firstChest = chestAt(helper, pair.first());
            ChestBlockEntity secondChest = chestAt(helper, pair.second());
            if (firstChest == null || secondChest == null) {
                helper.fail("both halves need a chest block entity before packing, first="
                        + describe(helper.getBlockState(pair.first()))
                        + " second=" + describe(helper.getBlockState(pair.second())), pair.first());
                return;
            }
            ItemStack remainder = firstChest.getMainStorageWrapper().getInventoryHandler()
                    .insertItem(0, new ItemStack(Items.DIAMOND, DIAMONDS), false);
            if (!remainder.isEmpty() || diamondCount(firstChest) != DIAMONDS) {
                helper.fail("could not store the test diamonds, diamonds=" + diamondCount(firstChest), pair.first());
                return;
            }

            // 梱包テープが入れる状態は本体の packStorage が行う setPacked(true) である。
            firstChest.setPacked(true);
            secondChest.setPacked(true);

            // 水バケツが辿る placeLiquid と同じ経路で、片側だけ水没させる。
            BlockState firstState = helper.getBlockState(pair.first());
            boolean waterPlaced = ((LiquidBlockContainer) firstState.getBlock())
                    .placeLiquid(helper.getLevel(), helper.absolutePos(pair.first()), firstState,
                            Fluids.WATER.getSource(false));
            if (!waterPlaced) {
                helper.fail("placeLiquid should waterlog the first half", pair.first());
                return;
            }

            BlockState afterFirst = helper.getBlockState(pair.first());
            BlockState afterSecond = helper.getBlockState(pair.second());
            if (!(afterFirst.getBlock() instanceof ChestBlock)
                    || afterFirst.getValue(ChestBlock.TYPE) == ChestType.SINGLE
                    || !afterFirst.getValue(ChestBlock.WATERLOGGED)) {
                helper.fail("first half should remain a waterlogged double chest, was "
                        + describe(afterFirst), pair.first());
                return;
            }
            if (!(afterSecond.getBlock() instanceof ChestBlock)
                    || afterSecond.getValue(ChestBlock.TYPE) == ChestType.SINGLE) {
                helper.fail("second half should remain a double chest, was "
                        + describe(afterSecond), pair.second());
                return;
            }
            ChestBlockEntity afterFirstChest = chestAt(helper, pair.first());
            if (afterFirstChest == null) {
                helper.fail("first half lost its block entity, state=" + describe(afterFirst), pair.first());
                return;
            }
            ChestBlockEntity afterSecondChest = chestAt(helper, pair.second());
            if (afterSecondChest == null) {
                helper.fail("second half lost its block entity, state=" + describe(afterSecond), pair.second());
                return;
            }
            if (!afterFirstChest.isPacked() || !afterSecondChest.isPacked()) {
                helper.fail("both halves should stay packed, first=" + afterFirstChest.isPacked()
                        + " second=" + afterSecondChest.isPacked(), pair.first());
                return;
            }
            if (diamondCount(afterFirstChest) != DIAMONDS) {
                helper.fail("contents should survive waterlogging, diamonds="
                        + diamondCount(afterFirstChest), pair.first());
                return;
            }
            helper.succeed();
        } finally {
            Config.CHEST_AUTO_MERGE.set(original);
        }
    }
}
