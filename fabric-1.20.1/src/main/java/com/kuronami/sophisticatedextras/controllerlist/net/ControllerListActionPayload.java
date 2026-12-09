package com.kuronami.sophisticatedextras.controllerlist.net;

import com.kuronami.sophisticatedextras.Constants;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * クライアントからサーバーへの取り出し・投入の要求。
 *
 * <p>個数は送らない。1スタック分・半分・持ち物へ、の別だけを送り、
 * 実際の個数はサーバーがテンプレートから決める。
 */
public record ControllerListActionPayload(BlockPos pos, Action action, ItemStack template) {

    public enum Action {
        EXTRACT_FULL,
        EXTRACT_HALF,
        EXTRACT_TO_INVENTORY,
        INSERT_CARRIED,
        /** 知らない ordinal をここへ落とす。サーバー側では何もしない。 */
        UNKNOWN
    }

    public static final ResourceLocation CHANNEL =
            new ResourceLocation(Constants.MOD_ID, "controller_list_action");

    public static void write(FriendlyByteBuf buf, ControllerListActionPayload payload) {
        buf.writeBlockPos(payload.pos);
        buf.writeVarInt(payload.action.ordinal());
        ControllerListSyncPayload.writeStack(buf, payload.template);
    }

    public static ControllerListActionPayload read(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        Action[] actions = Action.values();
        int ordinal = buf.readVarInt();
        Action action = ordinal >= 0 && ordinal < actions.length ? actions[ordinal] : Action.UNKNOWN;
        return new ControllerListActionPayload(pos, action, ControllerListSyncPayload.readStack(buf));
    }
}
