package com.kuronami.sophisticatedextras.controllerlist;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

/**
 * Forge の右クリック検出。メニューの開閉処理は共通側に寄せる。
 * 登録は {@code SophisticatedExtras} のコンストラクタから行う。
 */
public final class ForgeControllerListHooks {

    private ForgeControllerListHooks() {
    }

    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        if (!event.getItemStack().isEmpty() || event.getEntity().isShiftKeyDown()) {
            return;
        }
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer serverPlayer)) {
            return;
        }
        if (!ControllerListOpener.canOpen(serverPlayer, event.getPos())) {
            return;
        }
        event.setCanceled(true);
        ControllerListOpener.open(serverPlayer, event.getPos());
    }
}
