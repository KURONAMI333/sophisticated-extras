package com.kuronami.ssextras.mixin;

import com.kuronami.ssextras.MixinState;
import com.kuronami.ssextras.filterfaces.FilterFaceAccess;
import com.kuronami.ssextras.platform.Services;
import net.minecraft.core.Direction;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 箱の面ごとの外部ハンドラ。本体の {@code getExternalItemHandler(Direction)} は面を受け取るが
 * 戻り値は全面で共有され（面は null チェックにしか使われない）、フィルタも全面共通である。
 * 対象外の面のときだけ、その面向けにフィルタ一覧を組み直したハンドラへ差し替える。
 * コントローラ側の同名メソッドは別クラスなのでここには掛からず、コントローラ経由は影響を受けない。
 * 戻り値の型はローダーで違う（NeoForge は IItemHandler、Fabric は SlottedStackStorage）ため、
 * 生の {@code CallbackInfoReturnable} で受けて差し替えるハンドラ自体は両対応の型で作る。
 */
@Mixin(StorageBlockEntity.class)
public class StorageExternalHandlerMixin {

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void ssextras$markApplied(CallbackInfo ci) {
        MixinState.storageExternalHandlerApplied = true;
    }

    @Inject(method = "getExternalItemHandler", at = @At("RETURN"), cancellable = true)
    private void ssextras$faceFilteredHandler(Direction direction, CallbackInfoReturnable cir) {
        if (direction == null || !Services.PLATFORM.isFilterFacesEnabled()) {
            return;
        }
        StorageBlockEntity blockEntity = (StorageBlockEntity) (Object) this;
        Object custom = FilterFaceAccess.createExternalHandlerIfNeeded(
                blockEntity.getStorageWrapper(), direction);
        if (custom != null) {
            cir.setReturnValue(custom);
        }
    }
}
