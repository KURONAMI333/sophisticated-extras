package com.kuronami.sophisticatedextras.mixin;

import com.kuronami.sophisticatedextras.MixinState;
import com.kuronami.sophisticatedextras.autodisplay.AutoDisplayFeature;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.p3pp3rf1y.sophisticatedcore.settings.itemdisplay.ItemDisplaySettingsContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 本体の設定コンテナ同期に相乗りして、自動ラベル表示のオン・オフをサーバー側の箱へ反映する。
 * 本体の同期メソッドは未知のキーを無視するので、こちらで自分のキーを拾う。
 */
@Mixin(ItemDisplaySettingsContainer.class)
public class ItemDisplaySettingsContainerMixin implements MixinState.ItemDisplayPacketMarker {


    @Inject(method = "handlePacket", at = @At("HEAD"), cancellable = true)
    private void sophisticatedextras$applyAutoDisplayDisabled(CompoundTag tag, CallbackInfo ci) {
        if (!tag.contains(AutoDisplayFeature.AUTO_DISPLAY_DISABLED_TAG)) {
            return;
        }
        ItemDisplaySettingsContainer container = (ItemDisplaySettingsContainer) (Object) this;
        if (container.getSettingsContainer().getPlayer() instanceof ServerPlayer serverPlayer) {
            BlockPos pos = container.getSettingsContainer().getBlockPosition();
            ServerLevel level = (ServerLevel) serverPlayer.level();
            BlockEntity blockEntity = level.getBlockEntity(pos);
            AutoDisplayFeature.setAutoDisplayDisabled(level, blockEntity, tag.getBoolean(AutoDisplayFeature.AUTO_DISPLAY_DISABLED_TAG).orElse(false));
            ci.cancel();
        }
    }
}
