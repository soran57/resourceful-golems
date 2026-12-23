package ua.soran57.resourcefulgolems.machine;

import java.util.List;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class MachineAutoEject {
    private static final Direction[] SIDES = Direction.values();

    private MachineAutoEject() {}

    public static boolean eject(ServerLevel level, BlockPos center, int radius, List<ItemStack> items, int[] slots, Predicate<Direction> allowed) {
        return eject(level, new BoundingBox(center).inflatedBy(radius), items, slots, allowed);
    }

    public static boolean eject(ServerLevel level, BoundingBox box, List<ItemStack> items, int[] slots, Predicate<Direction> allowed) {
        if (allEmpty(items, slots)) return false;
        boolean moved = false;
        for (Direction side : SIDES) {
            if (!allowed.test(side)) continue;
            int dx = side.getStepX(), dy = side.getStepY(), dz = side.getStepZ();
            BlockPos from = new BlockPos(dx > 0 ? box.maxX() + 1 : box.minX() + dx, dy > 0 ? box.maxY() + 1 : box.minY() + dy,
                    dz > 0 ? box.maxZ() + 1 : box.minZ() + dz);
            BlockPos to = new BlockPos(dx < 0 ? box.minX() - 1 : box.maxX() + dx, dy < 0 ? box.minY() - 1 : box.maxY() + dy,
                    dz < 0 ? box.minZ() - 1 : box.maxZ() + dz);
            for (BlockPos target : BlockPos.betweenClosed(from, to)) {
                if (!level.isLoaded(target)) continue;
                ResourceHandler<ItemResource> handler = level.getCapability(Capabilities.Item.BLOCK, target, side.getOpposite());
                if (handler == null) continue;
                moved |= push(handler, items, slots);
                if (allEmpty(items, slots)) return true;
            }
        }
        return moved;
    }

    private static boolean allEmpty(List<ItemStack> items, int[] slots) {
        for (int slot : slots) {
            if (!items.get(slot).isEmpty()) return false;
        }
        return true;
    }

    private static boolean push(ResourceHandler<ItemResource> handler, List<ItemStack> items, int[] slots) {
        boolean moved = false;
        for (int slot : slots) {
            ItemStack stack = items.get(slot);
            if (stack.isEmpty()) continue;
            int inserted;
            try (Transaction tx = Transaction.open(null)) {
                inserted = handler.insert(ItemResource.of(stack), stack.getCount(), tx);
                if (inserted > 0) tx.commit();
            }
            if (inserted > 0) {
                stack.shrink(inserted);
                if (stack.isEmpty()) items.set(slot, ItemStack.EMPTY);
                moved = true;
            }
        }
        return moved;
    }
}
