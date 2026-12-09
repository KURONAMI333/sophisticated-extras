package com.kuronami.sophisticatedextras.controllerlist;

import com.kuronami.sophisticatedextras.platform.services.IModNameProvider;
import net.fabricmc.loader.api.FabricLoader;

public final class FabricModNames implements IModNameProvider {

    @Override
    public String displayName(String modId) {
        return FabricLoader.getInstance().getModContainer(modId)
                .map(container -> container.getMetadata().getName())
                .orElse(null);
    }
}
