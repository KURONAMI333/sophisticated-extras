package com.kuronami.sophisticatedextras;


import com.kuronami.sophisticatedextras.autodisplay.AutoDisplayFeature;
import com.kuronami.sophisticatedextras.compost.ForgeCompostClient;
import com.kuronami.sophisticatedextras.compost.ForgeCompostItems;
import com.kuronami.sophisticatedextras.controllerlist.ForgeControllerListClient;
import com.kuronami.sophisticatedextras.controllerlist.ForgeControllerListHooks;
import com.kuronami.sophisticatedextras.controllerlist.ForgeControllerListMenus;
import com.kuronami.sophisticatedextras.controllerlist.ForgeControllerListNetworking;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(Constants.MOD_ID)
public class SophisticatedExtras {

    public SophisticatedExtras() {
        var eventBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, Config.SPEC);

        // 中身の変更は Mixin がキューに積み、tick の終わりにまとめて表示へ反映する。
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) {
                AutoDisplayFeature.endServerTick();
            }
        });

        ForgeCompostItems.register(eventBus);
        ForgeControllerListMenus.register(eventBus);
        ForgeControllerListNetworking.register();

        // @Mod.EventBusSubscriber はこの dev 実行では購読されなかったため、
        // mod-120 と同じくコンストラクタで直接登録する。
        MinecraftForge.EVENT_BUS.addListener(ForgeControllerListHooks::onRightClickBlock);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            eventBus.addListener(ForgeCompostClient::onClientSetup);
            eventBus.addListener(ForgeControllerListClient::onClientSetup);
        }

        CommonClass.init();
    }
}
