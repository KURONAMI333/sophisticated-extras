package com.kuronami.sophisticatedextras.mixin;

import com.kuronami.sophisticatedextras.platform.Services;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * NeoForge 版と同じ自動合体の停止。Fabric 移植版の private {@code getStateForPlacement(...)} は
 * 引数が7つで、NeoForge 版にある梱包済みダブルチェストかどうかの引数が無い（その判定は公開側の
 * メソッドで行う）。{@code candidatePartnerFacing(...)} の呼び出し順は同じで、ordinal 0 が
 * スニーク側、ordinal 1 と 2 がスニークしていない側である。
 */
@Mixin(ChestBlock.class)
public abstract class ChestAutoMergeMixin {

    @Shadow
    protected abstract Direction candidatePartnerFacing(BlockPlaceContext context, Direction direction,
                                                      int mainColor, int accentColor, WoodType woodType,
                                                      boolean itemHasNoUpgrades);

    @Redirect(method = "getStateForPlacement(Lnet/minecraft/world/item/context/BlockPlaceContext;"
            + "Lnet/minecraft/core/Direction;Lnet/minecraft/world/level/material/FluidState;"
            + "IILnet/minecraft/world/level/block/state/properties/WoodType;Z)"
            + "Lnet/minecraft/world/level/block/state/BlockState;",
            at = @At(value = "INVOKE", target = "Lnet/p3pp3rf1y/sophisticatedstorage/block/ChestBlock;candidatePartnerFacing(Lnet/minecraft/world/item/context/BlockPlaceContext;Lnet/minecraft/core/Direction;IILnet/minecraft/world/level/block/state/properties/WoodType;Z)Lnet/minecraft/core/Direction;", ordinal = 1))
    private Direction sophisticatedextras$skipAutoMergeClockwise(ChestBlock self, BlockPlaceContext context,
                                                      Direction direction, int mainColor, int accentColor,
                                                      WoodType woodType, boolean itemHasNoUpgrades) {
        if (!Services.PLATFORM.isChestAutoMerge()) {
            return null;
        }
        return candidatePartnerFacing(context, direction, mainColor, accentColor, woodType, itemHasNoUpgrades);
    }

    @Redirect(method = "getStateForPlacement(Lnet/minecraft/world/item/context/BlockPlaceContext;"
            + "Lnet/minecraft/core/Direction;Lnet/minecraft/world/level/material/FluidState;"
            + "IILnet/minecraft/world/level/block/state/properties/WoodType;Z)"
            + "Lnet/minecraft/world/level/block/state/BlockState;",
            at = @At(value = "INVOKE", target = "Lnet/p3pp3rf1y/sophisticatedstorage/block/ChestBlock;candidatePartnerFacing(Lnet/minecraft/world/item/context/BlockPlaceContext;Lnet/minecraft/core/Direction;IILnet/minecraft/world/level/block/state/properties/WoodType;Z)Lnet/minecraft/core/Direction;", ordinal = 2))
    private Direction sophisticatedextras$skipAutoMergeCounterClockWise(ChestBlock self, BlockPlaceContext context,
                                                             Direction direction, int mainColor, int accentColor,
                                                             WoodType woodType, boolean itemHasNoUpgrades) {
        if (!Services.PLATFORM.isChestAutoMerge()) {
            return null;
        }
        return candidatePartnerFacing(context, direction, mainColor, accentColor, woodType, itemHasNoUpgrades);
    }
}
