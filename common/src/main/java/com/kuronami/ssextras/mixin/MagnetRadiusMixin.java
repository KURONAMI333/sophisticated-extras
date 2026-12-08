package com.kuronami.ssextras.mixin;

import com.kuronami.ssextras.MixinState;
import com.kuronami.ssextras.magnetrange.MagnetRangeAccess;
import com.kuronami.ssextras.platform.Services;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 本体の {@code pickupItems} / {@code pickupXpOrbs} はどちらも先頭で
 * {@code MagnetUpgradeItem.getRadius()} を呼んで AABB を作る。その戻り値を、
 * このアップグレードに保存された範囲（無ければ本来値）に差し替える。
 */
@Mixin(MagnetUpgradeWrapper.class)
public class MagnetRadiusMixin {

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void ssextras$markApplied(CallbackInfo ci) {
        MixinState.magnetRadiusApplied = true;
    }

    @Redirect(method = {"pickupItems", "pickupXpOrbs"},
            at = @At(value = "INVOKE",
                    target = "Lnet/p3pp3rf1y/sophisticatedcore/upgrades/magnet/MagnetUpgradeItem;getRadius()I"))
    private int ssextras$effectiveRadius(MagnetUpgradeItem item) {
        if (!Services.PLATFORM.isMagnetRangeEnabled()) {
            return item.getRadius();
        }
        IUpgradeWrapper wrapper = (IUpgradeWrapper) (Object) this;
        return MagnetRangeAccess.effectiveRadius(item, wrapper.getUpgradeStack());
    }
}
