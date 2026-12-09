package com.kuronami.sophisticatedextras.controllerlist;

import com.kuronami.sophisticatedextras.Constants;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryObject;

/**
 * Forge 側のメニュー種別。共通の {@link ControllerListMenus} へも登録する。
 */
public final class ForgeControllerListMenus {

    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, Constants.MOD_ID);

    public static final RegistryObject<MenuType<ControllerListMenu>> CONTROLLER_LIST =
            MENUS.register("controller_list", () -> new MenuType<ControllerListMenu>(
                    ControllerListMenu::new, net.minecraft.world.flag.FeatureFlagSet.of()));

    private ForgeControllerListMenus() {
    }

    public static void register(IEventBus eventBus) {
        MENUS.register(eventBus);
        eventBus.addListener((RegisterEvent event) -> {
            if (event.getRegistryKey().equals(Registries.MENU)) {
                ControllerListMenus.register(CONTROLLER_LIST.get());
            }
        });
    }
}
