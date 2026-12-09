package com.kuronami.sophisticatedextras.controllerlist;

import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Objects;

/**
 * 合算一覧の1種類分。{@code template} は個数1の見本で、{@code count} が合計数。
 */
public record ControllerListEntry(ItemStack template, long count) {

    /** 物の種類を表すキー（個数は含まない）。 */
    public record StackKey(Item item, DataComponentPatch patch) {

        public static StackKey of(ItemStack stack) {
            return new StackKey(stack.getItem(), stack.getComponentsPatch());
        }
    }

    public StackKey key() {
        return StackKey.of(template);
    }

    public ControllerListEntry withCount(long newCount) {
        return new ControllerListEntry(template, newCount);
    }

    /** テンプレートの個数を合計数分にしたスタック（表示・比較用）。 */
    public ItemStack displayStack() {
        ItemStack stack = template.copy();
        stack.setCount((int) Math.min(count, Integer.MAX_VALUE));
        return stack;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ControllerListEntry that)) {
            return false;
        }
        return count == that.count && Objects.equals(key(), that.key());
    }

    @Override
    public int hashCode() {
        return Objects.hash(key(), count);
    }
}
