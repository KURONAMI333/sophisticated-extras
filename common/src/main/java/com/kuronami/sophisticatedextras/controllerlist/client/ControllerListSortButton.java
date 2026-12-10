package com.kuronami.sophisticatedextras.controllerlist.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * 並べ替え用の小さいボタン。本体の 12x12 ボタン台座と icons.png の記号で組む。
 */
public class ControllerListSortButton extends AbstractWidget {

    public static final ResourceLocation CONTROLS =
            ResourceLocation.fromNamespaceAndPath("sophisticatedcore", "textures/gui/gui_controls.png");
    public static final ResourceLocation ICONS =
            ResourceLocation.fromNamespaceAndPath("sophisticatedcore", "textures/gui/icons.png");

    private static final int SIZE = 12;
    private static final int BACKGROUND_U = 29;
    private static final int HOVERED_BACKGROUND_U = 41;
    private static final int BACKGROUND_V = 18;

    private final Runnable onPress;
    private int glyphColumn;
    private int glyphRow;

    public ControllerListSortButton(int x, int y, Runnable onPress) {
        super(x, y, SIZE, SIZE, Component.empty());
        this.onPress = onPress;
    }

    public void setGlyph(int column, int row) {
        this.glyphColumn = column;
        this.glyphRow = row;
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        boolean hovered = mouseX >= getX() && mouseX < getX() + getWidth()
                && mouseY >= getY() && mouseY < getY() + getHeight();
        graphics.blit(CONTROLS, getX(), getY(), hovered ? HOVERED_BACKGROUND_U : BACKGROUND_U, BACKGROUND_V,
                SIZE, SIZE, 256, 256);
        graphics.blit(ICONS, getX(), getY(), glyphColumn * SIZE, 144 + glyphRow * SIZE, SIZE, SIZE, 256, 256);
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
