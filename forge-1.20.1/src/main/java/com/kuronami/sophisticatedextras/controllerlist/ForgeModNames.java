package com.kuronami.sophisticatedextras.controllerlist;

import com.kuronami.sophisticatedextras.platform.services.IModNameProvider;
import net.minecraftforge.fml.ModList;

public final class ForgeModNames implements IModNameProvider {

    @Override
    public String displayName(String modId) {
        return ModList.get().getModContainerById(modId)
                .map(container -> container.getModInfo().getDisplayName())
                .orElse(null);
    }
}
