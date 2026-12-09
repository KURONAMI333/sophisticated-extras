package com.kuronami.sophisticatedextras.compost;

import com.kuronami.sophisticatedextras.client.DynamicTextWidget;

import com.kuronami.sophisticatedextras.Constants;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase;
import net.p3pp3rf1y.sophisticatedcore.client.gui.UpgradeGuiManager;
import net.p3pp3rf1y.sophisticatedcore.client.gui.UpgradeSettingsTab;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Position;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeContainerRegistry;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeContainerType;
import net.p3pp3rf1y.sophisticatedcore.upgrades.FilterLogic;
import net.p3pp3rf1y.sophisticatedcore.upgrades.FilterLogicContainer;
import net.p3pp3rf1y.sophisticatedcore.upgrades.FilterLogicControl;

public final class CompostUpgradeRegistration {

    public static final UpgradeContainerType<CompostUpgradeWrapper, CompostUpgradeContainer> CONTAINER_TYPE =
            new UpgradeContainerType<>(CompostUpgradeContainer::new);

    private CompostUpgradeRegistration() {
    }

    public static void registerContainer() {
        UpgradeContainerRegistry.register(
                ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "compost_upgrade"), CONTAINER_TYPE);
    }

    public static void registerTab() {
        UpgradeGuiManager.registerTab(CONTAINER_TYPE, CompostUpgradeTab::new);
    }

    public static final class CompostUpgradeTab
            extends UpgradeSettingsTab<CompostUpgradeContainer> {

        private final FilterLogicControl<FilterLogic, FilterLogicContainer<FilterLogic>> filterLogicControl;

        public CompostUpgradeTab(CompostUpgradeContainer container, Position position,
                                 StorageScreenBase<?> screen) {
            super(container, position, screen,
                    Component.translatable("gui.sophisticatedextras.upgrades.compost"),
                    Component.translatable("gui.sophisticatedextras.upgrades.compost.tooltip"));
            this.filterLogicControl = addHideableChild(new FilterLogicControl.Basic(
                    screen, new Position(x + 3, y + 24), container.getFilterLogicContainer(), 3));
            // 段はタブの子にして、タブの枠がその分だけ伸びるようにする。
            addHideableChild(new DynamicTextWidget(
                    new Position(x + 3, y + 24 + filterLogicControl.getHeight() + 4),
                    () -> Component.translatable("gui.sophisticatedextras.upgrades.compost.stage",
                            getContainer().getUpgradeWrapper().getStage())));
        }

        @Override
        protected void moveSlotsToTab() {
            filterLogicControl.moveSlotsToView();
        }
    }
}
