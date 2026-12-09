package com.kuronami.sophisticatedextras.controllerlist;

import com.kuronami.sophisticatedextras.Constants;
import com.kuronami.sophisticatedextras.controllerlist.client.ControllerListClientHandler;
import com.kuronami.sophisticatedextras.controllerlist.net.ControllerListActionPayload;
import com.kuronami.sophisticatedextras.controllerlist.net.ControllerListSyncPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * NeoForge の右クリック検出とパケット登録。メニューの開閉処理は共通側に寄せる。
 */
@EventBusSubscriber(modid = Constants.MOD_ID)
public final class NeoForgeControllerListHooks {

    private NeoForgeControllerListHooks() {
    }

    @SubscribeEvent
    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
                .playToClient(ControllerListSyncPayload.TYPE, ControllerListSyncPayload.STREAM_CODEC,
                        NeoForgeControllerListHooks::handleSync)
                .playToServer(ControllerListActionPayload.TYPE, ControllerListActionPayload.STREAM_CODEC,
                        NeoForgeControllerListHooks::handleAction);
    }

    private static void handleSync(ControllerListSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ControllerListClientHandler.onSync(payload));
    }

    private static void handleAction(ControllerListActionPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer serverPlayer) {
            ControllerListMenu menu = ControllerListMenu.menuOf(serverPlayer);
            if (menu != null) {
                menu.handleAction(serverPlayer, payload);
            }
        }
    }

    @SubscribeEvent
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
