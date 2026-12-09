package com.kuronami.sophisticatedextras.controllerlist;

import com.kuronami.sophisticatedextras.Constants;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * コントローラ本体への読み書きの薄い層。
 *
 * <p>本体の型はローダーで階層が違う（Fabric 移植版は Porting Lib の型を継ぐ）ため、
 * 共通コードからは型で参照せず、名前でメソッドを引いて呼ぶ。
 * スロット数は NeoForge 版 {@code getSlots()} と Fabric 移植版 {@code getSlotCount()} で名前が違う。
 */
public final class ControllerHostAccess {

    private static final Class<?> CONTROLLER_CLASS;
    private static final Method SLOT_COUNT;
    private static final Method STACK_IN_SLOT;
    private static final Method EXTRACT_SLOT;
    private static final Method INSERT_STACK;
    private static final Method INSERT_SLOT;

    /** 反射で引いた入口が揃っているか。揃っていない時は一覧を開かずに関連機能を止める。 */
    public static final boolean AVAILABLE;

    static {
        Class<?> controllerClass = null;
        Method slotCount = null;
        Method stackInSlot = null;
        Method extractSlot = null;
        Method insertStack = null;
        Method insertSlot = null;
        try {
            controllerClass = Class.forName("net.p3pp3rf1y.sophisticatedcore.controller.ControllerBlockEntityBase");
            slotCount = findIntMethod(controllerClass, "getSlots", "getSlotCount");
            stackInSlot = controllerClass.getMethod("getStackInSlot", int.class);
            extractSlot = controllerClass.getMethod("extractItem", int.class, int.class, boolean.class);
            insertStack = findMethodOrNull(controllerClass, "insertItem", ItemStack.class, boolean.class);
            insertSlot = controllerClass.getMethod("insertItem", int.class, ItemStack.class, boolean.class);
        } catch (ReflectiveOperationException e) {
            Constants.LOG.warn("Sophisticated Core controller access is unavailable; the controller list is disabled", e);
        }
        CONTROLLER_CLASS = controllerClass;
        SLOT_COUNT = slotCount;
        STACK_IN_SLOT = stackInSlot;
        EXTRACT_SLOT = extractSlot;
        INSERT_STACK = insertStack;
        INSERT_SLOT = insertSlot;
        AVAILABLE = controllerClass != null && slotCount != null && stackInSlot != null
                && extractSlot != null && insertSlot != null;
    }

    private ControllerHostAccess() {
    }

    /**
     * 引数なしで int を返すメソッドを名前の順に探す。Fabric 移植版にも {@code getSlots()} はあるが、
     * Fabric Transfer API のスロット一覧を返す別物なので、戻り値の型で見分ける。
     */
    private static Method findIntMethod(Class<?> clazz, String... names) throws NoSuchMethodException {
        for (String name : names) {
            try {
                Method method = clazz.getMethod(name);
                if (method.getReturnType() == int.class) {
                    return method;
                }
            } catch (NoSuchMethodException ignored) {
                // 次の名前を試す
            }
        }
        throw new NoSuchMethodException(names[0]);
    }

    private static Method findMethodOrNull(Class<?> clazz, String name, Class<?>... params) {
        try {
            return clazz.getMethod(name, params);
        } catch (NoSuchMethodException e) {
            return null;
        }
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
            return (Integer) SLOT_COUNT.invoke(controller);
        } catch (IllegalAccessException | InvocationTargetException e) {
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
            ItemStack stack = (ItemStack) STACK_IN_SLOT.invoke(controller, slot);
            return stack == null ? ItemStack.EMPTY : stack;
        } catch (IllegalAccessException | InvocationTargetException e) {
            Constants.LOG.warn("Failed to read controller slot {}", slot, e);
            return ItemStack.EMPTY;
        }
    }

    /** 指定スロットから指定数だけ取り出す（実際に取れた分）。 */
    public static ItemStack extractFromSlot(Object controller, int slot, int amount) {
        if (!AVAILABLE) {
            return ItemStack.EMPTY;
        }
        try {
            ItemStack stack = (ItemStack) EXTRACT_SLOT.invoke(controller, slot, amount, false);
            return stack == null ? ItemStack.EMPTY : stack;
        } catch (IllegalAccessException | InvocationTargetException e) {
            Constants.LOG.warn("Failed to extract from controller slot {}", slot, e);
            return ItemStack.EMPTY;
        }
    }

    /**
     * 物単位でコントローラへ入れる。本体の挿入経路（つながった箱への振り分け・フィルタ）を通し、
     * 入らなかった分を返す。物単位の入口が無いローダーではスロット順に入れる。
     */
    public static ItemStack insertStack(Object controller, ItemStack stack) {
        if (!AVAILABLE) {
            return stack.copy();
        }
        ItemStack remainder = stack.copy();
        try {
            if (INSERT_STACK != null) {
                ItemStack result = (ItemStack) INSERT_STACK.invoke(controller, remainder.copy(), false);
                return result == null ? ItemStack.EMPTY : result;
            }
        } catch (IllegalAccessException | InvocationTargetException e) {
            Constants.LOG.warn("Failed to insert into controller", e);
            return stack;
        }
        int slots = slotCount(controller);
        for (int slot = 0; slot < slots && !remainder.isEmpty(); slot++) {
            try {
                remainder = (ItemStack) INSERT_SLOT.invoke(controller, slot, remainder, false);
            } catch (IllegalAccessException | InvocationTargetException e) {
                Constants.LOG.warn("Failed to insert into controller slot {}", slot, e);
                return remainder;
            }
            if (remainder == null) {
                return ItemStack.EMPTY;
            }
        }
        return remainder;
    }
}
