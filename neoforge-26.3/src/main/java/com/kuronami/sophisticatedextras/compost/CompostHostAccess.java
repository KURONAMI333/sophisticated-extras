package com.kuronami.sophisticatedextras.compost;

import com.kuronami.sophisticatedextras.Constants;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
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
    private static final Method GET_ATTRIBUTES;
    private static final Method SET_ATTRIBUTES;
    private static final Method SAVE_FILTER_LOGIC;
    private static final Method FILTER_ITEMS;
    private static final Method SET_FILTER_ITEM;
    private static final Method EXPAND_FILTER_ITEMS;
    private static final Method CONTENTS_STREAM;
    private static final Method CONTENTS_SIZE;

    /** 反射で引いた入口が揃っているか。揃っていない時はコンポストを止める。 */
    public static final boolean AVAILABLE;

    static {
        Object filterHolder = null;
        Constructor<?> filterConstructor = null;
        Method getFilterHandler = null;
        Method hasOnlyEmptyFilters = null;
        Method getStackInSlot = null;
        Method getAttributes = null;
        Method setAttributes = null;
        Method saveFilterLogic = null;
        Method filterItems = null;
        Method setFilterItem = null;
        Method expandFilterItems = null;
        Method contentsStream = null;
        Method contentsSize = null;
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
            try {
                contentsSize = filterItems.getReturnType().getMethod("size");
            } catch (ReflectiveOperationException ignored) {
                // 26.3 の ItemContainerContents には size() がある。無い版では stream 側で数える。
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            Constants.LOG.warn("Sophisticated Core compost access is unavailable; the compost upgrade is disabled", e);
            filterHolder = null;
            filterConstructor = null;
            getFilterHandler = null;
            hasOnlyEmptyFilters = null;
            getStackInSlot = null;
            getAttributes = null;
            setAttributes = null;
            saveFilterLogic = null;
            filterItems = null;
            setFilterItem = null;
            expandFilterItems = null;
            contentsStream = null;
            contentsSize = null;
        }
        FILTER_HOLDER = filterHolder;
        FILTER_CONSTRUCTOR = filterConstructor;
        GET_FILTER_HANDLER = getFilterHandler;
        HAS_ONLY_EMPTY_FILTERS = hasOnlyEmptyFilters;
        GET_STACK_IN_SLOT = getStackInSlot;
        GET_ATTRIBUTES = getAttributes;
        SET_ATTRIBUTES = setAttributes;
        SAVE_FILTER_LOGIC = saveFilterLogic;
        FILTER_ITEMS = filterItems;
        SET_FILTER_ITEM = setFilterItem;
        EXPAND_FILTER_ITEMS = expandFilterItems;
        CONTENTS_STREAM = contentsStream;
        CONTENTS_SIZE = contentsSize;
        AVAILABLE = filterConstructor != null && getFilterHandler != null && hasOnlyEmptyFilters != null
                && getStackInSlot != null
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
        if (CONTENTS_SIZE != null) {
            return (Integer) CONTENTS_SIZE.invoke(filterItems);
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
        try (Transaction transaction = Transaction.openRoot()) {
            ItemResource resource = ItemResource.of(stack);
            int inserted = inventory.insert(resource, stack.getCount(), transaction);
            transaction.commit();
            int remainderCount = stack.getCount() - inserted;
            return remainderCount <= 0 ? ItemStack.EMPTY : resource.toStack(remainderCount);
        } catch (RuntimeException e) {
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
            ItemResource resource = inventory.getResource(slot);
            if (resource.isEmpty()) {
                return ItemStack.EMPTY;
            }
            try (Transaction transaction = Transaction.openRoot()) {
                int extracted = inventory.extract(slot, resource, 1, transaction);
                transaction.commit();
                return extracted <= 0 ? ItemStack.EMPTY : resource.toStack(extracted);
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
            Object handler = GET_FILTER_HANDLER.invoke(filterLogic);
            return (boolean) HAS_ONLY_EMPTY_FILTERS.invoke(handler);
        } catch (ReflectiveOperationException e) {
            Constants.LOG.warn("Could not read the upgrade filter", e);
            return true;
        }
    }
}
