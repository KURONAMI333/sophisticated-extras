package com.kuronami.sophisticatedextras.controllerlist;

import com.kuronami.sophisticatedextras.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.jetbrains.annotations.NotNull;

/**
 * コントローラ一覧画面を開く共通の入口。右クリックの検出はローダー側、開く処理はここ。
 */
public final class ControllerListOpener {

    private ControllerListOpener() {
    }

    /** 対象のコントローラを開けるか（設定・位置・ブロック種別）。 */
    public static boolean canOpen(ServerPlayer player, BlockPos pos) {
        if (!Services.PLATFORM.isControllerListEnabled()) {
            return false;
        }
        return ControllerHostAccess.isController(player.level().getBlockEntity(pos));
    }

    public static Object controllerAt(ServerPlayer player, BlockPos pos) {
        Object candidate = player.level().getBlockEntity(pos);
        return ControllerHostAccess.isController(candidate) ? candidate : null;
    }

    /** サーバー側で画面を開く。 */
    public static void open(ServerPlayer player, BlockPos pos) {
        MenuProvider provider = new MenuProvider() {
            @Override
            public @NotNull Component getDisplayName() {
                return Component.translatable("gui.sophisticatedextras.controller_list.title");
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
                ControllerListMenu.setPendingPos(pos);
                try {
                    return new ControllerListMenu(containerId, inventory);
                } finally {
                    ControllerListMenu.clearPendingPos();
                }
            }
        };
        player.openMenu(provider);
    }
}
