package com.kuronami.sophisticatedextras.platform;

import com.kuronami.sophisticatedextras.platform.services.IPlatformHelper;
import net.fabricmc.loader.api.FabricLoader;

public class FabricPlatformHelper implements IPlatformHelper {

    @Override
    public String getPlatformName() {
        return "Fabric";
    }

    @Override
    public boolean isModLoaded(String modId) {

        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    public boolean isDevelopmentEnvironment() {

        return FabricLoader.getInstance().isDevelopmentEnvironment();
    }

    @Override
    public boolean isAutoDisplayEnabled() {

        return FabricConfig.autoDisplayEnabled();
    }

    @Override
    public boolean isMagnetRangeEnabled() {

        return FabricConfig.magnetRangeEnabled();
    }

    @Override
    public boolean isFilterFacesEnabled() {

        return FabricConfig.filterFacesEnabled();
    }

    @Override
    public boolean isChestAutoMerge() {

        return FabricConfig.chestAutoMerge();
    }

    @Override
    public boolean isControllerListEnabled() {

        return FabricConfig.controllerListEnabled();
    }
}
