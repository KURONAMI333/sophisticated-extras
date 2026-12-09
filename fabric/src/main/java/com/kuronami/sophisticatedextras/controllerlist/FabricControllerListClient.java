package com.kuronami.sophisticatedextras.controllerlist;

import com.kuronami.sophisticatedextras.controllerlist.client.ControllerListClientHandler;
import com.kuronami.sophisticatedextras.controllerlist.client.ControllerListScreen;
import com.kuronami.sophisticatedextras.controllerlist.net.ControllerListSyncPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.screens.MenuScreens;

public final class FabricControllerListClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        MenuScreens.register(FabricControllerListMenus.CONTROLLER_LIST, ControllerListScreen::new);
        ClientPlayNetworking.registerGlobalReceiver(ControllerListSyncPayload.TYPE, (payload, context) ->
                context.client().execute(() -> ControllerListClientHandler.onSync(payload)));
    }
}
