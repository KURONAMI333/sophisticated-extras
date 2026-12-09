package com.kuronami.sophisticatedextras.controllerlist;

import com.kuronami.sophisticatedextras.controllerlist.net.ControllerListActionPayload;
import com.kuronami.sophisticatedextras.controllerlist.net.ControllerListSyncPayload;
import com.kuronami.sophisticatedextras.platform.services.IControllerListNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

public final class NeoForgeControllerListNetworking implements IControllerListNetworking {

    @Override
    public void sendSync(ServerPlayer player, ControllerListSyncPayload payload) {
        PacketDistributor.sendToPlayer(player, payload);
    }

    @Override
    public void sendAction(ControllerListActionPayload payload) {
        ClientSender.send(payload);
    }

    /**
     * 26.3 の client→server 送信は client 専用の {@code ClientPacketDistributor} に移った。
     * このクラスは ServiceLoader 経由で両 dist に載るので、client 専用クラスへの参照は
     * 別クラスに閉じ込め、client 経路（画面）から呼ばれた時だけ解決されるようにする。
     * 専用サーバーはこのメソッドを一度も実行しない。
     */
    private static final class ClientSender {

        private ClientSender() {
        }

        static void send(ControllerListActionPayload payload) {
            net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(payload);
        }
    }
}
