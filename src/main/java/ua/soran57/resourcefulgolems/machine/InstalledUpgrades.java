package ua.soran57.resourcefulgolems.machine;

import java.util.List;
import java.util.function.IntSupplier;

import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.depot.DepotUpgrade;
import ua.soran57.resourcefulgolems.depot.DepotUpgradeItem;

public final class InstalledUpgrades {
    private final List<ItemStack> items;
    private final int from;
    private final int to;
    private final IntSupplier totalLimit;
    private int @Nullable [] cached;

    public InstalledUpgrades(List<ItemStack> items, int from, int to, IntSupplier totalLimit) {
        this.items = items;
        this.from = from;
        this.to = to;
        this.totalLimit = totalLimit;
    }

    public InstalledUpgrades(List<ItemStack> items, int from, int to) {
        this(items, from, to, () -> Integer.MAX_VALUE);
    }

    public void invalidate() {
        this.cached = null;
    }

    public int count(DepotUpgrade upgrade) {
        int[] counts = this.cached;
        if (counts == null) {
            counts = this.recount();
            this.cached = counts;
        }
        return counts[upgrade.ordinal()];
    }

    public int total() {
        int total = 0;
        for (int slot = this.from; slot < this.to; slot++) total += this.items.get(slot).getCount();
        return total;
    }

    private int[] recount() {
        int[] counts = new int[DepotUpgrade.values().length];
        int budget = this.totalLimit.getAsInt();
        for (int slot = this.from; slot < this.to && budget > 0; slot++) {
            ItemStack stack = this.items.get(slot);
            if (stack.getItem() instanceof DepotUpgradeItem item) {
                int kind = item.upgrade().ordinal();
                int usable = Math.min(budget, Math.min(stack.getCount(), item.upgrade().maxCount() - counts[kind]));
                counts[kind] += usable;
                budget -= usable;
            }
        }
        return counts;
    }
}
