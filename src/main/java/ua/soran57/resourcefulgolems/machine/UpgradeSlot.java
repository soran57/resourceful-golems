package ua.soran57.resourcefulgolems.machine;

import java.util.Set;
import java.util.function.IntSupplier;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import ua.soran57.resourcefulgolems.depot.DepotUpgrade;
import ua.soran57.resourcefulgolems.depot.DepotUpgradeItem;

public class UpgradeSlot extends Slot {
    private final int firstUpgradeSlot;
    private final int endUpgradeSlot;
    private final Set<DepotUpgrade> allowed;
    private final IntSupplier totalLimit;

    public UpgradeSlot(Container container, int slot, int index, int firstUpgradeSlot, int endUpgradeSlot,
                       Set<DepotUpgrade> allowed, IntSupplier totalLimit) {
        super(container, slot, X, y(index));
        this.firstUpgradeSlot = firstUpgradeSlot;
        this.endUpgradeSlot = endUpgradeSlot;
        this.allowed = allowed;
        this.totalLimit = totalLimit;
    }

    public static final int X = 201;

    public static int y(int index) { return 28 + index * 18; }

    public UpgradeSlot(Container container, int slot, Set<DepotUpgrade> allowed) {
        this(container, slot, 0, slot, slot + 1, allowed, () -> Integer.MAX_VALUE);
    }

    public Set<DepotUpgrade> allowed() {
        return this.allowed;
    }

    public static boolean accepts(Set<DepotUpgrade> allowed, ItemStack stack) {
        return stack.getItem() instanceof DepotUpgradeItem item && allowed.contains(item.upgrade());
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return accepts(this.allowed, stack) && this.getMaxStackSize(stack) > 0;
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        if (!(stack.getItem() instanceof DepotUpgradeItem item)) return 0;
        int sameKind = 0;
        int all = 0;
        for (int slot = this.firstUpgradeSlot; slot < this.endUpgradeSlot; slot++) {
            if (slot == this.getContainerSlot()) continue;
            ItemStack other = this.container.getItem(slot);
            all += other.getCount();
            if (other.getItem() instanceof DepotUpgradeItem o && o.upgrade() == item.upgrade()) sameKind += other.getCount();
        }
        int room = Math.min(item.upgrade().maxCount() - sameKind, this.totalLimit.getAsInt() - all);
        return Math.clamp(room, 0, stack.getMaxStackSize());
    }
}
