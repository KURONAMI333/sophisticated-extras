package com.kuronami.ssextras.compost;

import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.upgrades.FilterLogic;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.function.Consumer;

public final class CompostHostAccess {

    private static final Object FILTER_HOLDER;
    private static final Constructor<?> FILTER_CONSTRUCTOR;
    private static final Method GET_FILTER_HANDLER;
    private static final Method HAS_ONLY_EMPTY_FILTERS;
    private static final Method GET_STACK_IN_SLOT;
    private static final Method INSERT_INVENTORY_STACK;
    private static final Method EXTRACT_INVENTORY_STACK;

    static {
        try {
            FILTER_HOLDER = Class.forName("net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents")
                    .getField("FILTER_ATTRIBUTES").get(null);
            Constructor<?> constructor = null;
            for (Constructor<?> candidate : FilterLogic.class.getConstructors()) {
                Class<?>[] params = candidate.getParameterTypes();
                if (params.length == 4 && params[3].isInstance(FILTER_HOLDER)) {
                    constructor = candidate;
                    break;
                }
            }
            if (constructor == null) {
                throw new IllegalStateException("No four-argument FilterLogic constructor on this loader");
            }
            constructor.setAccessible(true);
            FILTER_CONSTRUCTOR = constructor;
            GET_FILTER_HANDLER = FilterLogic.class.getMethod("getFilterHandler");
            HAS_ONLY_EMPTY_FILTERS = Class.forName(
                    "net.p3pp3rf1y.sophisticatedcore.util.FilterItemStackHandler")
                    .getMethod("hasOnlyEmptyFilters");
            GET_STACK_IN_SLOT = net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler.class
                    .getMethod("getStackInSlot", int.class);
            INSERT_INVENTORY_STACK = net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler.class
                    .getMethod("insertItem", ItemStack.class, boolean.class);
            EXTRACT_INVENTORY_STACK = net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler.class
                    .getMethod("extractItem", int.class, int.class, boolean.class);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private CompostHostAccess() {
    }

    public static FilterLogic newFilterLogic(ItemStack upgrade, Consumer<ItemStack> saveHandler, int slots) {
        try {
            return (FilterLogic) FILTER_CONSTRUCTOR.newInstance(upgrade, saveHandler, slots, FILTER_HOLDER);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not create the upgrade filter", e);
        }
    }

    public static ItemStack stackInSlot(net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler inventory,
                                        int slot) {
        try {
            return (ItemStack) GET_STACK_IN_SLOT.invoke(inventory, slot);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not read inventory slot " + slot, e);
        }
    }

    public static ItemStack insert(net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler inventory,
                                   ItemStack stack) {
        try {
            return (ItemStack) INSERT_INVENTORY_STACK.invoke(inventory, stack, false);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not insert into the inventory", e);
        }
    }

    public static ItemStack extract(net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler inventory,
                                    int slot) {
        try {
            return (ItemStack) EXTRACT_INVENTORY_STACK.invoke(inventory, slot, 1, false);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not extract from inventory slot " + slot, e);
        }
    }

    public static boolean isFilterEmpty(FilterLogic filterLogic) {
        try {
            Object handler = GET_FILTER_HANDLER.invoke(filterLogic);
            return (boolean) HAS_ONLY_EMPTY_FILTERS.invoke(handler);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not read the upgrade filter", e);
        }
    }
}
