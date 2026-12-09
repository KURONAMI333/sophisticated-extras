package com.kuronami.sophisticatedextras.controllerlist.net;

import com.kuronami.sophisticatedextras.Constants;
import com.kuronami.sophisticatedextras.controllerlist.ControllerListEntry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * サーバーからクライアントへの合算一覧の同期。
 *
 * <p>開いた時は全量（{@code full=true}）、以後は変わった種類だけ（追加・個数の変化・消えた種類）。
 * カーソル上の物も毎回入れる（取り出し・投入の結果をクライアントへ反映するため）。
 */
public record ControllerListSyncPayload(
        BlockPos pos,
        boolean full,
        List<ControllerListEntry> upserts,
        List<ItemStack> removals,
        ItemStack carried) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ControllerListSyncPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "controller_list_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ControllerListSyncPayload> STREAM_CODEC =
            StreamCodec.of(ControllerListSyncPayload::write, ControllerListSyncPayload::read);

    private static void write(RegistryFriendlyByteBuf buf, ControllerListSyncPayload payload) {
        buf.writeBlockPos(payload.pos);
        buf.writeBoolean(payload.full);
        buf.writeVarInt(payload.upserts.size());
        for (ControllerListEntry entry : payload.upserts) {
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, entry.template());
            buf.writeVarLong(entry.count());
        }
        buf.writeVarInt(payload.removals.size());
        for (ItemStack removal : payload.removals) {
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, removal);
        }
        ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, payload.carried);
    }

    private static ControllerListSyncPayload read(RegistryFriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        boolean full = buf.readBoolean();
        int upsertCount = buf.readVarInt();
        List<ControllerListEntry> upserts = new ArrayList<>(upsertCount);
        for (int i = 0; i < upsertCount; i++) {
            upserts.add(new ControllerListEntry(ItemStack.OPTIONAL_STREAM_CODEC.decode(buf), buf.readVarLong()));
        }
        int removalCount = buf.readVarInt();
        List<ItemStack> removals = new ArrayList<>(removalCount);
        for (int i = 0; i < removalCount; i++) {
            removals.add(ItemStack.OPTIONAL_STREAM_CODEC.decode(buf));
        }
        return new ControllerListSyncPayload(pos, full, upserts, removals, ItemStack.OPTIONAL_STREAM_CODEC.decode(buf));
    }

    @Override
    public CustomPacketPayload.Type<? extends ControllerListSyncPayload> type() {
        return TYPE;
    }
}
