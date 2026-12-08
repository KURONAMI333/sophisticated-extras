package com.kuronami.ssextras.mixin;

import com.kuronami.ssextras.client.FaceToggleWidget;
import com.kuronami.ssextras.filterfaces.FilterFaceAccess;
import com.kuronami.ssextras.platform.Services;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase;
import net.p3pp3rf1y.sophisticatedcore.client.gui.UpgradeSettingsTab;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Position;
import net.p3pp3rf1y.sophisticatedcore.upgrades.filter.FilterUpgradeContainer;
import net.p3pp3rf1y.sophisticatedcore.upgrades.filter.FilterUpgradeTab;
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

    private static final String[] LETTERS = {"D", "U", "N", "S", "W", "E"};
    private static final String[] LANG_KEYS = {
            "gui.ssextras.filter.face.down",
            "gui.ssextras.filter.face.up",
            "gui.ssextras.filter.face.north",
            "gui.ssextras.filter.face.south",
            "gui.ssextras.filter.face.west",
            "gui.ssextras.filter.face.east"
    };

    // x・y・addHideableChild は親クラス（WidgetBase・Tab）の物で、@Shadow では引けない。
    // 本体と同じ親を継いで直接使う。このコンストラクタは Mixin の適用時に捨てられる。
    private FilterUpgradeTabMixin(FilterUpgradeContainer container, Position position, StorageScreenBase<?> screen,
                  Component title, Component tooltip) {
        super(container, position, screen, title, tooltip);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void ssextras$addFaceToggles(FilterUpgradeContainer container, Position position,
                                         StorageScreenBase<?> screen, Component title, Component tooltip,
                                         CallbackInfo ci) {
        if (!Services.PLATFORM.isFilterFacesEnabled()) {
            return;
        }
        for (int i = 0; i < FilterFaceAccess.FACES.length; i++) {
            Direction face = FilterFaceAccess.FACES[i];
            addHideableChild(new FaceToggleWidget(
                    new Position(x + 21 + i * 18, y + 24),
                    LETTERS[i],
                    () -> FilterFaceAccess.getFaces(container.getUpgradeWrapper().getUpgradeStack())
                            .contains(face),
                    button -> ssextras$toggleFace(container, face),
                    Component.translatable(LANG_KEYS[i])));
        }
    }

    private static void ssextras$toggleFace(FilterUpgradeContainer container, Direction face) {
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
