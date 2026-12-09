package com.kuronami.sophisticatedextras.controllerlist.net;

import com.kuronami.sophisticatedextras.Constants;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * クライアントからサーバーへの取り出し・投入の要求。
 *
 * <p>個数は送らない。1スタック分・半分・持ち物へ、の別だけを送り、
 * 実際の個数はサーバーがテンプレートから決める。
 */
public record ControllerListActionPayload(BlockPos pos, Action action, ItemStack template) implements CustomPacketPayload {

    public enum Action {
        EXTRACT_FULL,
        EXTRACT_HALF,
        EXTRACT_TO_INVENTORY,
        INSERT_CARRIED,
        /** 知らない ordinal をここへ落とす。サーバー側では何もしない。 */
        UNKNOWN
    }

    public static final CustomPacketPayload.Type<ControllerListActionPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "controller_list_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ControllerListActionPayload> STREAM_CODEC =
            StreamCodec.of(ControllerListActionPayload::write, ControllerListActionPayload::read);

    private static void write(RegistryFriendlyByteBuf buf, ControllerListActionPayload payload) {
        buf.writeBlockPos(payload.pos);
        buf.writeVarInt(payload.action.ordinal());
        ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, payload.template);
    }

    private static ControllerListActionPayload read(RegistryFriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        Action[] actions = Action.values();
        int ordinal = buf.readVarInt();
        Action action = ordinal >= 0 && ordinal < actions.length ? actions[ordinal] : Action.UNKNOWN;
        return new ControllerListActionPayload(pos, action, ItemStack.OPTIONAL_STREAM_CODEC.decode(buf));
    }

    @Override
    public CustomPacketPayload.Type<? extends ControllerListActionPayload> type() {
        return TYPE;
    }
}
