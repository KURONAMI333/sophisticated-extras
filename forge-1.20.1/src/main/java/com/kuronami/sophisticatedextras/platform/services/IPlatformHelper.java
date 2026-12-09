package com.kuronami.sophisticatedextras.platform.services;

public interface IPlatformHelper {

    /**
     * Gets the name of the current platform
     *
     * @return The name of the current platform.
     */
    String getPlatformName();

    /**
     * Checks if a mod with the given id is loaded.
     *
     * @param modId The mod to check if it is loaded.
     * @return True if the mod is loaded, false otherwise.
     */
    boolean isModLoaded(String modId);

    /**
     * Check if the game is currently in a development environment.
     *
     * @return True if in a development environment, false otherwise.
     */
    boolean isDevelopmentEnvironment();

    /**
     * 前面表示の自動切り替えが有効か。config の既定は有効。
     *
     * @return 自動切り替えが有効なら true。
     */
    boolean isAutoDisplayEnabled();

    /**
     * マグネットの範囲をアップグレードごとに下げる機能が有効か。config の既定は有効。
     *
     * @return 有効なら true。
     */
    boolean isMagnetRangeEnabled();

    /**
     * フィルタ・アップグレードを面ごとに効かせる機能が有効か。config の既定は有効。
     *
     * @return 有効なら true。
     */
    boolean isFilterFacesEnabled();

    /**
     * チェストを置いたときに隣の単体チェストと自動で合体させるか。config の既定は有効。
     *
     * @return 自動で合体させるなら true。
     */
    boolean isChestAutoMerge();

    /**
     * コントローラを素手で右クリックして一覧画面を開く機能が有効か。config の既定は有効。
     *
     * @return 有効なら true。
     */
    boolean isControllerListEnabled();

    /**
     * Gets the name of the environment type as a string.
     *
     * @return The name of the environment type.
     */
    default String getEnvironmentName() {

        return isDevelopmentEnvironment() ? "development" : "production";
    }
}