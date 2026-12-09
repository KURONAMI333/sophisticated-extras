package com.kuronami.sophisticatedextras.mixin;

import com.kuronami.sophisticatedextras.MixinState;
import com.kuronami.sophisticatedextras.autodisplay.AutoDisplayFeature;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * インベントリの中身が変わるとホストは {@code setChanged()} を呼ぶ。すべてのブロック
 * エンティティが通るこの地点で対象の箱だけを拾い、tick 終わりにまとめて処理する。
 */
@Mixin(BlockEntity.class)
public class BlockEntityChangedMixin implements MixinState.BlockEntityChangedMarker {


    @Inject(method = "setChanged", at = @At("HEAD"))
    private void sophisticatedextras$queueAutoDisplayUpdate(CallbackInfo ci) {
        AutoDisplayFeature.onBlockEntityChanged((BlockEntity) (Object) this);
    }
}
