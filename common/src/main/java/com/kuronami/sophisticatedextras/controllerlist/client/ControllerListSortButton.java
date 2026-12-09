package com.kuronami.sophisticatedextras.controllerlist.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * 並べ替え用の小さいボタン。本体の部品（ボタン台座と icons.png の記号）だけで組む。
 */
public class ControllerListSortButton extends AbstractWidget {

    public static final ResourceLocation CONTROLS =
            ResourceLocation.fromNamespaceAndPath("sophisticatedcore", "textures/gui/gui_controls.png");
    public static final ResourceLocation ICONS =
            ResourceLocation.fromNamespaceAndPath("sophisticatedcore", "textures/gui/icons.png");

    private final Runnable onPress;
    private int glyphColumn;
    private int glyphRow;

    public ControllerListSortButton(int x, int y, Runnable onPress) {
        super(x, y, 10, 10, Component.empty());
        this.onPress = onPress;
    }

    public void setGlyph(int column, int row) {
        this.glyphColumn = column;
        this.glyphRow = row;
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // 本体の 10x10 ボタン台座 (30,19) と、icons.png 左下の 8px 記号。
        graphics.blit(CONTROLS, getX(), getY(), 30, 19, 10, 10, 256, 256);
        int glyphU = glyphColumn * 12 + 2;
        int glyphV = 146 + glyphRow * 12;
        graphics.blit(ICONS, getX() + 1, getY() + 1, glyphU, glyphV, 8, 8, 256, 256);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!active || !visible) {
            return false;
        }
        boolean hovered = mouseX >= getX() && mouseX < getX() + getWidth() && mouseY >= getY() && mouseY < getY() + getHeight();
        if (isValidClickButton(button) && hovered) {
            onPress.run();
            return true;
        }
        return false;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narration) {
    }
}
