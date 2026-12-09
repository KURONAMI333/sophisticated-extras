package com.kuronami.sophisticatedextras.controllerlist;

import com.kuronami.sophisticatedextras.controllerlist.net.ControllerListActionPayload;
import com.kuronami.sophisticatedextras.controllerlist.net.ControllerListSyncPayload;
import com.kuronami.sophisticatedextras.platform.services.IControllerListNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public final class FabricControllerListNetworking implements IControllerListNetworking {

    @Override
    public void sendSync(ServerPlayer player, ControllerListSyncPayload payload) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        ControllerListSyncPayload.write(buf, payload);
        ServerPlayNetworking.send(player, ControllerListSyncPayload.CHANNEL, buf);
    }

    @Override
    public void sendAction(ControllerListActionPayload payload) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        ControllerListActionPayload.write(buf, payload);
        ClientPlayNetworking.send(ControllerListActionPayload.CHANNEL, buf);
    }
}
