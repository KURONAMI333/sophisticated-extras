package com.kuronami.sophisticatedextras.filterfaces;

import com.kuronami.sophisticatedextras.platform.Services;
import com.kuronami.sophisticatedextras.upgrades.HostUpgradeAccess;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.p3pp3rf1y.sophisticatedcore.api.IIOFilterUpgrade;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.inventory.FilteredItemHandler;
import net.p3pp3rf1y.sophisticatedcore.inventory.ITrackedContentsItemResourceHandler;
import net.p3pp3rf1y.sophisticatedcore.upgrades.FilterLogic;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.filter.FilterUpgradeWrapper;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * フィルタ・アップグレードを効かせる面の選択。値はアップグレードのスタック自身に
 * {@code CUSTOM_DATA} のビット列で持ち、空なら従来どおり全部の面に効く。
 * 面が選ばれている間は、選ばれた面だけがそのフィルタの対象になる。
 */
public final class FilterFaceAccess {

    public static final String DATA_KEY = "sophisticatedextrasFilterFaces";

    /** UI とビット列で共用する面の並び。 */
    public static final Direction[] FACES = {
            Direction.DOWN, Direction.UP, Direction.NORTH,
            Direction.SOUTH, Direction.WEST, Direction.EAST
    };

    private FilterFaceAccess() {
    }

    public static EnumSet<Direction> getFaces(ItemStack stack) {
        EnumSet<Direction> faces = EnumSet.noneOf(Direction.class);
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!tag.contains(DATA_KEY)) {
            return faces;
        }
        return facesFromMask(tag.getInt(DATA_KEY).orElse(0));
    }

    public static EnumSet<Direction> facesFromMask(int mask) {
        EnumSet<Direction> faces = EnumSet.noneOf(Direction.class);
        for (int i = 0; i < FACES.length; i++) {
            if ((mask & (1 << i)) != 0) {
                faces.add(FACES[i]);
            }
        }
        return faces;
    }

    public static int maskOf(Set<Direction> faces) {
        int mask = 0;
        for (int i = 0; i < FACES.length; i++) {
            if (faces.contains(FACES[i])) {
                mask |= 1 << i;
            }
        }
        return mask;
    }

    public static boolean appliesTo(ItemStack stack, Direction direction) {
        EnumSet<Direction> faces = getFaces(stack);
        return faces.isEmpty() || faces.contains(direction);
    }

    public static void setFaces(IUpgradeWrapper wrapper, Set<Direction> faces) {
        ItemStack stack = wrapper.getUpgradeStack();
        CustomData data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        CompoundTag tag = data.copyTag();
        tag.putInt(DATA_KEY, maskOf(faces));
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        HostUpgradeAccess.save(wrapper);
        // 面ごとのハンドラは能力のキャッシュに残るので、IO ハンドラを作り直して無効化させる。
        IStorageWrapper storage = HostUpgradeAccess.storageWrapperOf(wrapper);
        if (storage != null) {
            storage.refreshInventoryForInputOutput();
        }
    }

    /**
     * この面向けに組み直した外部ハンドラを返す。組み直しが要らない面（面の選択が無い、
     * またはこの面が選ばれている）は {@code null} で、本体の共有ハンドラをそのまま使う。
     * 入出力フィルタの一覧は本体 {@code InventoryIOHandler.addFilters} と同じ並びで集め、
     * この面が対象外のフィルタ・アップグレードだけを外す。他の入出力フィルタは全ての面に効く。
     */
    public static ITrackedContentsItemResourceHandler createExternalHandlerIfNeeded(IStorageWrapper storage,
                                                                            Direction direction) {
        if (!Services.PLATFORM.isFilterFacesEnabled()) {
            return null;
        }
        List<IIOFilterUpgrade> wrappers = HostUpgradeAccess.ioFilterWrappers(storage);
        List<FilterLogic> inputs = new ArrayList<>();
        List<FilterLogic> outputs = new ArrayList<>();
        boolean excluded = false;
        for (IIOFilterUpgrade wrapper : wrappers) {
            if (wrapper instanceof FilterUpgradeWrapper filterWrapper) {
                EnumSet<Direction> faces = getFaces(filterWrapper.getUpgradeStack());
                if (!faces.isEmpty() && !faces.contains(direction)) {
                    excluded = true;
                    continue;
                }
            }
            wrapper.getInputFilter().ifPresent(inputs::add);
            wrapper.getOutputFilter().ifPresent(outputs::add);
        }
        if (!excluded) {
            return null;
        }
        ITrackedContentsItemResourceHandler base = storage.getInventoryForUpgradeProcessing();
        if (inputs.isEmpty() && outputs.isEmpty()) {
            return base;
        }
        return new FilteredItemHandler.Modifiable(base, inputs, outputs);
    }
}
