package com.kuronami.sophisticatedextras.mixin;

import com.kuronami.sophisticatedextras.MixinState;
import com.kuronami.sophisticatedextras.filterfaces.FilterFaceAccess;
import net.minecraft.nbt.CompoundTag;
import net.p3pp3rf1y.sophisticatedcore.upgrades.filter.FilterUpgradeContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 本体のコンテナ同期に相乗りして、面の選択（ビット列）をサーバー側のアップグレードへ反映する。
 */
@Mixin(FilterUpgradeContainer.class)
public class FilterContainerPacketMixin implements MixinState.FilterPacketMarker {


    @Inject(method = "handlePacket", at = @At("HEAD"))
    private void sophisticatedextras$applyFaces(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains(FilterFaceAccess.DATA_KEY)) {
            FilterUpgradeContainer container = (FilterUpgradeContainer) (Object) this;
            FilterFaceAccess.setFaces(container.getUpgradeWrapper(),
                    FilterFaceAccess.facesFromMask(tag.getInt(FilterFaceAccess.DATA_KEY).orElse(0)));
        }
    }
}
