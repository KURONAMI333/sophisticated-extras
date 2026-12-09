package com.kuronami.sophisticatedextras.controllerlist.net;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.FriendlyByteBuf;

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

    public static void encode(FriendlyByteBuf buf, ControllerListActionPayload payload) {
        buf.writeBlockPos(payload.pos);
        buf.writeVarInt(payload.action.ordinal());
        buf.writeItemStack(payload.template, false);
    }

    public static ControllerListActionPayload decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        Action[] actions = Action.values();
        int ordinal = buf.readVarInt();
        Action action = ordinal >= 0 && ordinal < actions.length ? actions[ordinal] : Action.UNKNOWN;
        return new ControllerListActionPayload(pos, action, buf.readItem());
    }
}
