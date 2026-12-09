package com.kuronami.sophisticatedextras.controllerlist.net;

import com.kuronami.sophisticatedextras.Constants;
import com.kuronami.sophisticatedextras.controllerlist.ControllerListEntry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * サーバーからクライアントへの合算一覧の同期。
 *
 * <p>開いた時は全量（{@code full=true}）、以後は変わった種類だけ（追加・個数の変化・消えた種類）。
 * カーソル上の物も毎回入れる（取り出し・投入の結果をクライアントへ反映するため）。
 *
 * <p>1.20.1 には {@code CustomPacketPayload} / {@code StreamCodec} が無いため、生の
 * {@link FriendlyByteBuf} へ手書きする。
 */
public record ControllerListSyncPayload(
        BlockPos pos,
        boolean full,
        List<ControllerListEntry> upserts,
        List<ItemStack> removals,
        ItemStack carried) {

    public static final ResourceLocation CHANNEL =
            new ResourceLocation(Constants.MOD_ID, "controller_list_sync");

    public static void write(FriendlyByteBuf buf, ControllerListSyncPayload payload) {
        buf.writeBlockPos(payload.pos);
        buf.writeBoolean(payload.full);
        buf.writeVarInt(payload.upserts.size());
        for (ControllerListEntry entry : payload.upserts) {
            writeStack(buf, entry.template());
            buf.writeVarLong(entry.count());
        }
        buf.writeVarInt(payload.removals.size());
        for (ItemStack removal : payload.removals) {
            writeStack(buf, removal);
        }
        writeStack(buf, payload.carried);
    }

    public static ControllerListSyncPayload read(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        boolean full = buf.readBoolean();
        int upsertCount = buf.readVarInt();
        List<ControllerListEntry> upserts = new ArrayList<>(upsertCount);
        for (int i = 0; i < upsertCount; i++) {
            upserts.add(new ControllerListEntry(readStack(buf), buf.readVarLong()));
        }
        int removalCount = buf.readVarInt();
        List<ItemStack> removals = new ArrayList<>(removalCount);
        for (int i = 0; i < removalCount; i++) {
            removals.add(readStack(buf));
        }
        return new ControllerListSyncPayload(pos, full, upserts, removals, readStack(buf));
    }

    static void writeStack(FriendlyByteBuf buf, ItemStack stack) {
        buf.writeBoolean(stack != null && !stack.isEmpty());
        if (stack != null && !stack.isEmpty()) {
            buf.writeItem(stack);
        }
    }

    static ItemStack readStack(FriendlyByteBuf buf) {
        return buf.readBoolean() ? buf.readItem() : ItemStack.EMPTY;
    }
}
