package com.kuronami.sophisticatedextras.compost;

import com.kuronami.sophisticatedextras.Constants;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;
import net.p3pp3rf1y.sophisticatedcore.upgrades.FilterLogic;

import java.lang.reflect.Constructor;
import java.util.function.Consumer;

/**
 * コンポストが本体のフィルタとインベントリを触る入口。
 *
 * <p>1.20.1 Fabric 版の本体は {@code FilterLogic} の3引数コンストラクタ
 * （親タグキーは既定の空文字）を持ち、ハンドラのサイズはその引数で決まる。
 * インベントリへの出し入れは Transfer API の transaction で行う。
 * 入口の有無は起動時に反射で確かめ、欠けていれば {@link #AVAILABLE} を落として
 * コンポストを止める（アイテム自体は登録したままで、tick で何もしない）。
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
            InventoryHandler.class.getMethod("insert", ItemVariant.class, long.class,
                    net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext.class);
            InventoryHandler.class.getMethod("extractSlot", int.class, ItemVariant.class, long.class,
                    net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext.class);
            FilterLogic.class.getMethod("getFilterHandler");
            available = constructor != null;
        } catch (ReflectiveOperationException e) {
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
        } catch (RuntimeException e) {
            Constants.LOG.warn("Could not create the upgrade filter", e);
            return null;
        }
    }

    /**
     * 1.20.1 では3引数コンストラクタのスロット数がそのままハンドラのサイズになる
     * （保存されたフィルタの数によらない）ため、詰め直しは要らない。
     */
    public static void ensureFilterSlotCount(FilterLogic filterLogic, int slots) {
        // no-op: サイズ合わせはコンストラクタ引数で済んでいる。
    }

    public static ItemStack stackInSlot(InventoryHandler inventory, int slot) {
        if (!AVAILABLE) {
            return ItemStack.EMPTY;
        }
        try {
            ItemStack stack = inventory.getStackInSlot(slot);
            return stack == null ? ItemStack.EMPTY : stack;
        } catch (RuntimeException e) {
            Constants.LOG.warn("Could not read inventory slot {}", slot, e);
            return ItemStack.EMPTY;
        }
    }

    /** 物をインベントリへ入れ、入らなかった分を返す。 */
    public static ItemStack insert(InventoryHandler inventory, ItemStack stack) {
        if (!AVAILABLE || stack.isEmpty()) {
            return stack;
        }
        try (Transaction tx = Transaction.openOuter()) {
            long inserted = inventory.insert(ItemVariant.of(stack), stack.getCount(), tx);
            if (inserted <= 0) {
                return stack;
            }
            tx.commit();
            long remaining = stack.getCount() - inserted;
            if (remaining <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack rest = stack.copy();
            rest.setCount((int) remaining);
            return rest;
        } catch (RuntimeException e) {
            Constants.LOG.warn("Could not insert into the inventory", e);
            return stack;
        }
    }

    /** 指定スロットから1つ取り出す。取れなければ空を返す。 */
    public static ItemStack extract(InventoryHandler inventory, int slot) {
        if (!AVAILABLE) {
            return ItemStack.EMPTY;
        }
        try {
            ItemStack present = inventory.getStackInSlot(slot);
            if (present == null || present.isEmpty()) {
                return ItemStack.EMPTY;
            }
            try (Transaction tx = Transaction.openOuter()) {
                long extracted = inventory.extractSlot(slot, ItemVariant.of(present), 1, tx);
                if (extracted <= 0) {
                    return ItemStack.EMPTY;
                }
                tx.commit();
                ItemStack result = present.copy();
                result.setCount((int) extracted);
                return result;
            }
        } catch (RuntimeException e) {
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
        } catch (RuntimeException e) {
            Constants.LOG.warn("Could not read the upgrade filter", e);
            return true;
        }
    }
}
