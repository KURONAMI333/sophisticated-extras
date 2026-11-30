package com.kuronami.ssextras;

import com.kuronami.ssextras.autodisplay.AutoDisplayFeature;
import com.kuronami.ssextras.compost.CompostUpgradeItem;
import com.kuronami.ssextras.compost.CompostUpgradeRegistration;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.core.Registry;

public class Ssextras implements ModInitializer {
    
    @Override
    public void onInitialize() {

        // 中身の変更は Mixin がキューに積み、tick の終わりにまとめて表示へ反映する。
        ServerTickEvents.END_SERVER_TICK.register(server -> AutoDisplayFeature.endServerTick());

        Registry.register(BuiltInRegistries.ITEM,
                ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "compost_upgrade"),
                (Item) new CompostUpgradeItem());
        CompostUpgradeRegistration.registerContainer();

        CommonClass.init();
    }
}
