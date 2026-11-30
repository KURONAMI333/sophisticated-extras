package com.kuronami.ssextras;

import com.kuronami.ssextras.autodisplay.AutoDisplayFeature;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

public class Ssextras implements ModInitializer {
    
    @Override
    public void onInitialize() {

        // 中身の変更は Mixin がキューに積み、tick の終わりにまとめて表示へ反映する。
        ServerTickEvents.END_SERVER_TICK.register(server -> AutoDisplayFeature.endServerTick());

        CommonClass.init();
    }
}
