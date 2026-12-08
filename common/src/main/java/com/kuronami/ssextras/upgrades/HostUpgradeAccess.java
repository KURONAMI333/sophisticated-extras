package com.kuronami.ssextras.upgrades;

import net.p3pp3rf1y.sophisticatedcore.api.IIOFilterUpgrade;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeWrapperBase;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;

/**
 * 本体のラッパーに対する、直接呼べない操作を反射でまとめる。保存先は
 * {@code upgradeSaveHandler} で、メソッド名自体は両ローダーのポートで共通している。
 */
public final class HostUpgradeAccess {

    private static final Method SAVE;
    private static final java.lang.reflect.Field STORAGE_WRAPPER;

    static {
        try {
            SAVE = UpgradeWrapperBase.class.getDeclaredMethod("save");
            SAVE.setAccessible(true);
            STORAGE_WRAPPER = UpgradeWrapperBase.class.getDeclaredField("storageWrapper");
            STORAGE_WRAPPER.setAccessible(true);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private HostUpgradeAccess() {
    }

    public static void save(Object wrapper) {
        try {
            SAVE.invoke(wrapper);
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new IllegalStateException("Could not save the upgrade stack", e);
        }
    }

    /**
     * 入出力フィルタを持つアップグレードの一覧。Fabric ポート側では
     * {@code UpgradeHandler} の親クラスがコンパイル時クラスパスに無いため反射で呼ぶ。
     */
    @SuppressWarnings("unchecked")
    public static List<IIOFilterUpgrade> ioFilterWrappers(IStorageWrapper storage) {
        try {
            Object handler = storage.getUpgradeHandler();
            Method method = handler.getClass().getMethod("getWrappersThatImplement", Class.class);
            return (List<IIOFilterUpgrade>) method.invoke(handler, IIOFilterUpgrade.class);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not list the IO filter upgrades", e);
        }
    }

    public static net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper storageWrapperOf(Object wrapper) {
        try {
            return (net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper) STORAGE_WRAPPER.get(wrapper);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Could not read the storage wrapper", e);
        }
    }
}
