package com.kuronami.ssextras.controllerlist;

import com.kuronami.ssextras.controllerlist.net.ControllerListActionPayload;
import com.kuronami.ssextras.controllerlist.net.ControllerListSyncPayload;
import com.kuronami.ssextras.platform.services.IControllerListNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public final class FabricControllerListNetworking implements IControllerListNetworking {

    @Override
    public void sendSync(ServerPlayer player, ControllerListSyncPayload payload) {
        ServerPlayNetworking.send(player, payload);
    }

    @Override
    public void sendAction(ControllerListActionPayload payload) {
        ClientPlayNetworking.send(payload);
    }
}
