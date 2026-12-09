package com.kuronami.sophisticatedextras.compost;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeContainerBase;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeContainerType;
import net.p3pp3rf1y.sophisticatedcore.upgrades.FilterLogic;
import net.p3pp3rf1y.sophisticatedcore.upgrades.FilterLogicContainer;

public class CompostUpgradeContainer
        extends UpgradeContainerBase<CompostUpgradeWrapper, CompostUpgradeContainer> {

    private final FilterLogicContainer<FilterLogic> filterLogicContainer;

    public CompostUpgradeContainer(Player player, int containerId, CompostUpgradeWrapper wrapper,
                                   UpgradeContainerType<CompostUpgradeWrapper, CompostUpgradeContainer> type) {
        super(player, containerId, wrapper, type);
        this.filterLogicContainer = new FilterLogicContainer<>(
                () -> getUpgradeWrapper().getFilterLogic(), this, slots::add);
    }

    public FilterLogicContainer<FilterLogic> getFilterLogicContainer() {
        return filterLogicContainer;
    }

    @Override
    public void handleMessage(CompoundTag data) {
        filterLogicContainer.handleMessage(data);
    }
}
