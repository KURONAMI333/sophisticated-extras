package com.kuronami.sophisticatedextras.controllerlist;

import com.kuronami.sophisticatedextras.Constants;
import com.kuronami.sophisticatedextras.controllerlist.client.ControllerListScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
public final class NeoForgeControllerListClient {

    private NeoForgeControllerListClient() {
    }

    @SubscribeEvent
    public static void onRegisterScreens(RegisterMenuScreensEvent event) {
        event.register(NeoForgeControllerListMenus.CONTROLLER_LIST.get(), ControllerListScreen::new);
    }
}
