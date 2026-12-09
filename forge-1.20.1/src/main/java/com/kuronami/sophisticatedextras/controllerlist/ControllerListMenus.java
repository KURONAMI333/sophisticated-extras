package com.kuronami.sophisticatedextras.controllerlist;

import net.minecraft.world.inventory.MenuType;

/**
 * メニュー種別の置き場。各ローダーが起動時にここへ実装を登録する。
 */
public final class ControllerListMenus {

    private static MenuType<ControllerListMenu> type;

    private ControllerListMenus() {
    }

    public static void register(MenuType<ControllerListMenu> menuType) {
        type = menuType;
    }

    public static MenuType<ControllerListMenu> type() {
        return type;
    }
}
