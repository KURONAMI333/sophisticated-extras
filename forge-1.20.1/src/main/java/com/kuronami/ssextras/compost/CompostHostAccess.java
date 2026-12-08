package com.kuronami.ssextras.compost;

import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;
import net.p3pp3rf1y.sophisticatedcore.upgrades.FilterLogic;

import java.util.function.Consumer;

/**
 * コンポストが本体のフィルタとインベントリへ触る入口。
 *
 * <p>Forge 1.20.1（Core 1.5.44）では {@code FilterLogic} の3引数コンストラクタが
 * そのまま使え、InventoryHandler のメソッドも公開されているため、反射は不要。
 * スロット数の保証もコンストラクタ側が行う（1.21.1 の Fabric ポートのような
 * 保存リストからの再構築は無い）。
 */
public final class CompostHostAccess {

    /** 本体の入口が揃っているか。この版では常時 true（直接呼び出し）。 */
    public static final boolean AVAILABLE = true;

    private CompostHostAccess() {
    }

    public static FilterLogic newFilterLogic(ItemStack upgrade, Consumer<ItemStack> saveHandler, int slots) {
        return new FilterLogic(upgrade, saveHandler, slots);
    }

    /**
     * 3引数コンストラクタがスロット数を保証するため、何もしない。
     * （1.21.1 版にあった保存リストのパディングはこの版には要らない。）
     */
    public static void ensureFilterSlotCount(FilterLogic filterLogic, int slots) {
    }

    public static ItemStack stackInSlot(InventoryHandler inventory, int slot) {
        ItemStack stack = inventory.getStackInSlot(slot);
        return stack == null ? ItemStack.EMPTY : stack;
    }

    public static ItemStack insert(InventoryHandler inventory, ItemStack stack) {
        ItemStack remainder = inventory.insertItem(stack, false);
        return remainder == null ? ItemStack.EMPTY : remainder;
    }

    public static ItemStack extract(InventoryHandler inventory, int slot) {
        ItemStack taken = inventory.extractItem(slot, 1, false);
        return taken == null ? ItemStack.EMPTY : taken;
    }

    public static boolean isFilterEmpty(FilterLogic filterLogic) {
        if (filterLogic == null) {
            return true;
        }
        return filterLogic.getFilterHandler().hasOnlyEmptyFilters();
    }
}
