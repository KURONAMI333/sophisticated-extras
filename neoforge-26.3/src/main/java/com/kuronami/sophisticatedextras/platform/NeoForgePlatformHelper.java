package com.kuronami.sophisticatedextras.platform;

import com.kuronami.sophisticatedextras.Config;
import com.kuronami.sophisticatedextras.platform.services.IPlatformHelper;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;

public class NeoForgePlatformHelper implements IPlatformHelper {

    @Override
    public String getPlatformName() {

        return "NeoForge";
    }

    @Override
    public boolean isModLoaded(String modId) {

        return ModList.get().isLoaded(modId);
    }

    @Override
    public boolean isDevelopmentEnvironment() {

        return !FMLEnvironment.isProduction();
    }

    @Override
    public boolean isAutoDisplayEnabled() {

        // サーバー設定はワールドに入るまで読まれない。それまでは既定の有効として扱う。
        return !Config.SPEC.isLoaded() || Config.AUTO_DISPLAY_ENABLED.get();
    }

    @Override
    public boolean isMagnetRangeEnabled() {

        return !Config.SPEC.isLoaded() || Config.MAGNET_RANGE_ENABLED.get();
    }

    @Override
    public boolean isFilterFacesEnabled() {

        return !Config.SPEC.isLoaded() || Config.FILTER_FACES_ENABLED.get();
    }

    @Override
    public boolean isChestAutoMerge() {

        return !Config.SPEC.isLoaded() || Config.CHEST_AUTO_MERGE.get();
    }

    @Override
    public boolean isControllerListEnabled() {

        return !Config.SPEC.isLoaded() || Config.CONTROLLER_LIST_ENABLED.get();
    }
}
