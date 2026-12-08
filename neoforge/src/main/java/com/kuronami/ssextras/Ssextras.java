package com.kuronami.ssextras;


import com.kuronami.ssextras.autodisplay.AutoDisplayFeature;
import com.kuronami.ssextras.compost.NeoForgeCompostItems;
import com.kuronami.ssextras.controllerlist.NeoForgeControllerListMenus;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@Mod(Constants.MOD_ID)
public class Ssextras {

    public Ssextras(IEventBus eventBus, ModContainer modContainer) {

        modContainer.registerConfig(ModConfig.Type.SERVER, Config.SPEC);

        // 中身の変更は Mixin がキューに積み、tick の終わりにまとめて表示へ反映する。
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> AutoDisplayFeature.endServerTick());

        NeoForgeCompostItems.register(eventBus);
        NeoForgeControllerListMenus.register(eventBus);

        CommonClass.init();
    }
}
