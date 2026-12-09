package com.kuronami.sophisticatedextras.compost;

import com.kuronami.sophisticatedextras.Constants;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;
import net.p3pp3rf1y.sophisticatedcore.upgrades.FilterLogic;

import java.lang.reflect.Constructor;
import java.util.function.Consumer;

/**
 * コンポストが本体のフィルタとインベントリへ触る入口。
 *
 * <p>Forge 1.20.1（Core 1.5.44）では {@code FilterLogic} の3引数コンストラクタが
 * そのまま使え、InventoryHandler のメソッドも公開されているため、呼び出しは直接行う。
 * スロット数の保証もコンストラクタ側が行う（1.21.1 の Fabric ポートのような
 * 保存リストからの再構築は無い）。
 *
 * <p>本体の版が上がってメソッド名がずれても起動で落ちないよう、入口の有無を
 * 起動時に反射で確かめ、欠けていれば WARN を1回出して {@link #AVAILABLE} を
 * 落とし、コンポストの機能だけを止める（アイテム自体は登録したままで、
 * tick で何もしない）。メソッドが消えた時の {@code NoSuchMethodError} は
 * {@code LinkageError} 系で {@code RuntimeException} の catch をすり抜けるため、
 * 反射で先に引く形にし、呼び出し側も合わせて握る。
 */
public final class CompostHostAccess {

    /** 反射で引いた入口が揃っているか。揃っていない時はコンポストを止める。 */
    public static final boolean AVAILABLE;

    static {
        boolean available;
        try {
            Constructor<FilterLogic> constructor = FilterLogic.class
                    .getConstructor(ItemStack.class, Consumer.class, int.class);
            InventoryHandler.class.getMethod("getStackInSlot", int.class);
            InventoryHandler.class.getMethod("insertItem", ItemStack.class, boolean.class);
            InventoryHandler.class.getMethod("extractItem", int.class, int.class, boolean.class);
            FilterLogic.class.getMethod("getFilterHandler");
            available = constructor != null;
        } catch (ReflectiveOperationException | LinkageError e) {
            Constants.LOG.warn("Sophisticated Core compost access is unavailable; the compost upgrade is disabled", e);
            available = false;
        }
        AVAILABLE = available;
    }

    private CompostHostAccess() {
    }

    public static FilterLogic newFilterLogic(ItemStack upgrade, Consumer<ItemStack> saveHandler, int slots) {
        if (!AVAILABLE) {
            return null;
        }
        try {
            return new FilterLogic(upgrade, saveHandler, slots);
        } catch (RuntimeException | LinkageError e) {
            Constants.LOG.warn("Could not create the upgrade filter", e);
            return null;
        }
    }

    /**
     * 3引数コンストラクタがスロット数を保証するため、何もしない。
     * （1.21.1 版にあった保存リストのパディングはこの版には要らない。）
     */
    public static void ensureFilterSlotCount(FilterLogic filterLogic, int slots) {
    }

    public static ItemStack stackInSlot(InventoryHandler inventory, int slot) {
        if (!AVAILABLE) {
            return ItemStack.EMPTY;
        }
        try {
            ItemStack stack = inventory.getStackInSlot(slot);
            return stack == null ? ItemStack.EMPTY : stack;
        } catch (RuntimeException | LinkageError e) {
            Constants.LOG.warn("Could not read inventory slot {}", slot, e);
            return ItemStack.EMPTY;
        }
    }

    public static ItemStack insert(InventoryHandler inventory, ItemStack stack) {
        if (!AVAILABLE || stack.isEmpty()) {
            return stack;
        }
        try {
            ItemStack remainder = inventory.insertItem(stack, false);
            return remainder == null ? ItemStack.EMPTY : remainder;
        } catch (RuntimeException | LinkageError e) {
            Constants.LOG.warn("Could not insert into the inventory", e);
            return stack;
        }
    }

    public static ItemStack extract(InventoryHandler inventory, int slot) {
        if (!AVAILABLE) {
            return ItemStack.EMPTY;
        }
        try {
            ItemStack taken = inventory.extractItem(slot, 1, false);
            return taken == null ? ItemStack.EMPTY : taken;
        } catch (RuntimeException | LinkageError e) {
            Constants.LOG.warn("Could not extract from inventory slot {}", slot, e);
            return ItemStack.EMPTY;
        }
    }

    public static boolean isFilterEmpty(FilterLogic filterLogic) {
        if (!AVAILABLE || filterLogic == null) {
            return true;
        }
        try {
            return filterLogic.getFilterHandler().hasOnlyEmptyFilters();
        } catch (RuntimeException | LinkageError e) {
            Constants.LOG.warn("Could not read the upgrade filter", e);
            return true;
        }
    }
}
