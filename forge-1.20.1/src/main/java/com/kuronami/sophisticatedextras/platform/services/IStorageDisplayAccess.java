package com.kuronami.sophisticatedextras.platform.services;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Sophisticated Storage の前面表示（Item Display）へ触るための、ローダーごとの実装を差し込む境界。
 *
 * <p>公式（NeoForge）と非公式 Fabric 移植では表示設定の API が少し違う（Z オフセットの有無、
 * 未選択スロットを外した時の挙動）。その差は実装側で吸収し、共通コードはここだけを見る。
 */
public interface IStorageDisplayAccess {

    /** 自動表示の対象になるブロックか。チェスト・樽・シュルカーボックスで、Limited Barrel は除く。 */
    boolean isSupported(BlockEntity blockEntity);

    /**
     * 箱の中身を識別する UUID。中身が空の箱で呼ぶとホスト側が UUID を新規生成して保存するため、
     * 呼び出し側は中身がある時だけ使うこと。
     */
    Optional<UUID> contentsId(BlockEntity blockEntity);

    /** インベントリのスロット数。 */
    int slotCount(BlockEntity blockEntity);

    /** 指定スロットの中身。読み取り専用に扱う。 */
    ItemStack stackInSlot(BlockEntity blockEntity, int slot);

    /** 現在前面表示に選ばれているスロット番号（コピー）。 */
    List<Integer> displaySlots(BlockEntity blockEntity);

    /** 前面表示へスロットを追加する。ホストの上限を超える時は何も起きない。 */
    void selectSlot(BlockEntity blockEntity, int slot);

    /** 前面表示からスロットを外す。選ばれていないスロットを渡しても安全にする。 */
    void unselectSlot(BlockEntity blockEntity, int slot);
}
