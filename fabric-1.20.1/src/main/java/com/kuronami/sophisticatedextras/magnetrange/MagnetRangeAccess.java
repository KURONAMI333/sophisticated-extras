package com.kuronami.sophisticatedextras.magnetrange;

import com.kuronami.sophisticatedextras.upgrades.HostUpgradeAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeItem;

import java.util.OptionalInt;

/**
 * マグネット・アップグレードごとに範囲を下げる設定。値はアップグレードのスタック自身の
 * NBT に持つので、箱から抜いても壊しても残る。保存が無ければ本来の範囲で、
 * 本来値を超える保存値は本来値に丸める。
 *
 * <p>1.21.1 の {@code CUSTOM_DATA} カスタムデータの代わりに、1.20.1 ではスタックの
 * ルートタグへ直接置く（本体のフィルタデータと同じ置き場だが、キーは名前空間付きで衝突しない）。
 */
public final class MagnetRangeAccess {

    public static final String DATA_KEY = "sophisticatedextrasMagnetRange";

    private MagnetRangeAccess() {
    }

    public static int vanillaRadius(ItemStack stack) {
        return stack.getItem() instanceof MagnetUpgradeItem item ? item.getRadius() : 0;
    }

    public static OptionalInt savedRange(ItemStack stack) {
        // tick ごとに呼ばれるため、タグの写しを作らず読み取り専用で読む。
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(DATA_KEY)
                ? OptionalInt.of(tag.getInt(DATA_KEY)) : OptionalInt.empty();
    }

    public static int clampRange(ItemStack stack, int value) {
        int max = vanillaRadius(stack);
        return max <= 0 ? value : Math.max(1, Math.min(max, value));
    }

    public static int effectiveRadius(ItemStack stack) {
        int max = vanillaRadius(stack);
        OptionalInt saved = savedRange(stack);
        return saved.isEmpty() ? max : clampRange(stack, saved.getAsInt());
    }

    public static int effectiveRadius(MagnetUpgradeItem item, ItemStack stack) {
        int max = item.getRadius();
        OptionalInt saved = savedRange(stack);
        if (saved.isEmpty() || max <= 0) {
            return max;
        }
        return Math.max(1, Math.min(max, saved.getAsInt()));
    }

    public static int getRange(IUpgradeWrapper wrapper) {
        return effectiveRadius(wrapper.getUpgradeStack());
    }

    public static void setRange(IUpgradeWrapper wrapper, int value) {
        ItemStack stack = wrapper.getUpgradeStack();
        int clamped = clampRange(stack, value);
        CompoundTag tag = stack.getOrCreateTag();
        tag.putInt(DATA_KEY, clamped);
        HostUpgradeAccess.save(wrapper);
    }
}
