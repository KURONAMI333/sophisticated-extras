package com.kuronami.sophisticatedextras.controllerlist.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * 並べ替え用の小さいボタン。本体の 12x12 ボタン台座と icons.png の記号で組む。
 */
public class ControllerListSortButton extends AbstractWidget {

    public static final Identifier CONTROLS =
            Identifier.fromNamespaceAndPath("sophisticatedcore", "textures/gui/gui_controls.png");
    public static final Identifier ICONS =
            Identifier.fromNamespaceAndPath("sophisticatedcore", "textures/gui/icons.png");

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
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        boolean hovered = isMouseOver(mouseX, mouseY);
        graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, CONTROLS, getX(), getY(),
                hovered ? HOVERED_BACKGROUND_U : BACKGROUND_U, BACKGROUND_V, SIZE, SIZE, 256, 256);
        graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, ICONS, getX(), getY(),
                glyphColumn * SIZE, 144 + glyphRow * SIZE, SIZE, SIZE, 256, 256);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!active || !visible) {
            return false;
        }
        if (isValidClickButton(event.buttonInfo()) && isMouseOver(event.x(), event.y())) {
            onPress.run();
            return true;
        }
        return false;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narration) {
    }
}
