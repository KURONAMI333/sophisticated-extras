package com.kuronami.sophisticatedextras.mixin;

import com.kuronami.sophisticatedextras.MixinState;
import com.kuronami.sophisticatedextras.magnetrange.MagnetRangeAccess;
import net.minecraft.nbt.CompoundTag;
import net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 本体のコンテナ同期（{@code UpgradeContainerBase.sendDataToServer} →
 * {@code SyncContainerClientDataPayload} → {@code handlePacket}）に相乗りする。
 * 本体の {@code handlePacket} は未知のキーを無視するので、こちらで自分のキーを拾う。
 */
@Mixin(MagnetUpgradeContainer.class)
public class MagnetContainerPacketMixin implements MixinState.MagnetPacketMarker {


    @Inject(method = "handlePacket", at = @At("HEAD"))
    private void sophisticatedextras$applyRange(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains(MagnetRangeAccess.DATA_KEY)) {
            MagnetUpgradeContainer container = (MagnetUpgradeContainer) (Object) this;
            MagnetRangeAccess.setRange(container.getUpgradeWrapper(),
                    tag.getInt(MagnetRangeAccess.DATA_KEY).orElse(0));
        }
    }
}
