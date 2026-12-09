package com.kuronami.sophisticatedextras.controllerlist.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * 並べ替え用の小さいボタン。本体の部品（ボタン台座と icons.png の記号）だけで組む。
 */
public class ControllerListSortButton extends AbstractWidget {

    public static final Identifier CONTROLS =
            Identifier.fromNamespaceAndPath("sophisticatedcore", "textures/gui/gui_controls.png");
    public static final Identifier ICONS =
            Identifier.fromNamespaceAndPath("sophisticatedcore", "textures/gui/icons.png");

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
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // 本体の 10x10 ボタン台座 (30,19) と、icons.png 左下の 8px 記号。
        graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, CONTROLS, getX(), getY(), 30, 19, 10, 10, 256, 256);
        int glyphU = glyphColumn * 12 + 2;
        int glyphV = 146 + glyphRow * 12;
        graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, ICONS, getX() + 1, getY() + 1, glyphU, glyphV, 8, 8, 256, 256);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!active || !visible) {
            return false;
        }
        double mouseX = event.x();
        double mouseY = event.y();
        boolean hovered = mouseX >= getX() && mouseX < getX() + getWidth() && mouseY >= getY() && mouseY < getY() + getHeight();
        if (isValidClickButton(event.buttonInfo()) && hovered) {
            onPress.run();
            return true;
        }
        return false;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narration) {
    }
}
