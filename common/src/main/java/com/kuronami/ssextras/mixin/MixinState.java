package com.kuronami.ssextras.mixin;

/**
 * Mixin が対象クラスへ適用されたかの印。
 *
 * <p>本体の版が上がって対象・メソッド名・ordinal がずれると、Mixin は適用されずに
 * その機能だけが止まる（設定は {@code required: false} / {@code defaultRequire: 0}）。
 * 各 Mixin は対象クラスの初期化時にここへ印を付け、機能側は印が無い時に
 * 前提の無い UI や処理を出さない。
 */
public final class MixinState {

    public static volatile boolean blockEntityChangedApplied;
    public static volatile boolean magnetRadiusApplied;
    public static volatile boolean magnetPacketApplied;
    public static volatile boolean filterPacketApplied;
    public static volatile boolean storageExternalHandlerApplied;

    private MixinState() {
    }
}
