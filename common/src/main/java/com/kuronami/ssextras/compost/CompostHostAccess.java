package com.kuronami.ssextras.compost;

import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.upgrades.FilterLogic;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

public final class CompostHostAccess {

    private static final Object FILTER_HOLDER;
    private static final Constructor<?> FILTER_CONSTRUCTOR;
    private static final Method GET_FILTER_HANDLER;
    private static final Method HAS_ONLY_EMPTY_FILTERS;
    private static final Method GET_STACK_IN_SLOT;
    private static final Method INSERT_INVENTORY_STACK;
    private static final Method EXTRACT_INVENTORY_STACK;
    private static final Method GET_ATTRIBUTES;
    private static final Method SET_ATTRIBUTES;
    private static final Method SAVE_FILTER_LOGIC;
    private static final Method FILTER_ITEMS;
    private static final Method SET_FILTER_ITEM;
    private static final Method EXPAND_FILTER_ITEMS;
    private static final Method CONTENTS_STREAM;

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
            GET_ATTRIBUTES = FilterLogic.class.getDeclaredMethod("getAttributes");
            GET_ATTRIBUTES.setAccessible(true);
            SET_ATTRIBUTES = FilterLogic.class.getDeclaredMethod("setAttributes", Function.class);
            SET_ATTRIBUTES.setAccessible(true);
            SAVE_FILTER_LOGIC = FilterLogic.class.getDeclaredMethod("save");
            SAVE_FILTER_LOGIC.setAccessible(true);
            Class<?> attributesClass = GET_ATTRIBUTES.getReturnType();
            FILTER_ITEMS = attributesClass.getMethod("filterItems");
            SET_FILTER_ITEM = attributesClass.getMethod("setFilterItem", int.class, ItemStack.class);
            Method expand = null;
            try {
                expand = attributesClass.getMethod("expandFilterItems", int.class);
            } catch (NoSuchMethodException ignored) {
                // NeoForge attributes have no expandFilterItems; setFilterItem pads instead.
            }
            EXPAND_FILTER_ITEMS = expand;
            Method contentsStream = null;
            try {
                contentsStream = Class.forName("net.minecraft.world.item.component.ItemContainerContents")
                        .getMethod("stream");
            } catch (ReflectiveOperationException ignored) {
                // Fabric attributes carry a plain List instead of ItemContainerContents.
            }
            CONTENTS_STREAM = contentsStream;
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

    /**
     * The Fabric port sizes the filter handler from the saved filter items alone, unlike
     * NeoForge which takes the maximum with the item's default slot count. A stack whose
     * saved list is shorter (or empty) would get no filter slots and a tab with no frame,
     * so pad the saved list to {@code slots} before anything reads the handler.
     */
    public static void ensureFilterSlotCount(FilterLogic filterLogic, int slots) {
        try {
            Object attributes = GET_ATTRIBUTES.invoke(filterLogic);
            int count = filterItemCount(FILTER_ITEMS.invoke(attributes));
            if (count >= slots) {
                return;
            }
            Object padded = EXPAND_FILTER_ITEMS != null
                    ? EXPAND_FILTER_ITEMS.invoke(attributes, slots)
                    : attributes;
            if (filterItemCount(FILTER_ITEMS.invoke(padded)) < slots) {
                for (int i = count; i < slots; i++) {
                    padded = SET_FILTER_ITEM.invoke(padded, i, ItemStack.EMPTY);
                }
            }
            Object result = padded;
            SET_ATTRIBUTES.invoke(filterLogic, (Function<Object, Object>) ignored -> result);
            SAVE_FILTER_LOGIC.invoke(filterLogic);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not pad the upgrade filter slots", e);
        }
    }

    private static int filterItemCount(Object filterItems) throws ReflectiveOperationException {
        if (filterItems instanceof List<?> list) {
            return list.size();
        }
        if (CONTENTS_STREAM != null) {
            return (int) ((java.util.stream.Stream<?>) CONTENTS_STREAM.invoke(filterItems)).count();
        }
        throw new IllegalStateException("Unknown filter items type: " + filterItems.getClass());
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
