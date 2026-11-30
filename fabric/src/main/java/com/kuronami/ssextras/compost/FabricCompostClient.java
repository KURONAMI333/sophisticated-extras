package com.kuronami.ssextras.compost;

import net.fabricmc.api.ClientModInitializer;

public final class FabricCompostClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        CompostUpgradeRegistration.registerTab();
    }
}
