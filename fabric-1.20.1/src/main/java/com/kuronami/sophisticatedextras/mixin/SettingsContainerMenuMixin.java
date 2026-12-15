package com.kuronami.sophisticatedextras.mixin;

import com.kuronami.sophisticatedextras.MixinState;
import com.kuronami.sophisticatedextras.autodisplay.AutoDisplayFeature;
import net.minecraft.network.protocol.game.ClientboundContainerSetDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.p3pp3rf1y.sophisticatedcore.common.gui.SettingsContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 開いている箱の自動ラベル表示の状態をクライアントへ同期する。本体のコンテナ同期が
 * 画面を開いた時（{@code sendAllDataToRemote}）と変化した時（{@code broadcastChanges}）に
 * 呼ばれるのに相乗りして、{@code ClientboundContainerSetDataPacket} で送る。
 */
@Mixin(SettingsContainerMenu.class)
public class SettingsContainerMenuMixin implements MixinState.AutoDisplaySyncState, MixinState.SettingsMenuSyncMarker {

    private boolean sophisticatedextras$autoDisplayDisabled;
    private int sophisticatedextras$lastSyncedAutoDisplay = -1;

    @Override
    public boolean sophisticatedextras$isAutoDisplayDisabled() {
        return sophisticatedextras$autoDisplayDisabled;
    }

    @Override
    public void sophisticatedextras$setAutoDisplayDisabled(boolean disabled) {
        sophisticatedextras$autoDisplayDisabled = disabled;
    }

    @Inject(method = "sendAllDataToRemote", at = @At("TAIL"))
    private void sophisticatedextras$syncAutoDisplayOnOpen(CallbackInfo ci) {
        sophisticatedextras$syncAutoDisplay(true);
    }

    @Inject(method = "broadcastChanges", at = @At("TAIL"))
    private void sophisticatedextras$syncAutoDisplayOnChange(CallbackInfo ci) {
        sophisticatedextras$syncAutoDisplay(false);
    }

    private void sophisticatedextras$syncAutoDisplay(boolean force) {
        SettingsContainerMenu<?> menu = (SettingsContainerMenu<?>) (Object) this;
        if (!(menu.getPlayer() instanceof ServerPlayer serverPlayer)) {
            return;
        }
        ServerLevel level = (ServerLevel) serverPlayer.level();
        BlockEntity blockEntity = level.getBlockEntity(menu.getBlockPosition());
        if (!AutoDisplayFeature.isSupported(blockEntity)) {
            return;
        }
        int value = AutoDisplayFeature.isAutoDisplayDisabled(level, blockEntity) ? 1 : 0;
        if (force || value != sophisticatedextras$lastSyncedAutoDisplay) {
            sophisticatedextras$lastSyncedAutoDisplay = value;
            serverPlayer.connection.send(new ClientboundContainerSetDataPacket(
                    menu.containerId, AutoDisplayFeature.SYNC_DATA_ID, value));
        }
    }
}
