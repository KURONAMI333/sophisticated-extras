package com.kuronami.sophisticatedextras.gametest;

import net.minecraftforge.fml.common.Mod;

/**
 * GameTest を持つためだけの開発専用 mod。出荷 jar には入らない。
 *
 * <p>テストの登録は Forge の {@code ForgeGameTestHooks.registerGametests()} が
 * {@code ModFileScanData} から {@code @GameTestHolder} を拾って行うので、ここに登録の配線は無い。
 * {@code javafml} は modid に対応する {@code @Mod} クラスを1つ要求するためだけに存在する。
 *
 * <p>テスト ID の名前空間は {@code sophisticatedextras}（本体の modid）のまま。
 * {@code forge.enabledGameTestNamespaces} はこの名前空間で絞り込む。
 */
@Mod(SophisticatedExtrasGameTestMod.MOD_ID)
public class SophisticatedExtrasGameTestMod {

    public static final String MOD_ID = "sophisticatedextras_gametest";

    public SophisticatedExtrasGameTestMod() {
    }
}
