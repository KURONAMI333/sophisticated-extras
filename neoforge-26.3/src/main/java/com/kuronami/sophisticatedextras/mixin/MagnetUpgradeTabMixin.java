package com.kuronami.sophisticatedextras.mixin;

import com.kuronami.sophisticatedextras.MixinState;
import com.kuronami.sophisticatedextras.client.DynamicTextWidget;
import com.kuronami.sophisticatedextras.magnetrange.MagnetRangeAccess;
import com.kuronami.sophisticatedextras.platform.Services;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase;
import net.p3pp3rf1y.sophisticatedcore.client.gui.UpgradeSettingsTab;
import net.p3pp3rf1y.sophisticatedcore.client.gui.controls.Button;
import net.p3pp3rf1y.sophisticatedcore.client.gui.controls.ButtonDefinitions;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Position;
import net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeContainer;
import net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * 本体のマグネットタブに範囲の −/+ と現在値を足す。本体のトグル2つ
 * （{@code x+3} と {@code x+21}、どちらも {@code y+24}）の右に並べる。
 * フィルタのスロットは {@code y+44} から始まるのでそちらとは重ならない。
 * ボタンは本体の {@code ButtonDefinitions.REMOVE_TAG}（−）/ {@code ADD_TAG}（+）を使う。
 */
@Mixin(MagnetUpgradeTab.class)
public abstract class MagnetUpgradeTabMixin extends UpgradeSettingsTab<MagnetUpgradeContainer> {

    // x・y・addHideableChild は親クラス（WidgetBase・Tab）の物で、@Shadow では引けない。
    // 本体と同じ親を継いで直接使う。このコンストラクタは Mixin の適用時に捨てられる。
    private MagnetUpgradeTabMixin(MagnetUpgradeContainer container, Position position, StorageScreenBase<?> screen,
                  Component title, Component tooltip) {
        super(container, position, screen, title, tooltip);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void sophisticatedextras$addRangeControls(MagnetUpgradeContainer container, Position position,
                                            StorageScreenBase<?> screen, Component title, Component tooltip,
                                            CallbackInfo ci) {
        if (!Services.PLATFORM.isMagnetRangeEnabled()) {
            return;
        }
        // 範囲を効かせる側の Mixin が入っていない時は、押しても効かない UI を出さない。
        if (!MixinState.magnetRadiusApplied()) {
            return;
        }
        Button minus = new Button(new Position(x + 39, y + 24), ButtonDefinitions.REMOVE_TAG,
                button -> sophisticatedextras$changeRange(container, -1));
        minus.setTooltip(List.of(Component.translatable("gui.sophisticatedextras.magnet.range")));
        addHideableChild(minus);

        Button plus = new Button(new Position(x + 75, y + 24), ButtonDefinitions.ADD_TAG,
                button -> sophisticatedextras$changeRange(container, 1));
        plus.setTooltip(List.of(Component.translatable("gui.sophisticatedextras.magnet.range")));
        addHideableChild(plus);

        // 値は − と + の間に数字だけで出す。ラベルを右に足すとタブが画面の外へはみ出す。
        addHideableChild(DynamicTextWidget.centered(new Position(x + 57, y + 29), 18,
                () -> Component.literal(Integer.toString(
                        MagnetRangeAccess.getRange(container.getUpgradeWrapper())))));
    }

    private static void sophisticatedextras$changeRange(MagnetUpgradeContainer container, int direction) {
        var wrapper = container.getUpgradeWrapper();
        int step = (InputConstants.isKeyDown(InputConstants.KEY_LSHIFT)
                || InputConstants.isKeyDown(InputConstants.KEY_RSHIFT)) ? 5 : 1;
        int next = MagnetRangeAccess.clampRange(wrapper.getUpgradeStack(),
                MagnetRangeAccess.getRange(wrapper) + direction * step);
        // クライアント側の写しにも先に反映して表示を動かし、本体の同期でサーバーへ送る。
        MagnetRangeAccess.setRange(wrapper, next);
        container.sendDataToServer(() -> {
            CompoundTag tag = new CompoundTag();
            tag.putInt(MagnetRangeAccess.DATA_KEY, next);
            return tag;
        });
    }
}
