package com.kuronami.sophisticatedextras.controllerlist;

import com.kuronami.sophisticatedextras.controllerlist.client.ControllerListScreen;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** クライアント側の初期化。登録は {@code SophisticatedExtras} のコンストラクタから行う。 */
public final class ForgeControllerListClient {

    private ForgeControllerListClient() {
    }

    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(
                ForgeControllerListMenus.CONTROLLER_LIST.get(), ControllerListScreen::new));
    }
}
