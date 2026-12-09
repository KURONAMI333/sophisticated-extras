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
        PacketDistributor.sendToServer(payload);
    }
}
