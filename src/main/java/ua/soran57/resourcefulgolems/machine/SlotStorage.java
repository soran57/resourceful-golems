package ua.soran57.resourcefulgolems.machine;

import java.util.List;

import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class SlotStorage {
    private SlotStorage() {}

    public static int[] range(int from, int to) {
        int[] slots = new int[to - from];
        for (int i = 0; i < slots.length; i++) slots[i] = from + i;
        return slots;
    }

    public static boolean fits(List<ItemStack> items, int[] slots, ItemStack stack) {
        int left = stack.getCount();
        for (int slot : slots) {
            if (left <= 0) return true;
            ItemStack existing = items.get(slot);
            if (existing.isEmpty()) left -= stack.getMaxStackSize();
            else if (ItemStack.isSameItemSameComponents(existing, stack)) left -= existing.getMaxStackSize() - existing.getCount();
        }
        return left <= 0;
    }

    public static ItemStack store(List<ItemStack> items, int[] slots, ItemStack stack) {
        ItemStack rest = stack.copy();
        for (int slot : slots) {
            if (rest.isEmpty()) return ItemStack.EMPTY;
            ItemStack existing = items.get(slot);
            if (!existing.isEmpty() && ItemStack.isSameItemSameComponents(existing, rest)) {
                int moved = Math.min(rest.getCount(), existing.getMaxStackSize() - existing.getCount());
                if (moved > 0) {
                    existing.grow(moved);
                    rest.shrink(moved);
                }
            }
        }
        for (int slot : slots) {
            if (rest.isEmpty()) return ItemStack.EMPTY;
            if (items.get(slot).isEmpty()) {
                items.set(slot, rest.split(Math.min(rest.getCount(), rest.getMaxStackSize())));
            }
        }
        return rest.isEmpty() ? ItemStack.EMPTY : rest;
    }

    public static int count(List<ItemStack> items, int[] slots, Item item) {
        int total = 0;
        for (int slot : slots) {
            if (items.get(slot).is(item)) total += items.get(slot).getCount();
        }
        return total;
    }

    public static int take(List<ItemStack> items, int[] slots, Item item, int amount) {
        int left = amount;
        for (int slot : slots) {
            if (left <= 0) break;
            ItemStack existing = items.get(slot);
            if (existing.is(item)) {
                int moved = Math.min(left, existing.getCount());
                existing.shrink(moved);
                left -= moved;
                if (existing.isEmpty()) items.set(slot, ItemStack.EMPTY);
            }
        }
        return amount - left;
    }

    public static boolean compact(List<ItemStack> items, int[] slots, Item small, Item big) {
        int wanted = count(items, slots, small) / 9;
        if (wanted <= 0) return false;
        if (tryCompact(items, slots, small, big, wanted)) return true;

        int room = 0;
        for (int slot : slots) {
            ItemStack existing = items.get(slot);
            if (existing.is(big)) room += existing.getMaxStackSize() - existing.getCount();
        }
        int partial = Math.min(room, wanted);
        return partial > 0 && tryCompact(items, slots, small, big, partial);
    }

    private static boolean tryCompact(List<ItemStack> items, int[] slots, Item small, Item big, int blocks) {
        ItemStack[] before = new ItemStack[slots.length];
        for (int i = 0; i < slots.length; i++) before[i] = items.get(slots[i]).copy();
        take(items, slots, small, blocks * 9);
        ItemStack result = new ItemStack(big, blocks);
        if (fits(items, slots, result)) {
            store(items, slots, result);
            return true;
        }
        for (int i = 0; i < slots.length; i++) items.set(slots[i], before[i]);
        return false;
    }

    public static int comparatorSignal(List<ItemStack> items, int[] slots) {
        float filled = 0.0F;
        for (int slot : slots) {
            ItemStack stack = items.get(slot);
            if (!stack.isEmpty()) filled += (float) stack.getCount() / stack.getMaxStackSize();
        }
        return Mth.lerpDiscrete(filled / slots.length, 0, 15);
    }
}
