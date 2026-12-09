package com.kuronami.sophisticatedextras.controllerlist;

import com.kuronami.sophisticatedextras.Constants;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * NeoForge 側のメニュー種別。共通の {@link ControllerListMenus} へも登録する。
 */
public final class NeoForgeControllerListMenus {

    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, Constants.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<ControllerListMenu>> CONTROLLER_LIST =
            MENUS.register("controller_list",
                    () -> IMenuTypeExtension.create((id, inv, buf) -> new ControllerListMenu(id, inv)));

    private NeoForgeControllerListMenus() {
    }

    public static void register(IEventBus eventBus) {
        MENUS.register(eventBus);
        eventBus.addListener((net.neoforged.neoforge.registries.RegisterEvent event) -> {
            if (event.getRegistryKey().equals(Registries.MENU)) {
                ControllerListMenus.register(CONTROLLER_LIST.get());
            }
        });
    }
}
