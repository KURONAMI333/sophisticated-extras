package com.kuronami.ssextras;


import com.kuronami.ssextras.autodisplay.AutoDisplayFeature;
import com.kuronami.ssextras.compost.ForgeCompostClient;
import com.kuronami.ssextras.compost.ForgeCompostItems;
import com.kuronami.ssextras.controllerlist.ForgeControllerListClient;
import com.kuronami.ssextras.controllerlist.ForgeControllerListHooks;
import com.kuronami.ssextras.controllerlist.ForgeControllerListMenus;
import com.kuronami.ssextras.controllerlist.ForgeControllerListNetworking;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(Constants.MOD_ID)
public class Ssextras {

    public Ssextras() {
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
