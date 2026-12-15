package com.kuronami.sophisticatedextras.mixin;

import com.kuronami.sophisticatedextras.MixinState;
import com.kuronami.sophisticatedextras.autodisplay.AutoDisplayFeature;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * サーバーから届く自動ラベル表示の状態を受け取り、設定画面のメニューへ渡す。
 */
@Mixin(AbstractContainerMenu.class)
public class AbstractContainerMenuMixin {


    @Inject(method = "setData", at = @At("HEAD"), cancellable = true)
    private void sophisticatedextras$applyAutoDisplayData(int id, int data, CallbackInfo ci) {
        if (id == AutoDisplayFeature.SYNC_DATA_ID && (Object) this instanceof MixinState.AutoDisplaySyncState sync) {
            sync.sophisticatedextras$setAutoDisplayDisabled(data != 0);
            ci.cancel();
        }
    }
}
