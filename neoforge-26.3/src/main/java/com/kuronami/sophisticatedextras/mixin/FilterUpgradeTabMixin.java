package com.kuronami.sophisticatedextras.mixin;

import com.kuronami.sophisticatedextras.MixinState;
import com.kuronami.sophisticatedextras.client.FaceNetWidget;
import com.kuronami.sophisticatedextras.filterfaces.FilterFaceAccess;
import com.kuronami.sophisticatedextras.platform.Services;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase;
import net.p3pp3rf1y.sophisticatedcore.client.gui.UpgradeSettingsTab;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Position;
import net.p3pp3rf1y.sophisticatedcore.upgrades.filter.FilterUpgradeContainer;
import net.p3pp3rf1y.sophisticatedcore.upgrades.filter.FilterUpgradeTab;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.EnumSet;

/**
 * 本体のフィルタタブに面のトグル6つを足す。本体の方向トグル
 * （{@code x+3}、{@code y+24}）の右に、下・上・北・南・西・東の順で並べる。
 * フィルタのスロットは {@code y+44} から始まるので重ならない。
 */
@Mixin(FilterUpgradeTab.class)
public abstract class FilterUpgradeTabMixin extends UpgradeSettingsTab<FilterUpgradeContainer> {

    // x・y・addHideableChild は親クラス（WidgetBase・Tab）の物で、@Shadow では引けない。
    // 本体と同じ親を継いで直接使う。このコンストラクタは Mixin の適用時に捨てられる。
    private FilterUpgradeTabMixin(FilterUpgradeContainer container, Position position, StorageScreenBase<?> screen,
                  Component title, Component tooltip) {
        super(container, position, screen, title, tooltip);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void sophisticatedextras$addFaceToggles(FilterUpgradeContainer container, Position position,
                                         StorageScreenBase<?> screen, Component title, Component tooltip,
                                         CallbackInfo ci) {
        if (!Services.PLATFORM.isFilterFacesEnabled()) {
            return;
        }
        // 面の展開図が効くのは SS の箱だけなので、リュックのフィルタタブには出さない。
        if (!(screen.getMenu().getStorageWrapper() instanceof StorageWrapper)) {
            return;
        }
        // 面の選択をサーバーへ届ける側の Mixin が入っていない時は出さない。
        if (!MixinState.filterPacketApplied() || !MixinState.storageExternalHandlerApplied()) {
            return;
        }
        // 方向トグル（x+3, y+24）の右に、箱の展開図の6マス。
        addHideableChild(new FaceNetWidget(new Position(x + 23, y + 24),
                face -> FilterFaceAccess.getFaces(container.getUpgradeWrapper().getUpgradeStack()).contains(face),
                face -> sophisticatedextras$toggleFace(container, face)));
    }

    private static void sophisticatedextras$toggleFace(FilterUpgradeContainer container, Direction face) {
        var wrapper = container.getUpgradeWrapper();
        EnumSet<Direction> faces = FilterFaceAccess.getFaces(wrapper.getUpgradeStack());
        if (!faces.remove(face)) {
            faces.add(face);
        }
        int mask = FilterFaceAccess.maskOf(faces);
        // クライアント側の写しにも先に反映し、本体の同期でサーバーへ送る。
        FilterFaceAccess.setFaces(wrapper, faces);
        container.sendDataToServer(() -> {
            CompoundTag tag = new CompoundTag();
            tag.putInt(FilterFaceAccess.DATA_KEY, mask);
            return tag;
        });
    }
}
