package com.kuronami.sophisticatedextras.mixin;

import com.kuronami.sophisticatedextras.MixinState;
import com.kuronami.sophisticatedextras.filterfaces.FilterFaceAccess;
import com.kuronami.sophisticatedextras.platform.Services;
import net.minecraft.core.Direction;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.p3pp3rf1y.sophisticatedcore.inventory.ITrackedContentsItemHandler;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 箱の面ごとの外部ハンドラ。Forge 1.20.1 では外部ハンドラは
 * {@code getCapability(ForgeCapabilities.ITEM_HANDLER, Direction)} 経由で、
 * 戻り値は LazyOptional で包まれる。対象外の面のときだけ、その面向けに
 * フィルタ一覧を組み直したハンドラへ差し替える。
 * コントローラ側の同名メソッドは別クラスなのでここには掛からず、コントローラ経由は影響を受けない。
 */
@Mixin(StorageBlockEntity.class)
public class StorageExternalHandlerMixin implements MixinState.StorageExternalHandlerMarker {


    @Inject(method = "getCapability(Lnet/minecraftforge/common/capabilities/Capability;Lnet/minecraft/core/Direction;)Lnet/minecraftforge/common/util/LazyOptional;",
            at = @At("RETURN"), cancellable = true)
    private void sophisticatedextras$faceFilteredHandler(Capability<?> capability, Direction direction, CallbackInfoReturnable cir) {
        if (direction == null || capability != ForgeCapabilities.ITEM_HANDLER
                || !Services.PLATFORM.isFilterFacesEnabled()) {
            return;
        }
        StorageBlockEntity blockEntity = (StorageBlockEntity) (Object) this;
        ITrackedContentsItemHandler custom = FilterFaceAccess.createExternalHandlerIfNeeded(
                blockEntity.getStorageWrapper(), direction);
        if (custom != null) {
            cir.setReturnValue(LazyOptional.of(() -> (IItemHandler) custom));
        }
    }
}
