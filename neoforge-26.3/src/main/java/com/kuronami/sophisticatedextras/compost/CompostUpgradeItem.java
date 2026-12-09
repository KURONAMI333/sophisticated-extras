package com.kuronami.sophisticatedextras.compost;

import net.minecraft.resources.Identifier;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeCountLimitConfig;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeGroup;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeItemBase;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeType;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageWrapper;

import java.util.List;

public class CompostUpgradeItem extends UpgradeItemBase<CompostUpgradeWrapper> {

    public static final UpgradeType<CompostUpgradeWrapper> TYPE = new UpgradeType<>(CompostUpgradeWrapper::new);

    private static final int FILTER_SLOTS = 9;

    /**
     * 本体の単体アップグレード（マグネット・フィルタ等）はグループの上限を
     * 本体の共有設定（既定では無制限）に任せている。コンポストだけグループなし
     * {@code NONE} を共有すると上限の数え方が他のアップグレードと混ざるため、
     * 本体の {@code StackUpgradeItem} と同じ形で専用グループを持つ。
     */
    public static final UpgradeGroup UPGRADE_GROUP =
            new UpgradeGroup("compost", "upgrade_group.sophisticatedextras.compost");

    private static final IUpgradeCountLimitConfig LIMITS = new IUpgradeCountLimitConfig() {
        @Override
        public int getMaxUpgradesPerStorage(String storageType, Identifier upgradeId) {
            // この種別自体は1箱に1つまで（グループ上限と合わせて二重に数える）。
            return 1;
        }

        @Override
        public int getMaxUpgradesInGroupPerStorage(String storageType, UpgradeGroup group) {
            return group != null && UPGRADE_GROUP.name().equals(group.name())
                    ? 1 : Integer.MAX_VALUE;
        }
    };

    public CompostUpgradeItem(net.minecraft.world.item.Item.Properties properties) {
        super(LIMITS, properties);
    }

    /**
     * このアドオンの対象は Sophisticated Storage の箱だけなので、リュック等の
     * {@code IStorageWrapper} には入れられないようにする。
     *
     * <p>Fabric 移植版の {@code IUpgradeItem} にはこのメソッドが無い（javap で確認済み）ため
     * {@code @Override} は付けない。NeoForge ではインターフェースの既定メソッドを上書きし、
     * Fabric では通常のメソッドとして残る（向こう側の守りはラッパー側の型チェック）。
     */
    public boolean isCompatibleWith(IStorageWrapper storageWrapper) {
        return storageWrapper instanceof StorageWrapper;
    }

    @Override
    public UpgradeType<CompostUpgradeWrapper> getType() {
        return TYPE;
    }

    @Override
    public List<UpgradeConflictDefinition> getUpgradeConflicts() {
        return List.of();
    }

    @Override
    public UpgradeGroup getUpgradeGroup() {
        return UPGRADE_GROUP;
    }

    public int getFilterSlotCount() {
        return FILTER_SLOTS;
    }
}
