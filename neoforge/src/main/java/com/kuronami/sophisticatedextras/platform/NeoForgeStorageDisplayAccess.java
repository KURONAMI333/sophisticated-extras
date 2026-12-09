package com.kuronami.sophisticatedextras.platform;

import com.kuronami.sophisticatedextras.platform.services.IStorageDisplayAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.p3pp3rf1y.sophisticatedcore.settings.itemdisplay.ItemDisplaySettingsCategory;
import net.p3pp3rf1y.sophisticatedstorage.block.BarrelBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.LimitedBarrelBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.ShulkerBoxBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * 公式 Sophisticated Storage（NeoForge）向けの実装。
 *
 * <p>公式版の {@code ItemDisplaySettingsCategory} は {@code canDeselectSlots} を持ち、
 * 未選択スロットを外しても何も起きない。Z オフセットを触る必要はないので、ここでは
 * 選択の追加・解除だけを行う。
 */
public class NeoForgeStorageDisplayAccess implements IStorageDisplayAccess {

    @Override
    public boolean isSupported(BlockEntity blockEntity) {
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
        return storage == null ? 0 : storage.getStorageWrapper().getInventoryHandler().getSlots();
    }

    @Override
    public ItemStack stackInSlot(BlockEntity blockEntity, int slot) {
        StorageBlockEntity storage = storage(blockEntity);
        if (storage == null) {
            return ItemStack.EMPTY;
        }
        return storage.getStorageWrapper().getInventoryHandler().getStackInSlot(slot);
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
