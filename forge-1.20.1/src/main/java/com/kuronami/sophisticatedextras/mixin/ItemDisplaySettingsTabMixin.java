package com.kuronami.sophisticatedextras.mixin;

import com.kuronami.sophisticatedextras.Constants;
import com.kuronami.sophisticatedextras.MixinState;
import com.kuronami.sophisticatedextras.autodisplay.AutoDisplayFeature;
import com.kuronami.sophisticatedextras.platform.Services;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.p3pp3rf1y.sophisticatedcore.client.gui.SettingsScreen;
import net.p3pp3rf1y.sophisticatedcore.client.gui.controls.ButtonBase;
import net.p3pp3rf1y.sophisticatedcore.client.gui.controls.ButtonDefinitions;
import net.p3pp3rf1y.sophisticatedcore.client.gui.controls.ToggleButton;
import net.p3pp3rf1y.sophisticatedcore.client.gui.controls.WidgetBase;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Dimension;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Position;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.TextureBlitData;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.UV;
import net.p3pp3rf1y.sophisticatedcore.settings.SettingsTab;
import net.p3pp3rf1y.sophisticatedcore.settings.itemdisplay.ItemDisplaySettingsContainer;
import net.p3pp3rf1y.sophisticatedcore.settings.itemdisplay.ItemDisplaySettingsTab;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * 本体のラベル表示タブに、自動ラベル表示のオン・オフボタンを足す。本体のボタン列
 * （16x16）の右端の続きに並べる。
 */
@Mixin(ItemDisplaySettingsTab.class)
public abstract class ItemDisplaySettingsTabMixin extends SettingsTab<ItemDisplaySettingsContainer> {

    // x・y・children・addHideableChild は親クラス（WidgetBase・CompositeWidgetBase・Tab）の物で、
    // @Shadow では引けない。本体と同じ親を継いで直接使う。このコンストラクタは Mixin の適用時に捨てられる。
    private ItemDisplaySettingsTabMixin(ItemDisplaySettingsContainer container, Position position,
                                        SettingsScreen screen) {
        super(container, position, screen, Component.empty(), List.of(), List.of(), ignored -> null);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void sophisticatedextras$addAutoDisplayToggle(ItemDisplaySettingsContainer container,
                                                          Position position, SettingsScreen screen,
                                                          CallbackInfo ci) {
        if (!Services.PLATFORM.isAutoDisplayEnabled()) {
            return;
        }
        if (!(screen.getMenu().getStorageWrapper() instanceof StorageWrapper)) {
            return;
        }
        // サーバーへ届ける側と状態を同期する側の Mixin が入っていない時は出さない。
        if (!MixinState.itemDisplayPacketApplied() || !MixinState.settingsMenuSyncApplied()) {
            return;
        }
        if (Minecraft.getInstance().level == null) {
            return;
        }
        BlockEntity blockEntity = Minecraft.getInstance().level.getBlockEntity(screen.getMenu().getBlockPosition());
        if (!AutoDisplayFeature.isSupported(blockEntity)) {
            return;
        }

        int rowY = Integer.MIN_VALUE;
        int maxRight = Integer.MIN_VALUE;
        for (WidgetBase widget : sophisticatedextras$tabWidgets()) {
            if (widget instanceof ButtonBase && widget.getY() >= this.y + 20
                    && widget.getWidth() == 16 && widget.getHeight() == 16) {
                if (widget.getY() > rowY) {
                    rowY = widget.getY();
                    maxRight = widget.getX() + widget.getWidth();
                } else if (widget.getY() == rowY) {
                    maxRight = Math.max(maxRight, widget.getX() + widget.getWidth());
                }
            }
        }
        if (rowY == Integer.MIN_VALUE) {
            return;
        }

        @SuppressWarnings("removal")
        ResourceLocation texture = new ResourceLocation(Constants.MOD_ID, "textures/gui/auto_display_toggle.png");
        ToggleButton.StateData onState = new ToggleButton.StateData(
                new TextureBlitData(texture, new Position(0, 0), new Dimension(32, 16),
                        new UV(0, 0), Dimension.SQUARE_16),
                Component.translatable("gui.sophisticatedextras.item_display.auto_on"));
        ToggleButton.StateData offState = new ToggleButton.StateData(
                new TextureBlitData(texture, new Position(0, 0), new Dimension(32, 16),
                        new UV(16, 0), Dimension.SQUARE_16),
                Component.translatable("gui.sophisticatedextras.item_display.auto_off"));
        ToggleButton<Boolean> toggle = new ToggleButton<>(new Position(maxRight + 2, rowY),
                ButtonDefinitions.createToggleButtonDefinition(
                        ButtonDefinitions.getBooleanStateData(onState, offState)),
                button -> {
                    if (button != 0) {
                        return;
                    }
                    boolean nextDisabled = !(screen.getMenu() instanceof MixinState.AutoDisplaySyncState sync
                            && sync.sophisticatedextras$isAutoDisplayDisabled());
                    if (screen.getMenu() instanceof MixinState.AutoDisplaySyncState sync) {
                        sync.sophisticatedextras$setAutoDisplayDisabled(nextDisabled);
                    }
                    container.sendBooleanToServer(AutoDisplayFeature.AUTO_DISPLAY_DISABLED_TAG, nextDisabled);
                },
                () -> !(screen.getMenu() instanceof MixinState.AutoDisplaySyncState sync
                        && sync.sophisticatedextras$isAutoDisplayDisabled()));
        addHideableChild(toggle);
    }

    @SuppressWarnings("unchecked")
    private List<WidgetBase> sophisticatedextras$tabWidgets() {
        try {
            java.lang.reflect.Field field = net.p3pp3rf1y.sophisticatedcore.client.gui.SettingsTabBase.class
                    .getDeclaredField("hideableChildren");
            field.setAccessible(true);
            Object value = field.get(this);
            if (value instanceof List<?> list && !list.isEmpty()) {
                return (List<WidgetBase>) list;
            }
        } catch (ReflectiveOperationException e) {
            Constants.LOG.warn("Could not read hideableChildren on ItemDisplaySettingsTab", e);
        }
        return this.children;
    }
}
