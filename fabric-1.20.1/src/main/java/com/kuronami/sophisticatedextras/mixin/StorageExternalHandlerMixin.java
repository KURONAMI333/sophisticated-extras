package com.kuronami.sophisticatedextras.mixin;

import com.kuronami.sophisticatedextras.MixinState;
import com.kuronami.sophisticatedextras.filterfaces.FilterFaceAccess;
import com.kuronami.sophisticatedextras.platform.Services;
import net.fabricmc.fabric.api.lookup.v1.block.BlockApiLookup;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.Direction;
import net.p3pp3rf1y.porting_lib.base.util.LazyOptional;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 箱の面ごとの外部ハンドラ。1.20.1 Fabric 版の本体は {@code getExternalItemHandler(Direction)}
 * を持たず、露出は {@code getCapability(BlockApiLookup, context)} で行う：lookup が
 * {@code ItemStorage.SIDED} のときだけ {@code LazyOptional<SlottedStackStorage>} を返し、
 * 中身は面によらない共有ハンドラ（{@code getInventoryForInputOutput()}）である。
 * その戻り口で、面付きの問い合わせ（context が {@code Direction}）だけを対象に、
 * 対象外の面のときはその面向けにフィルタ一覧を組み直したハンドラへ差し替える。
 * 面なしの問い合わせ（context が null）は共有ハンドラのままにする。
 * コントローラ側の露出は別クラスなのでここには掛からず、コントローラ経由は影響を受けない。
 */
@Mixin(StorageBlockEntity.class)
public class StorageExternalHandlerMixin implements MixinState.StorageExternalHandlerMarker {


    @Inject(method = "getCapability(Lnet/fabricmc/fabric/api/lookup/v1/block/BlockApiLookup;"
            + "Ljava/lang/Object;)Lnet/p3pp3rf1y/porting_lib/base/util/LazyOptional;",
            at = @At("RETURN"), cancellable = true, remap = false)
    private void sophisticatedextras$faceFilteredHandler(BlockApiLookup lookup, Object context,
                                              CallbackInfoReturnable cir) {
        if (lookup != ItemStorage.SIDED || !(context instanceof Direction direction)) {
            return;
        }
        if (!Services.PLATFORM.isFilterFacesEnabled()) {
            return;
        }
        StorageBlockEntity blockEntity = (StorageBlockEntity) (Object) this;
        Object custom = FilterFaceAccess.createExternalHandlerIfNeeded(
                blockEntity.getStorageWrapper(), direction);
        if (custom != null) {
            cir.setReturnValue(LazyOptional.ofObject(custom));
        }
    }
}
