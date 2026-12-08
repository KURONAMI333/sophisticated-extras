package com.kuronami.ssextras.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.p3pp3rf1y.sophisticatedcore.client.gui.controls.Button;
import net.p3pp3rf1y.sophisticatedcore.client.gui.controls.ButtonDefinitions;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Position;

import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/**
 * 面のトグル1つ。背景は本体ボタンと同じ {@code TRANSPARENT} 定義を使い、面の短いラベルを
 * 選ばれているかどうかで色を変えて描く。ラベルはツールチップにも入る。
 */
public class FaceToggleWidget extends Button {

    private final String letter;
    private final Supplier<Boolean> selected;

    public FaceToggleWidget(Position position, String letter, Supplier<Boolean> selected,
                            IntConsumer onClick, Component tooltip) {
        super(position, ButtonDefinitions.TRANSPARENT, onClick);
        this.letter = letter;
        this.selected = selected;
        setTooltip(List.of(tooltip));
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int color = selected.get() ? 0xFFFFFF : 0x909090;
        int xPos = x + (getWidth() - font.width(letter)) / 2;
        int yPos = y + (getHeight() - font.lineHeight) / 2;
        graphics.drawString(font, letter, xPos, yPos, color, false);
    }
}
