package com.kuronami.sophisticatedextras.controllerlist;

import com.kuronami.sophisticatedextras.Constants;
import com.kuronami.sophisticatedextras.controllerlist.net.ControllerListActionPayload;
import com.kuronami.sophisticatedextras.controllerlist.net.ControllerListSyncPayload;
import com.kuronami.sophisticatedextras.platform.services.IControllerListNetworking;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Forge 1.20.1 の SimpleChannel。パケット id は登録順。
 */
public final class ForgeControllerListNetworking implements IControllerListNetworking {

    private static final String PROTOCOL_VERSION = "1";

    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Constants.MOD_ID, "controller_list"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals);

    private static volatile boolean registered;

    public ForgeControllerListNetworking() {
    }

    /** サーバー側の受信口込みで登録する。クライアント起動時の1回だけ呼ぶ。 */
    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        int id = 0;
        CHANNEL.messageBuilder(ControllerListSyncPayload.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((msg, buf) -> ControllerListSyncPayload.encode(buf, msg))
                .decoder(ControllerListSyncPayload::decode)
                .consumerMainThread(ForgeControllerListNetworking::handleSync)
                .add();
        CHANNEL.messageBuilder(ControllerListActionPayload.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder((msg, buf) -> ControllerListActionPayload.encode(buf, msg))
                .decoder(ControllerListActionPayload::decode)
                .consumerMainThread(ForgeControllerListNetworking::handleAction)
                .add();
    }

    private static void handleSync(ControllerListSyncPayload payload,
                                    java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        ctx.get().setPacketHandled(true);
        com.kuronami.sophisticatedextras.controllerlist.client.ControllerListClientHandler.onSync(payload);
    }

    private static void handleAction(ControllerListActionPayload payload,
                                     java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
        ctx.get().setPacketHandled(true);
        if (ctx.get().getDirection() == NetworkDirection.PLAY_TO_SERVER) {
            ServerPlayer serverPlayer = ctx.get().getSender();
            if (serverPlayer != null) {
                ControllerListMenu menu = ControllerListMenu.menuOf(serverPlayer);
                if (menu != null) {
                    menu.handleAction(serverPlayer, payload);
                }
            }
        }
    }

    @Override
    public void sendSync(ServerPlayer player, ControllerListSyncPayload payload) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), payload);
    }

    @Override
    public void sendAction(ControllerListActionPayload payload) {
        CHANNEL.sendToServer(payload);
    }
}
