package com.kuronami.ssextras.controllerlist;

import com.kuronami.ssextras.Constants;
import com.kuronami.ssextras.controllerlist.client.ControllerListScreen;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
public final class ForgeControllerListClient {

    private ForgeControllerListClient() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(
                ForgeControllerListMenus.CONTROLLER_LIST.get(), ControllerListScreen::new));
    }
}
