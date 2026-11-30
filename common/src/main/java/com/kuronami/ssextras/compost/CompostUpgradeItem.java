package com.kuronami.ssextras.compost;

import net.minecraft.resources.ResourceLocation;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeCountLimitConfig;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeGroup;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeItemBase;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeType;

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
