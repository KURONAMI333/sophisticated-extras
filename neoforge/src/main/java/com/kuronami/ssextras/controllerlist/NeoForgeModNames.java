package com.kuronami.ssextras.controllerlist;

import com.kuronami.ssextras.platform.services.IModNameProvider;
import net.neoforged.fml.ModList;

public final class NeoForgeModNames implements IModNameProvider {

    @Override
    public String displayName(String modId) {
        return ModList.get().getModContainerById(modId)
                .map(container -> container.getModInfo().getDisplayName())
                .orElse(null);
    }
}
