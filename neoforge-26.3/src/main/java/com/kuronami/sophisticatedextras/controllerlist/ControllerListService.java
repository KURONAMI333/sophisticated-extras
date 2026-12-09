package com.kuronami.sophisticatedextras.controllerlist;

import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * コントローラの合算一覧の計算と、取り出し・投入のサーバー側処理。
 *
 * <p>重さ: 合算はスロット数ぶん（箱が増えるほど線形）を読むだけ。同期の差分計算はこの合算を
 * 10 tick に1回・開いている人数分だけ行う。取り出し・投入は要求のあった時だけ走る。
 */
public final class ControllerListService {

    private ControllerListService() {
    }

    /** つながった箱全部のスロットを種類ごとに合算する。 */
    public static Map<ControllerListEntry.StackKey, ControllerListEntry> aggregate(Object controller) {
        Map<ControllerListEntry.StackKey, ControllerListEntry> totals = new LinkedHashMap<>();
        int slots = ControllerHostAccess.slotCount(controller);
        for (int slot = 0; slot < slots; slot++) {
            ItemStack stack = ControllerHostAccess.stackInSlot(controller, slot);
            if (stack.isEmpty()) {
                continue;
            }
            ControllerListEntry.StackKey key = ControllerListEntry.StackKey.of(stack);
            ControllerListEntry current = totals.get(key);
            if (current == null) {
                ItemStack template = stack.copy();
                template.setCount(1);
                totals.put(key, new ControllerListEntry(template, stack.getCount()));
            } else {
                totals.put(key, current.withCount(current.count() + stack.getCount()));
            }
        }
        return totals;
    }

    /** 合算の中でテンプレートに一致する物の合計数。 */
    public static long totalOf(Object controller, ItemStack template) {
        ControllerListEntry entry = aggregate(controller).get(ControllerListEntry.StackKey.of(template));
        return entry == null ? 0 : entry.count();
    }

    /**
     * テンプレートに一致する物を最大 {@code maxAmount} 個まで取り出す。
     * テンプレートの個数は見ない。実際に取れた分を返す（無ければ空）。
     */
    public static ItemStack extractMatching(Object controller, ItemStack template, int maxAmount) {
        if (template.isEmpty() || maxAmount <= 0) {
            return ItemStack.EMPTY;
        }
        int remaining = maxAmount;
        ItemStack result = ItemStack.EMPTY;
        int slots = ControllerHostAccess.slotCount(controller);
        for (int slot = 0; slot < slots && remaining > 0; slot++) {
            ItemStack stack = ControllerHostAccess.stackInSlot(controller, slot);
            if (stack.isEmpty() || !ItemStack.isSameItemSameComponents(stack, template)) {
                continue;
            }
            ItemStack taken = ControllerHostAccess.extractFromSlot(controller, slot, Math.min(remaining, stack.getCount()));
            if (taken.isEmpty()) {
                continue;
            }
            if (result.isEmpty()) {
                result = taken;
            } else {
                result.grow(taken.getCount());
            }
            remaining -= taken.getCount();
        }
        return result;
    }

    /** 物をコントローラへ入れる。入らなかった分を返す。 */
    public static ItemStack insertToController(Object controller, ItemStack stack) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        return ControllerHostAccess.insertStack(controller, stack);
    }

    /** プレイヤーの持ち物（本体とホットバー）に入るテンプレートの空き数。最大 {@code maxAmount} で頭打ち。 */
    public static int spaceInInventory(Inventory inventory, ItemStack template, int maxAmount) {
        int space = 0;
        int maxStack = template.getMaxStackSize();
        for (int slot = 0; slot < 36 && space < maxAmount; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) {
                space += maxStack;
            } else if (ItemStack.isSameItemSameComponents(stack, template)) {
                space += Math.max(0, maxStack - stack.getCount());
            }
        }
        return Math.min(space, maxAmount);
    }

    /**
     * テンプレートの物を最大 {@code maxAmount} 個までプレイヤーの持ち物へ移す。
     * 持ち物に入る分だけコントローラから取り出す。移した数を返す。
     */
    public static int moveToPlayerInventory(Object controller, Player player, ItemStack template, int maxAmount) {
        int fit = spaceInInventory(player.getInventory(), template, maxAmount);
        if (fit <= 0) {
            return 0;
        }
        ItemStack taken = extractMatching(controller, template, fit);
        if (taken.isEmpty()) {
            return 0;
        }
        int moved = taken.getCount();
        ItemStack remainder = insertIntoPlayerInventory(player.getInventory(), taken);
        if (!remainder.isEmpty()) {
            // 入るはずだった分が残ったらコントローラへ戻し、戻しきれなかった分は捨てずに足元へ落とす。
            ItemStack back = insertToController(controller, remainder);
            moved -= (remainder.getCount() - (back == null ? 0 : back.getCount()));
            if (back != null && !back.isEmpty()) {
                player.drop(back, false, Prediction.SERVER_ONLY);
            }
        }
        return Math.max(0, moved);
    }

    private static ItemStack insertIntoPlayerInventory(Inventory inventory, ItemStack stack) {
        ItemStack remainder = stack.copy();
        for (int slot = 0; slot < 36 && !remainder.isEmpty(); slot++) {
            ItemStack current = inventory.getItem(slot);
            if (current.isEmpty()) {
                int put = Math.min(remainder.getCount(), remainder.getMaxStackSize());
                ItemStack placed = remainder.copyWithCount(put);
                inventory.setItem(slot, placed);
                remainder.shrink(put);
            } else if (ItemStack.isSameItemSameComponents(current, remainder) && current.getCount() < current.getMaxStackSize()) {
                int put = Math.min(remainder.getCount(), current.getMaxStackSize() - current.getCount());
                current.grow(put);
                inventory.setItem(slot, current);
                remainder.shrink(put);
            }
        }
        return remainder;
    }

    /** 1スタック分の個数（テンプレートの最大数）。 */
    public static int oneStackOf(ItemStack template) {
        return Math.max(1, template.getMaxStackSize());
    }

    /** 半分（1スタック分の半分を切り上げ）。 */
    public static int halfStackOf(ItemStack template) {
        return (oneStackOf(template) + 1) / 2;
    }
}
