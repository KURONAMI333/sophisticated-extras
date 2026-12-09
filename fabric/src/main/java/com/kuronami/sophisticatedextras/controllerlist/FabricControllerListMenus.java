package com.kuronami.sophisticatedextras.controllerlist;

import com.kuronami.sophisticatedextras.Constants;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.MenuType;

/**
 * Fabric 側のメニュー種別。共通の {@link ControllerListMenus} へも登録する。
 */
public final class FabricControllerListMenus {

    public static final MenuType<ControllerListMenu> CONTROLLER_LIST = Registry.register(
            BuiltInRegistries.MENU,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "controller_list"),
            new MenuType<>(ControllerListMenu::new, FeatureFlagSet.of()));

    private FabricControllerListMenus() {
    }

    public static void register() {
        ControllerListMenus.register(CONTROLLER_LIST);
    }
}
