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
 * チェストを置くときの自動合体を止める。
 *
 * <p>本体の private {@code getStateForPlacement(...)} は {@code candidatePartnerFacing(...)}
 * を3回呼ぶ。ordinal 0 はスニークしてクリックした面の反対側を探す分岐で、ordinal 1 と 2 は
 * スニークしていない側の時計回り・反時計回りの自動合体である。ここでは ordinal 1 と 2 だけを
 * 差し替え、スニーク側の呼び出しは本体のままにする。梱包済みダブルチェストのアイテムの経路は
 * 本体の分岐でこの2つの呼び出しに入らないため触らない。
 */
@Mixin(ChestBlock.class)
public abstract class ChestAutoMergeMixin {

    @Shadow
    protected abstract Direction candidatePartnerFacing(BlockPlaceContext context, Direction direction,
                                                      int mainColor, int accentColor, WoodType woodType,
                                                      boolean itemHasNoUpgrades);

    @Redirect(method = "getStateForPlacement(Lnet/minecraft/world/item/context/BlockPlaceContext;"
            + "Lnet/minecraft/core/Direction;Lnet/minecraft/world/level/material/FluidState;"
            + "IILnet/minecraft/world/level/block/state/properties/WoodType;ZZ)"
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
            + "IILnet/minecraft/world/level/block/state/properties/WoodType;ZZ)"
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
