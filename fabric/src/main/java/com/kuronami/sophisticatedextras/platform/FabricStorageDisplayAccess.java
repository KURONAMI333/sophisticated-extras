package com.kuronami.sophisticatedextras.platform;

import com.kuronami.sophisticatedextras.Constants;
import com.kuronami.sophisticatedextras.platform.services.IStorageDisplayAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.p3pp3rf1y.sophisticatedcore.settings.itemdisplay.ItemDisplaySettingsCategory;
import net.p3pp3rf1y.sophisticatedstorage.block.BarrelBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.LimitedBarrelBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.ShulkerBoxBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageWrapper;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Fabric 移植版 Sophisticated Storage 向けの実装。
 *
 * <p>移植版の {@code ItemDisplaySettingsCategory} には {@code canDeselectSlots} が無く、
 * 選ばれていないスロットを外すと内部の {@code List.indexOf} が -1 を返したまま
 * {@code List.remove(-1)} に進んで例外になる。そのため選択中のスロットだけを外す。
 */
public class FabricStorageDisplayAccess implements IStorageDisplayAccess {

    private static final Method GET_INVENTORY_HANDLER;
    private static final Method GET_SLOT_STACK;

    /** 反射で引いた入口が揃っているか。揃っていない時は自動表示を止める。 */
    public static final boolean AVAILABLE;

    static {
        Method getInventoryHandler = null;
        Method getSlotStack = null;
        try {
            getInventoryHandler = StorageWrapper.class.getMethod("getInventoryHandler");
            getSlotStack = Class.forName("net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler")
                    .getMethod("getSlotStack", int.class);
        } catch (ReflectiveOperationException e) {
            Constants.LOG.warn(
                    "Sophisticated Storage display access is unavailable; automatic display is disabled", e);
        }
        GET_INVENTORY_HANDLER = getInventoryHandler;
        GET_SLOT_STACK = getSlotStack;
        AVAILABLE = getInventoryHandler != null && getSlotStack != null;
    }

    @Override
    public boolean isSupported(BlockEntity blockEntity) {
        if (!AVAILABLE) {
            return false;
        }
        if (blockEntity instanceof LimitedBarrelBlockEntity) {
            return false;
        }
        return blockEntity instanceof ChestBlockEntity
                || blockEntity instanceof BarrelBlockEntity
                || blockEntity instanceof ShulkerBoxBlockEntity;
    }

    @Override
    public Optional<UUID> contentsId(BlockEntity blockEntity) {
        StorageBlockEntity storage = storage(blockEntity);
        return storage == null ? Optional.empty() : storage.getStorageWrapper().getContentsUuid();
    }

    @Override
    public int slotCount(BlockEntity blockEntity) {
        StorageBlockEntity storage = storage(blockEntity);
        return storage == null ? 0 : storage.getStorageWrapper().getNumberOfInventorySlots();
    }

    @Override
    public ItemStack stackInSlot(BlockEntity blockEntity, int slot) {
        StorageBlockEntity storage = storage(blockEntity);
        if (storage == null) {
            return ItemStack.EMPTY;
        }
        // 移植版の InventoryHandler は Porting Lib の SlottedStackStorage を継承しており、
        // その JAR は Fabric Core の META-INF/jars にしか無くコンパイル時 classpath に出ない。
        // InventoryHandler 自身が宣言する getSlotStack(int) をリフレクションで呼ぶ
        // （MOD 側のメソッド名はリマップ対象外なので、開発時・本番時のどちらでも同じ名前で解決できる）。
        if (!AVAILABLE) {
            return ItemStack.EMPTY;
        }
        try {
            Object handler = GET_INVENTORY_HANDLER.invoke(storage.getStorageWrapper());
            ItemStack stack = (ItemStack) GET_SLOT_STACK.invoke(handler, slot);
            return stack == null ? ItemStack.EMPTY : stack;
        } catch (ReflectiveOperationException e) {
            Constants.LOG.warn("Failed to read slot {} of {}", slot, blockEntity, e);
            return ItemStack.EMPTY;
        }
    }

    @Override
    public List<Integer> displaySlots(BlockEntity blockEntity) {
        ItemDisplaySettingsCategory display = display(blockEntity);
        return display == null ? List.of() : new ArrayList<>(display.getSlots());
    }

    @Override
    public void selectSlot(BlockEntity blockEntity, int slot) {
        ItemDisplaySettingsCategory display = display(blockEntity);
        if (display != null) {
            display.selectSlot(slot);
        }
    }

    @Override
    public void unselectSlot(BlockEntity blockEntity, int slot) {
        ItemDisplaySettingsCategory display = display(blockEntity);
        // 移植版は未選択スロットを渡すと IndexOutOfBoundsException になるので、必ず選択を確かめる。
        if (display != null && display.getSlots().contains(slot)) {
            display.unselectSlot(slot);
        }
    }

    private static StorageBlockEntity storage(BlockEntity blockEntity) {
        return blockEntity instanceof StorageBlockEntity storage ? storage : null;
    }

    private static ItemDisplaySettingsCategory display(BlockEntity blockEntity) {
        StorageBlockEntity storage = storage(blockEntity);
        if (storage == null) {
            return null;
        }
        return storage.getStorageWrapper().getSettingsHandler()
                .getTypeCategory(ItemDisplaySettingsCategory.class);
    }
}
