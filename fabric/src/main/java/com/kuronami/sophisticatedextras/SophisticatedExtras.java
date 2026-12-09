package com.kuronami.sophisticatedextras;

import com.kuronami.sophisticatedextras.autodisplay.AutoDisplayFeature;
import com.kuronami.sophisticatedextras.compost.CompostUpgradeItem;
import com.kuronami.sophisticatedextras.compost.CompostUpgradeRegistration;
import com.kuronami.sophisticatedextras.controllerlist.ControllerListMenu;
import com.kuronami.sophisticatedextras.controllerlist.ControllerListOpener;
import com.kuronami.sophisticatedextras.controllerlist.FabricControllerListMenus;
import com.kuronami.sophisticatedextras.controllerlist.net.ControllerListActionPayload;
import com.kuronami.sophisticatedextras.controllerlist.net.ControllerListSyncPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.core.Registry;
import net.minecraft.world.InteractionResult;

public class SophisticatedExtras implements ModInitializer {
    
    @Override
    public void onInitialize() {

        // 中身の変更は Mixin がキューに積み、tick の終わりにまとめて表示へ反映する。
        ServerTickEvents.END_SERVER_TICK.register(server -> AutoDisplayFeature.endServerTick());

        Registry.register(BuiltInRegistries.ITEM,
                ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "compost_upgrade"),
                (Item) new CompostUpgradeItem());
        CompostUpgradeRegistration.registerContainer();

        FabricControllerListMenus.register();
        PayloadTypeRegistry.playS2C().register(ControllerListSyncPayload.TYPE, ControllerListSyncPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(ControllerListActionPayload.TYPE, ControllerListActionPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ControllerListActionPayload.TYPE, (payload, context) -> {
            ServerPlayer serverPlayer = context.player();
            context.server().execute(() -> {
                ControllerListMenu menu = ControllerListMenu.menuOf(serverPlayer);
                if (menu != null) {
                    menu.handleAction(serverPlayer, payload);
                }
            });
        });
        UseBlockCallback.EVENT.register((player, level, hand, hitResult) -> {
            if (hand != InteractionHand.MAIN_HAND || !player.getMainHandItem().isEmpty() || player.isShiftKeyDown()) {
                return InteractionResult.PASS;
            }
            if (level.isClientSide()) {
                return InteractionResult.PASS;
            }
            if (!(player instanceof ServerPlayer serverPlayer)) {
                return InteractionResult.PASS;
            }
            if (!ControllerListOpener.canOpen(serverPlayer, hitResult.getBlockPos())) {
                return InteractionResult.PASS;
            }
            ControllerListOpener.open(serverPlayer, hitResult.getBlockPos());
            return InteractionResult.CONSUME;
        });

        CommonClass.init();
    }
}
