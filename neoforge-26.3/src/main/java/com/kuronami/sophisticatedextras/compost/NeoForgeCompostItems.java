package com.kuronami.sophisticatedextras.compost;

import com.kuronami.sophisticatedextras.Constants;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class NeoForgeCompostItems {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Constants.MOD_ID);

    public static final DeferredItem<CompostUpgradeItem> COMPOST_UPGRADE =
            ITEMS.registerItem("compost_upgrade", CompostUpgradeItem::new);

    private NeoForgeCompostItems() {
    }

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
        eventBus.addListener(NeoForgeCompostItems::onRegisterMenus);
    }

    private static void onRegisterMenus(RegisterEvent event) {
        if (event.getRegistryKey().equals(net.minecraft.core.registries.Registries.MENU)) {
            CompostUpgradeRegistration.registerContainer();
        }
    }
}
