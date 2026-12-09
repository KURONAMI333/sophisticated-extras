package com.kuronami.sophisticatedextras.controllerlist.client;

import com.kuronami.sophisticatedextras.controllerlist.ControllerListMenu;
import net.minecraft.client.Minecraft;

/**
 * クライアントの画面高さから行数を決める。クライアントでのみ呼ばれる。
 */
public final class ControllerListRows {

    private ControllerListRows() {
    }

    public static int clientRows() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.getWindow() == null) {
            return 6;
        }
        return ControllerListMenu.rowsForHeight(minecraft.getWindow().getGuiScaledHeight());
    }
}
