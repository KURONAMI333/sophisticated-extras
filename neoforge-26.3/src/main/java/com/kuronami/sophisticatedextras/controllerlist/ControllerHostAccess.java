package com.kuronami.sophisticatedextras.controllerlist;

import com.kuronami.sophisticatedextras.Constants;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * コントローラ本体への読み書きの薄い層。
 *
 * <p>26.3 の本体コントローラは NeoForge transfer API（{@code ResourceHandler<ItemResource>}）で、
 * スロットごとの読み書きは名前で引いて呼ぶ（版がずれて名前が無ければ機能だけ止める）。
 * 読み取りは {@code getResource} / {@code getAmountAsLong}、取り出し・投入は transfer の
 * {@code extract(int, ItemResource, int, TransactionContext)} /
 * {@code insert(ItemResource, int, TransactionContext)} を使う。
 */
public final class ControllerHostAccess {

    private static final Class<?> CONTROLLER_CLASS;
    private static final Method SIZE;
    private static final Method GET_RESOURCE;
    private static final Method GET_AMOUNT;
    private static final Method EXTRACT;
    private static final Method INSERT;

    /** 反射で引いた入口が揃っているか。揃っていない時は一覧を開かずに関連機能を止める。 */
    public static final boolean AVAILABLE;

    static {
        Class<?> controllerClass = null;
        Method size = null;
        Method getResource = null;
        Method getAmount = null;
        Method extract = null;
        Method insert = null;
        try {
            controllerClass = Class.forName("net.p3pp3rf1y.sophisticatedcore.controller.ControllerBlockEntityBase");
            size = controllerClass.getMethod("size");
            getResource = controllerClass.getMethod("getResource", int.class);
            getAmount = controllerClass.getMethod("getAmountAsLong", int.class);
            extract = controllerClass.getMethod("extract", int.class, ItemResource.class, int.class,
                    TransactionContext.class);
            insert = controllerClass.getMethod("insert", ItemResource.class, int.class, TransactionContext.class);
        } catch (ReflectiveOperationException e) {
            Constants.LOG.warn("Sophisticated Core controller access is unavailable; the controller list is disabled", e);
        }
        CONTROLLER_CLASS = controllerClass;
        SIZE = size;
        GET_RESOURCE = getResource;
        GET_AMOUNT = getAmount;
        EXTRACT = extract;
        INSERT = insert;
        AVAILABLE = controllerClass != null && size != null && getResource != null
                && getAmount != null && extract != null && insert != null;
    }

    private ControllerHostAccess() {
    }

    /** 対象がコントローラの BlockEntity か。 */
    public static boolean isController(Object candidate) {
        return AVAILABLE && candidate != null && CONTROLLER_CLASS.isInstance(candidate);
    }

    /** つながった箱を全部合わせたスロット数。 */
    public static int slotCount(Object controller) {
        if (!AVAILABLE) {
            return 0;
        }
        try {
            return (Integer) SIZE.invoke(controller);
        } catch (IllegalAccessException | InvocationTargetException e) {
            Constants.LOG.warn("Failed to read controller slot count", e);
            return 0;
        }
    }

    private static ItemResource resourceInSlot(Object controller, int slot) {
        try {
            Object resource = GET_RESOURCE.invoke(controller, slot);
            return resource instanceof ItemResource itemResource ? itemResource : ItemResource.EMPTY;
        } catch (IllegalAccessException | InvocationTargetException e) {
            Constants.LOG.warn("Failed to read controller slot {}", slot, e);
            return ItemResource.EMPTY;
        }
    }

    private static long amountInSlot(Object controller, int slot) {
        try {
            return (Long) GET_AMOUNT.invoke(controller, slot);
        } catch (IllegalAccessException | InvocationTargetException e) {
            Constants.LOG.warn("Failed to read controller slot amount {}", slot, e);
            return 0;
        }
    }

    /** 指定スロットの中身（読み取り専用に扱う）。 */
    public static ItemStack stackInSlot(Object controller, int slot) {
        if (!AVAILABLE) {
            return ItemStack.EMPTY;
        }
        ItemResource resource = resourceInSlot(controller, slot);
        long amount = amountInSlot(controller, slot);
        if (resource.isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        return resource.toStack((int) Math.min(amount, Integer.MAX_VALUE));
    }

    /** 指定スロットから指定数だけ取り出す（実際に取れた分）。 */
    public static ItemStack extractFromSlot(Object controller, int slot, int amount) {
        if (!AVAILABLE || amount <= 0) {
            return ItemStack.EMPTY;
        }
        ItemResource resource = resourceInSlot(controller, slot);
        long available = amountInSlot(controller, slot);
        if (resource.isEmpty() || available <= 0) {
            return ItemStack.EMPTY;
        }
        int wanted = (int) Math.min(amount, Math.min(available, Integer.MAX_VALUE));
        try (Transaction transaction = Transaction.openRoot()) {
            int extracted = (Integer) EXTRACT.invoke(controller, slot, resource, wanted, transaction);
            if (extracted <= 0) {
                return ItemStack.EMPTY;
            }
            transaction.commit();
            return resource.toStack(extracted);
        } catch (IllegalAccessException | InvocationTargetException | RuntimeException e) {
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
        try (Transaction transaction = Transaction.openRoot()) {
            ItemResource resource = ItemResource.of(stack);
            int inserted = (Integer) INSERT.invoke(controller, resource, stack.getCount(), transaction);
            transaction.commit();
            int remainderCount = stack.getCount() - inserted;
            return remainderCount <= 0 ? ItemStack.EMPTY : resource.toStack(remainderCount);
        } catch (IllegalAccessException | InvocationTargetException | RuntimeException e) {
            Constants.LOG.warn("Failed to insert into controller", e);
            return stack.copy();
        }
    }
}
