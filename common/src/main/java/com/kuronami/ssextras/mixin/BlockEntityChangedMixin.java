package com.kuronami.ssextras.mixin;

import com.kuronami.ssextras.MixinState;
import com.kuronami.ssextras.autodisplay.AutoDisplayFeature;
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
public class BlockEntityChangedMixin {

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void ssextras$markApplied(CallbackInfo ci) {
        MixinState.blockEntityChangedApplied = true;
    }

    @Inject(method = "setChanged", at = @At("HEAD"))
    private void ssextras$queueAutoDisplayUpdate(CallbackInfo ci) {
        AutoDisplayFeature.onBlockEntityChanged((BlockEntity) (Object) this);
    }
}
