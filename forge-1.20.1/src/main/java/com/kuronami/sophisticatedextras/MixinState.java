package com.kuronami.sophisticatedextras;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.p3pp3rf1y.sophisticatedcore.common.gui.SettingsContainerMenu;
import net.p3pp3rf1y.sophisticatedcore.settings.itemdisplay.ItemDisplaySettingsContainer;
import net.p3pp3rf1y.sophisticatedcore.upgrades.filter.FilterUpgradeContainer;
import net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeContainer;
import net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;

/**
 * Mixin が対象クラスへ適用されたかを調べる。
 *
 * <p>本体の版が上がって対象・メソッド名・ordinal がずれると、その Mixin は丸ごと適用されず
 * （設定は {@code required: false}、各注入は {@code defaultRequire: 1}）、ゲームは起動したまま
 * その機能だけが止まる。各 Mixin は下の目印のインターフェースを対象クラスに付けるので、
 * 対象クラスが目印を持っていれば適用済み。static 初期化の有無やローダーに左右されない。
 */
public final class MixinState {

    /** {@code BlockEntityChangedMixin} の目印。 */
    public interface BlockEntityChangedMarker {
    }

    /** {@code MagnetRadiusMixin} の目印。 */
    public interface MagnetRadiusMarker {
    }

    /** {@code MagnetContainerPacketMixin} の目印。 */
    public interface MagnetPacketMarker {
    }

    /** {@code FilterContainerPacketMixin} の目印。 */
    public interface FilterPacketMarker {
    }

    /** {@code StorageExternalHandlerMixin} の目印。 */
    public interface StorageExternalHandlerMarker {
    }

    /** {@code ItemDisplaySettingsContainerMixin} の目印。 */
    public interface ItemDisplayPacketMarker {
    }

    /** {@code SettingsContainerMenuMixin} の目印。 */
    public interface SettingsMenuSyncMarker {
    }

    /**
     * {@code SettingsContainerMenu} が持つ自動ラベル表示の同期状態。mixin パッケージ配下に置くと
     * Mixin が直接参照を禁じるため、目印と同じくここに置く。
     */
    public interface AutoDisplaySyncState {

        boolean sophisticatedextras$isAutoDisplayDisabled();

        void sophisticatedextras$setAutoDisplayDisabled(boolean disabled);
    }

    private MixinState() {
    }

    public static boolean blockEntityChangedApplied() {
        return BlockEntityChangedMarker.class.isAssignableFrom(BlockEntity.class);
    }

    public static boolean magnetRadiusApplied() {
        return MagnetRadiusMarker.class.isAssignableFrom(MagnetUpgradeWrapper.class);
    }

    public static boolean magnetPacketApplied() {
        return MagnetPacketMarker.class.isAssignableFrom(MagnetUpgradeContainer.class);
    }

    public static boolean filterPacketApplied() {
        return FilterPacketMarker.class.isAssignableFrom(FilterUpgradeContainer.class);
    }

    public static boolean storageExternalHandlerApplied() {
        return StorageExternalHandlerMarker.class.isAssignableFrom(StorageBlockEntity.class);
    }

    public static boolean itemDisplayPacketApplied() {
        return ItemDisplayPacketMarker.class.isAssignableFrom(ItemDisplaySettingsContainer.class);
    }

    public static boolean settingsMenuSyncApplied() {
        return SettingsMenuSyncMarker.class.isAssignableFrom(SettingsContainerMenu.class);
    }
}
