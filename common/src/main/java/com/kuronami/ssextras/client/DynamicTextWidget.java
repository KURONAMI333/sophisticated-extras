package com.kuronami.ssextras.client;

import net.minecraft.client.gui.GuiGraphics;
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

    public DynamicTextWidget(Position position, Supplier<Component> textSupplier) {
        this(position, textSupplier, 0xFFFFFF);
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
    protected void renderBg(GuiGraphics graphics, net.minecraft.client.Minecraft minecraft, int mouseX, int mouseY) {
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.drawString(font, textSupplier.get(), x, y, color, false);
    }
}
