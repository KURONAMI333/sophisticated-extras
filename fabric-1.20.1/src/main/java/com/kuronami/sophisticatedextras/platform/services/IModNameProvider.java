package com.kuronami.sophisticatedextras.platform.services;

/**
 * mod id から表示名を引く境界。検索で {@code @} を付けた時の絞り込みに使う。
 */
public interface IModNameProvider {

    /** mod id に対する表示名。分からなければ null。 */
    String displayName(String modId);
}
