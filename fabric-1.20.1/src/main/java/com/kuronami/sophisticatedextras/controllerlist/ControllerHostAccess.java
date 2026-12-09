package com.kuronami.sophisticatedextras.controllerlist;

import com.kuronami.sophisticatedextras.Constants;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.controller.ControllerBlockEntityBase;

import java.lang.reflect.Method;

/**
 * コントローラ本体への読み書きの薄い層。
 *
 * <p>1.20.1 Fabric 版の本体は Transfer API のハンドラで、物を単位に取り出す入口が無いため、
 * {@code extractSlot} / {@code insert} を transaction で包む。入口の有無は起動時に反射で
 * 確かめ、欠けていれば {@link #AVAILABLE} を落として一覧機能を止める（起動では落とさない）。
 */
public final class ControllerHostAccess {

    private static final Method GET_SLOT_COUNT;
    private static final Method GET_STACK_IN_SLOT;
    private static final Method EXTRACT_SLOT;
    private static final Method INSERT;

    /** 反射で引いた入口が揃っているか。揃っていない時は一覧を開かずに関連機能を止める。 */
    public static final boolean AVAILABLE;

    static {
        Method slotCount = null;
        Method stackInSlot = null;
        Method extractSlot = null;
        Method insert = null;
        try {
            Class<?> controllerClass =
                    Class.forName("net.p3pp3rf1y.sophisticatedcore.controller.ControllerBlockEntityBase");
            slotCount = controllerClass.getMethod("getSlotCount");
            stackInSlot = controllerClass.getMethod("getStackInSlot", int.class);
            extractSlot = controllerClass.getMethod("extractSlot", int.class, ItemVariant.class, long.class,
                    net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext.class);
            insert = controllerClass.getMethod("insert", ItemVariant.class, long.class,
                    net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext.class);
        } catch (ReflectiveOperationException e) {
            Constants.LOG.warn("Sophisticated Core controller access is unavailable; the controller list is disabled", e);
        }
        GET_SLOT_COUNT = slotCount;
        GET_STACK_IN_SLOT = stackInSlot;
        EXTRACT_SLOT = extractSlot;
        INSERT = insert;
        AVAILABLE = slotCount != null && stackInSlot != null && extractSlot != null && insert != null;
    }

    private ControllerHostAccess() {
    }

    /** 対象がコントローラの BlockEntity か。 */
    public static boolean isController(Object candidate) {
        return AVAILABLE && candidate instanceof ControllerBlockEntityBase;
    }

    /** つながった箱を全部合わせたスロット数。 */
    public static int slotCount(Object controller) {
        if (!AVAILABLE) {
            return 0;
        }
        try {
            return (Integer) GET_SLOT_COUNT.invoke(controller);
        } catch (ReflectiveOperationException e) {
            Constants.LOG.warn("Failed to read controller slot count", e);
            return 0;
        }
    }

    /** 指定スロットの中身（読み取り専用に扱う）。 */
    public static ItemStack stackInSlot(Object controller, int slot) {
        if (!AVAILABLE) {
            return ItemStack.EMPTY;
        }
        try {
            ItemStack stack = (ItemStack) GET_STACK_IN_SLOT.invoke(controller, slot);
            return stack == null ? ItemStack.EMPTY : stack;
        } catch (ReflectiveOperationException e) {
            Constants.LOG.warn("Failed to read controller slot {}", slot, e);
            return ItemStack.EMPTY;
        }
    }

    /** 指定スロットから指定数だけ取り出す（実際に取れた分）。 */
    public static ItemStack extractFromSlot(Object controller, int slot, int amount) {
        if (!AVAILABLE) {
            return ItemStack.EMPTY;
        }
        ItemStack present = stackInSlot(controller, slot);
        if (present.isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        try (Transaction tx = Transaction.openOuter()) {
            long extracted = (Long) EXTRACT_SLOT.invoke(controller, slot, ItemVariant.of(present),
                    (long) amount, tx);
            if (extracted <= 0) {
                return ItemStack.EMPTY;
            }
            tx.commit();
            ItemStack result = present.copy();
            result.setCount((int) extracted);
            return result;
        } catch (ReflectiveOperationException | RuntimeException e) {
            Constants.LOG.warn("Failed to extract from controller slot {}", slot, e);
            return ItemStack.EMPTY;
        }
    }

    /**
     * 物単位でコントローラへ入れる。本体の挿入経路（つながった箱への振り分け・フィルタ）を通し、
     * 入らなかった分を返す。
     */
    public static ItemStack insertStack(Object controller, ItemStack stack) {
        if (!AVAILABLE || stack.isEmpty()) {
            return stack.copy();
        }
        try (Transaction tx = Transaction.openOuter()) {
            long inserted = (Long) INSERT.invoke(controller, ItemVariant.of(stack),
                    (long) stack.getCount(), tx);
            if (inserted <= 0) {
                return stack.copy();
            }
            tx.commit();
            long remaining = stack.getCount() - inserted;
            if (remaining <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack rest = stack.copy();
            rest.setCount((int) remaining);
            return rest;
        } catch (ReflectiveOperationException | RuntimeException e) {
            Constants.LOG.warn("Failed to insert into controller", e);
            return stack.copy();
        }
    }
}
