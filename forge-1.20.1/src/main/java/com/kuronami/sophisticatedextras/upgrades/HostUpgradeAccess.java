package com.kuronami.sophisticatedextras.upgrades;

import com.kuronami.sophisticatedextras.Constants;
import net.p3pp3rf1y.sophisticatedcore.api.IIOFilterUpgrade;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeWrapperBase;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;

/**
 * 本体のラッパーに対する、直接呼べない操作を反射でまとめる。保存先は
 * {@code upgradeSaveHandler} で、メソッド名自体は両ローダーのポートで共通している。
 *
 * <p>本体の版が上がって名前がずれても起動で落ちないよう、初期化の失敗は握って
 * {@link #AVAILABLE} を落とし、各入口で何もしない（その機能だけが止まる）。
 */
public final class HostUpgradeAccess {

    private static final Method SAVE;
    private static final java.lang.reflect.Field STORAGE_WRAPPER;

    /** 反射で引いた入口が揃っているか。揃っていない時は関連機能を止める。 */
    public static final boolean AVAILABLE;

    static {
        Method save = null;
        java.lang.reflect.Field storageWrapper = null;
        try {
            save = UpgradeWrapperBase.class.getDeclaredMethod("save");
            save.setAccessible(true);
            storageWrapper = UpgradeWrapperBase.class.getDeclaredField("storageWrapper");
            storageWrapper.setAccessible(true);
        } catch (ReflectiveOperationException e) {
            Constants.LOG.warn("Sophisticated Core upgrade access is unavailable; related features are disabled", e);
        }
        SAVE = save;
        STORAGE_WRAPPER = storageWrapper;
        AVAILABLE = save != null && storageWrapper != null;
    }

    private HostUpgradeAccess() {
    }

    public static void save(Object wrapper) {
        if (!AVAILABLE) {
            return;
        }
        try {
            SAVE.invoke(wrapper);
        } catch (IllegalAccessException | InvocationTargetException e) {
            Constants.LOG.warn("Could not save the upgrade stack", e);
        }
    }

    /**
     * 入出力フィルタを持つアップグレードの一覧。Fabric ポート側では
     * {@code UpgradeHandler} の親クラスがコンパイル時クラスパスに無いため反射で呼ぶ。
     */
    @SuppressWarnings("unchecked")
    public static List<IIOFilterUpgrade> ioFilterWrappers(IStorageWrapper storage) {
        if (!AVAILABLE) {
            return List.of();
        }
        try {
            Object handler = storage.getUpgradeHandler();
            Method method = handler.getClass().getMethod("getWrappersThatImplement", Class.class);
            return (List<IIOFilterUpgrade>) method.invoke(handler, IIOFilterUpgrade.class);
        } catch (ReflectiveOperationException e) {
            Constants.LOG.warn("Could not list the IO filter upgrades", e);
            return List.of();
        }
    }

    public static net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper storageWrapperOf(Object wrapper) {
        if (!AVAILABLE) {
            return null;
        }
        try {
            return (net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper) STORAGE_WRAPPER.get(wrapper);
        } catch (IllegalAccessException e) {
            Constants.LOG.warn("Could not read the storage wrapper", e);
            return null;
        }
    }
}
