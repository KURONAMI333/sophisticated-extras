package com.kuronami.sophisticatedextras.client;

import com.kuronami.sophisticatedextras.Constants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.p3pp3rf1y.sophisticatedcore.client.gui.controls.WidgetBase;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Dimension;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Position;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * 箱の展開図の形に並べた6マス。押したマスの面が選ばれる（もう一度押すと外れる）。
 *
 * <pre>
 *    [上]
 * [西][北][東][南]
 *    [下]
 * </pre>
 *
 * 見た目は {@code sophisticatedextras:textures/gui/face_net.png}（5x5 のマスを off / on / hover の順に横へ3つ）で、
 * リソースパックで差し替えられる。
 */
public class FaceNetWidget extends WidgetBase {

    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/gui/face_net.png");
    private static final int CELL = 5;
    private static final int PITCH = 6;
    private static final Map<Direction, int[]> LAYOUT = new EnumMap<>(Direction.class);

    static {
        LAYOUT.put(Direction.UP, new int[]{1, 0});
        LAYOUT.put(Direction.WEST, new int[]{0, 1});
        LAYOUT.put(Direction.NORTH, new int[]{1, 1});
        LAYOUT.put(Direction.EAST, new int[]{2, 1});
        LAYOUT.put(Direction.SOUTH, new int[]{3, 1});
        LAYOUT.put(Direction.DOWN, new int[]{1, 2});
    }

    private final Predicate<Direction> selected;
    private final Consumer<Direction> onToggle;

    public FaceNetWidget(Position position, Predicate<Direction> selected, Consumer<Direction> onToggle) {
        super(position, new Dimension(4 * PITCH - 1, 3 * PITCH - 1));
        this.selected = selected;
        this.onToggle = onToggle;
    }

    private Direction faceAt(double mouseX, double mouseY) {
        for (Map.Entry<Direction, int[]> e : LAYOUT.entrySet()) {
            int cx = x + e.getValue()[0] * PITCH;
            int cy = y + e.getValue()[1] * PITCH;
            if (mouseX >= cx && mouseX < cx + CELL && mouseY >= cy && mouseY < cy + CELL) {
                return e.getKey();
            }
        }
        return null;
    }

    @Override
    protected void extractBg(GuiGraphicsExtractor graphics, Minecraft minecraft, int mouseX, int mouseY) {
    }

    @Override
    protected void extractWidget(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        Direction hovered = isMouseOver(mouseX, mouseY) ? faceAt(mouseX, mouseY) : null;
        for (Map.Entry<Direction, int[]> e : LAYOUT.entrySet()) {
            Direction face = e.getKey();
            int state = selected.test(face) ? 1 : face == hovered ? 2 : 0;
            graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, TEXTURE, x + e.getValue()[0] * PITCH, y + e.getValue()[1] * PITCH,
                    state * CELL, 0, CELL, CELL, 15, 5);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        if (event.button() != 0 || !isMouseOver(mouseX, mouseY)) {
            return false;
        }
        Direction face = faceAt(mouseX, mouseY);
        if (face == null) {
            return false;
        }
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        onToggle.accept(face);
        return true;
    }

    @Override
    public void extractTooltip(Screen screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractTooltip(screen, graphics, mouseX, mouseY);
        if (!visible || !isMouseOver(mouseX, mouseY)) {
            return;
        }
        Direction face = faceAt(mouseX, mouseY);
        if (face != null) {
            graphics.setTooltipForNextFrame(Component.translatable("gui.sophisticatedextras.filter.face." + face.getSerializedName()),
                    mouseX, mouseY);
        }
    }
}
