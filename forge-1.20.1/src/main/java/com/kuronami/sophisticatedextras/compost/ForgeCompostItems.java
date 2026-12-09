package com.kuronami.sophisticatedextras.compost;

import com.kuronami.sophisticatedextras.Constants;
import net.minecraft.core.registries.Registries;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryObject;

public final class ForgeCompostItems {

    public static final DeferredRegister<net.minecraft.world.item.Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, Constants.MOD_ID);

    public static final RegistryObject<CompostUpgradeItem> COMPOST_UPGRADE =
            ITEMS.register("compost_upgrade", CompostUpgradeItem::new);

    private ForgeCompostItems() {
    }

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
        eventBus.addListener(ForgeCompostItems::onRegisterMenus);
    }

    private static void onRegisterMenus(RegisterEvent event) {
        if (event.getRegistryKey().equals(Registries.MENU)) {
            CompostUpgradeRegistration.registerContainer();
        }
    }
}
