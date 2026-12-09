package com.kuronami.sophisticatedextras.compost;

import com.kuronami.sophisticatedextras.Constants;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.upgrades.FilterLogic;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * コンポストが本体のフィルタとインベントリを反射で触る入口。
 *
 * <p>本体の版が上がって名前がずれても起動で落ちないよう、初期化の失敗は握って
 * {@link #AVAILABLE} を落とし、各入口で何もしない。コンポストのアイテム自体は
 * 登録したままで、使えない時は tick で何もしない。
 */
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

    /** 反射で引いた入口が揃っているか。揃っていない時はコンポストを止める。 */
    public static final boolean AVAILABLE;

    static {
        Object filterHolder = null;
        Constructor<?> filterConstructor = null;
        Method getFilterHandler = null;
        Method hasOnlyEmptyFilters = null;
        Method getStackInSlot = null;
        Method insertInventoryStack = null;
        Method extractInventoryStack = null;
        Method getAttributes = null;
        Method setAttributes = null;
        Method saveFilterLogic = null;
        Method filterItems = null;
        Method setFilterItem = null;
        Method expandFilterItems = null;
        Method contentsStream = null;
        try {
            filterHolder = Class.forName("net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents")
                    .getField("FILTER_ATTRIBUTES").get(null);
            for (Constructor<?> candidate : FilterLogic.class.getConstructors()) {
                Class<?>[] params = candidate.getParameterTypes();
                if (params.length == 4 && params[3].isInstance(filterHolder)) {
                    filterConstructor = candidate;
                    break;
                }
            }
            if (filterConstructor == null) {
                throw new IllegalStateException("No four-argument FilterLogic constructor on this loader");
            }
            filterConstructor.setAccessible(true);
            getFilterHandler = FilterLogic.class.getMethod("getFilterHandler");
            hasOnlyEmptyFilters = Class.forName(
                    "net.p3pp3rf1y.sophisticatedcore.util.FilterItemStackHandler")
                    .getMethod("hasOnlyEmptyFilters");
            getStackInSlot = net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler.class
                    .getMethod("getStackInSlot", int.class);
            insertInventoryStack = net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler.class
                    .getMethod("insertItem", ItemStack.class, boolean.class);
            extractInventoryStack = net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler.class
                    .getMethod("extractItem", int.class, int.class, boolean.class);
            getAttributes = FilterLogic.class.getDeclaredMethod("getAttributes");
            getAttributes.setAccessible(true);
            setAttributes = FilterLogic.class.getDeclaredMethod("setAttributes", Function.class);
            setAttributes.setAccessible(true);
            saveFilterLogic = FilterLogic.class.getDeclaredMethod("save");
            saveFilterLogic.setAccessible(true);
            Class<?> attributesClass = getAttributes.getReturnType();
            filterItems = attributesClass.getMethod("filterItems");
            setFilterItem = attributesClass.getMethod("setFilterItem", int.class, ItemStack.class);
            try {
                expandFilterItems = attributesClass.getMethod("expandFilterItems", int.class);
            } catch (NoSuchMethodException ignored) {
                // NeoForge attributes have no expandFilterItems; setFilterItem pads instead.
            }
            try {
                contentsStream = Class.forName("net.minecraft.world.item.component.ItemContainerContents")
                        .getMethod("stream");
            } catch (ReflectiveOperationException ignored) {
                // Fabric attributes carry a plain List instead of ItemContainerContents.
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            Constants.LOG.warn("Sophisticated Core compost access is unavailable; the compost upgrade is disabled", e);
            filterHolder = null;
            filterConstructor = null;
            getFilterHandler = null;
            hasOnlyEmptyFilters = null;
            getStackInSlot = null;
            insertInventoryStack = null;
            extractInventoryStack = null;
            getAttributes = null;
            setAttributes = null;
            saveFilterLogic = null;
            filterItems = null;
            setFilterItem = null;
            expandFilterItems = null;
            contentsStream = null;
        }
        FILTER_HOLDER = filterHolder;
        FILTER_CONSTRUCTOR = filterConstructor;
        GET_FILTER_HANDLER = getFilterHandler;
        HAS_ONLY_EMPTY_FILTERS = hasOnlyEmptyFilters;
        GET_STACK_IN_SLOT = getStackInSlot;
        INSERT_INVENTORY_STACK = insertInventoryStack;
        EXTRACT_INVENTORY_STACK = extractInventoryStack;
        GET_ATTRIBUTES = getAttributes;
        SET_ATTRIBUTES = setAttributes;
        SAVE_FILTER_LOGIC = saveFilterLogic;
        FILTER_ITEMS = filterItems;
        SET_FILTER_ITEM = setFilterItem;
        EXPAND_FILTER_ITEMS = expandFilterItems;
        CONTENTS_STREAM = contentsStream;
        AVAILABLE = filterConstructor != null && getFilterHandler != null && hasOnlyEmptyFilters != null
                && getStackInSlot != null && insertInventoryStack != null && extractInventoryStack != null
                && getAttributes != null && setAttributes != null && saveFilterLogic != null
                && filterItems != null && setFilterItem != null;
    }

    private CompostHostAccess() {
    }

    public static FilterLogic newFilterLogic(ItemStack upgrade, Consumer<ItemStack> saveHandler, int slots) {
        if (!AVAILABLE) {
            return null;
        }
        try {
            return (FilterLogic) FILTER_CONSTRUCTOR.newInstance(upgrade, saveHandler, slots, FILTER_HOLDER);
        } catch (ReflectiveOperationException e) {
            Constants.LOG.warn("Could not create the upgrade filter", e);
            return null;
        }
    }

    /**
     * The Fabric port sizes the filter handler from the saved filter items alone, unlike
     * NeoForge which takes the maximum with the item's default slot count. A stack whose
     * saved list is shorter (or empty) would get no filter slots and a tab with no frame,
     * so pad the saved list to {@code slots} before anything reads the handler.
     */
    public static void ensureFilterSlotCount(FilterLogic filterLogic, int slots) {
        if (!AVAILABLE || filterLogic == null) {
            return;
        }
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
            Constants.LOG.warn("Could not pad the upgrade filter slots", e);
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
        if (!AVAILABLE) {
            return ItemStack.EMPTY;
        }
        try {
            ItemStack stack = (ItemStack) GET_STACK_IN_SLOT.invoke(inventory, slot);
            return stack == null ? ItemStack.EMPTY : stack;
        } catch (ReflectiveOperationException e) {
            Constants.LOG.warn("Could not read inventory slot {}", slot, e);
            return ItemStack.EMPTY;
        }
    }

    public static ItemStack insert(net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler inventory,
                                   ItemStack stack) {
        if (!AVAILABLE) {
            return stack;
        }
        try {
            ItemStack remainder = (ItemStack) INSERT_INVENTORY_STACK.invoke(inventory, stack, false);
            return remainder == null ? ItemStack.EMPTY : remainder;
        } catch (ReflectiveOperationException e) {
            Constants.LOG.warn("Could not insert into the inventory", e);
            return stack;
        }
    }

    public static ItemStack extract(net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler inventory,
                                    int slot) {
        if (!AVAILABLE) {
            return ItemStack.EMPTY;
        }
        try {
            ItemStack taken = (ItemStack) EXTRACT_INVENTORY_STACK.invoke(inventory, slot, 1, false);
            return taken == null ? ItemStack.EMPTY : taken;
        } catch (ReflectiveOperationException e) {
            Constants.LOG.warn("Could not extract from inventory slot {}", slot, e);
            return ItemStack.EMPTY;
        }
    }

    public static boolean isFilterEmpty(FilterLogic filterLogic) {
        if (!AVAILABLE || filterLogic == null) {
            return true;
        }
        try {
            Object handler = GET_FILTER_HANDLER.invoke(filterLogic);
            return (boolean) HAS_ONLY_EMPTY_FILTERS.invoke(handler);
        } catch (ReflectiveOperationException e) {
            Constants.LOG.warn("Could not read the upgrade filter", e);
            return true;
        }
    }
}
