package com.kuronami.sophisticatedextras.gametest;

import java.util.function.Consumer;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInstance;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * 26.x の GameTest は「アノテーションの付いた static メソッド」ではなく、レジストリに載る
 * {@link GameTestInstance} が単位になった。ここではテスト本体を
 * {@code Consumer<GameTestHelper>} として受け取る薄い実装だけを置き、
 * 1.21.1 セルのテスト本体（static メソッド）をそのまま流用できるようにする。
 *
 * <p>{@link #codec()} は {@code BuiltInRegistries.TEST_INSTANCE_TYPE} に登録していない
 * {@code MapCodec.unit} なので、このインスタンスは直列化できない。この型が載った状態で
 * クライアントが join すると configuration フェーズが直列化に失敗して完了しないため、
 * この source set は開発専用で {@code runGameTestServer} にしか載らない。
 * 出荷 jar へ入れてはならない（{@code verifyNoTestScaffoldingInJar} が機械的に止める）。
 */
public class SophisticatedExtrasTestInstance extends GameTestInstance {

    private final String name;
    private final Consumer<GameTestHelper> body;

    public SophisticatedExtrasTestInstance(String name,
                              TestData<Holder<TestEnvironmentDefinition<?>>> info,
                              Consumer<GameTestHelper> body) {
        super(info);
        this.name = name;
        this.body = body;
    }

    @Override
    public void run(GameTestHelper helper) {
        this.body.accept(helper);
    }

    @Override
    public MapCodec<? extends GameTestInstance> codec() {
        return MapCodec.unit(this);
    }

    @Override
    protected MutableComponent typeDescription() {
        return Component.literal("sophisticatedextras test: " + this.name);
    }
}
