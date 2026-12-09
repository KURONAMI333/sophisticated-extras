package com.kuronami.sophisticatedextras.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.p3pp3rf1y.sophisticatedcore.client.gui.controls.WidgetBase;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Dimension;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Position;

import java.util.function.Supplier;

/**
 * 表示するたびに値を作り直すラベル。本体の {@code Label} は文言が final で固定されるため、
 * 値が変わる表示はこちらで描く。
 */
public class DynamicTextWidget extends WidgetBase {

    private final Supplier<Component> textSupplier;
    private final int color;
    private int centerWidth;

    /** 幅 {@code width} の枠の中央に文字を置く。 */
    public static DynamicTextWidget centered(Position position, int width, Supplier<Component> textSupplier) {
        DynamicTextWidget widget = new DynamicTextWidget(position, textSupplier);
        widget.centerWidth = width;
        widget.updateDimensions(width, 9);
        return widget;
    }

    public DynamicTextWidget(Position position, Supplier<Component> textSupplier) {
        // バニラの画面の見出しと同じ色。本体のタブも明るい灰色の地なので白では読めない。
        this(position, textSupplier, 0xFF404040);
    }

    public DynamicTextWidget(Position position, Supplier<Component> textSupplier, int color) {
        super(position, new Dimension(48, 9));
        this.textSupplier = textSupplier;
        this.color = color;
        if (font != null) {
            updateDimensions(Math.max(9, font.width(textSupplier.get())), 9);
        }
    }

    @Override
    protected void extractBg(GuiGraphicsExtractor graphics, net.minecraft.client.Minecraft minecraft, int mouseX, int mouseY) {
    }

    @Override
    protected void extractWidget(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        Component text = textSupplier.get();
        int drawX = centerWidth > 0 ? x + (centerWidth - font.width(text)) / 2 : x;
        graphics.text(font, text, drawX, y, color, false);
    }
}
