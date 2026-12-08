package com.kuronami.ssextras.controllerlist.client;

import com.kuronami.ssextras.controllerlist.ControllerListMenu;
import com.kuronami.ssextras.controllerlist.net.ControllerListSyncPayload;
import net.minecraft.client.Minecraft;

/**
 * サーバーからの同期をクライアントのメニューへ反映する。クライアントでのみ呼ばれる。
 */
public final class ControllerListClientHandler {

    private ControllerListClientHandler() {
    }

    public static void onSync(ControllerListSyncPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.player == null) {
            return;
        }
        if (minecraft.player.containerMenu instanceof ControllerListMenu menu) {
            menu.applySync(payload);
        }
    }
}
