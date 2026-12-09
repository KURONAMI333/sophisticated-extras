package com.kuronami.sophisticatedextras.mixin;

import com.kuronami.sophisticatedextras.MixinState;
import com.kuronami.sophisticatedextras.magnetrange.MagnetRangeAccess;
import com.kuronami.sophisticatedextras.platform.Services;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 本体の {@code pickupItems} / {@code pickupXpOrbs} はどちらも先頭で
 * {@code MagnetUpgradeItem.getRadius()} を呼んで AABB を作る。その戻り値を、
 * このアップグレードに保存された範囲（無ければ本来値）に差し替える。
 */
@Mixin(MagnetUpgradeWrapper.class)
public class MagnetRadiusMixin implements MixinState.MagnetRadiusMarker {


    @Redirect(method = {"pickupItems", "pickupXpOrbs"},
            at = @At(value = "INVOKE",
                    target = "Lnet/p3pp3rf1y/sophisticatedcore/upgrades/magnet/MagnetUpgradeItem;getRadius()I"))
    private int sophisticatedextras$effectiveRadius(MagnetUpgradeItem item) {
        if (!Services.PLATFORM.isMagnetRangeEnabled()) {
            return item.getRadius();
        }
        IUpgradeWrapper wrapper = (IUpgradeWrapper) (Object) this;
        return MagnetRangeAccess.effectiveRadius(item, wrapper.getUpgradeStack());
    }
}
