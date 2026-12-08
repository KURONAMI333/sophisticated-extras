package com.kuronami.ssextras.compost;

import net.minecraft.resources.ResourceLocation;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeCountLimitConfig;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeGroup;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeItemBase;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeType;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageWrapper;

import java.util.List;

public class CompostUpgradeItem extends UpgradeItemBase<CompostUpgradeWrapper> {

    public static final UpgradeType<CompostUpgradeWrapper> TYPE = new UpgradeType<>(CompostUpgradeWrapper::new);

    private static final int FILTER_SLOTS = 9;

    private static final IUpgradeCountLimitConfig LIMITS = new IUpgradeCountLimitConfig() {
        @Override
        public int getMaxUpgradesPerStorage(String storageType, ResourceLocation upgradeId) {
            return 1;
        }

        @Override
        public int getMaxUpgradesInGroupPerStorage(String storageType, UpgradeGroup group) {
            return 1;
        }
    };

    public CompostUpgradeItem() {
        super(LIMITS);
    }

    /**
     * このアドオンの対象は Sophisticated Storage の箱だけなので、リュック等の
     * {@code IStorageWrapper} には入れられないようにする。
     *
     * <p>Fabric 移植版の {@code IUpgradeItem} にはこのメソッドが無い（javap で確認済み）ため
     * {@code @Override} は付けない。NeoForge ではインターフェースの既定メソッドを上書きし、
     * Fabric では通常のメソッドとして残る（向こう側の守りはラッパー側の型チェック）。
     */
    public boolean isCompatibleWith(IStorageWrapper storageWrapper) {
        return storageWrapper instanceof StorageWrapper;
    }

    @Override
    public UpgradeType<CompostUpgradeWrapper> getType() {
        return TYPE;
    }

    @Override
    public List<UpgradeConflictDefinition> getUpgradeConflicts() {
        return List.of();
    }

    public int getFilterSlotCount() {
        return FILTER_SLOTS;
    }
}
