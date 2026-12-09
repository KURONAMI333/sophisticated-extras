package com.kuronami.sophisticatedextras.controllerlist.net;

import com.kuronami.sophisticatedextras.controllerlist.ControllerListEntry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;

/**
 * サーバーからクライアントへの合算一覧の同期。
 *
 * <p>開いた時は全量（{@code full=true}）、以後は変わった種類だけ（追加・個数の変化・消えた種類）。
 * カーソル上の物も毎回入れる（取り出し・投入の結果をクライアントへ反映するため）。
 *
 * <p>Forge 1.20.1 では {@code CustomPacketPayload} が無いため、送受信は
 * {@code ForgeControllerListNetworking} の SimpleChannel がこの encode/decode を使う。
 */
public record ControllerListSyncPayload(
        BlockPos pos,
        boolean full,
        List<ControllerListEntry> upserts,
        List<ItemStack> removals,
        ItemStack carried) {

    public static void encode(FriendlyByteBuf buf, ControllerListSyncPayload payload) {
        buf.writeBlockPos(payload.pos);
        buf.writeBoolean(payload.full);
        buf.writeVarInt(payload.upserts.size());
        for (ControllerListEntry entry : payload.upserts) {
            buf.writeItemStack(entry.template(), false);
            buf.writeVarLong(entry.count());
        }
        buf.writeVarInt(payload.removals.size());
        for (ItemStack removal : payload.removals) {
            buf.writeItemStack(removal, false);
        }
        buf.writeItemStack(payload.carried, false);
    }

    public static ControllerListSyncPayload decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        boolean full = buf.readBoolean();
        int upsertCount = buf.readVarInt();
        List<ControllerListEntry> upserts = new ArrayList<>(upsertCount);
        for (int i = 0; i < upsertCount; i++) {
            upserts.add(new ControllerListEntry(buf.readItem(), buf.readVarLong()));
        }
        int removalCount = buf.readVarInt();
        List<ItemStack> removals = new ArrayList<>(removalCount);
        for (int i = 0; i < removalCount; i++) {
            removals.add(buf.readItem());
        }
        return new ControllerListSyncPayload(pos, full, upserts, removals, buf.readItem());
    }
}
