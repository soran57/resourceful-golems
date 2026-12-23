package ua.soran57.resourcefulgolems.vault;

import java.util.Arrays;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.golem.data.GolemType;

public final class VaultStorage extends SnapshotJournal<int[]> implements ResourceHandler<ItemResource> {
    private static final int PER_BLOCK = 9;

    private final int[] counts = new int[GolemType.values().length];
    private final Runnable changed;

    VaultStorage(Runnable changed) {
        this.changed = changed;
    }

    public int count(GolemType type) { return this.counts[type.ordinal()]; }

    public int fullest() { return Arrays.stream(this.counts).max().orElse(0); }

    int[] counts() { return this.counts.clone(); }

    void load(int[] counts) { System.arraycopy(counts, 0, this.counts, 0, this.counts.length); }

    public static @Nullable GolemType typeOf(ItemStack stack) {
        return stack.isComponentsPatchEmpty() ? GolemType.byShardOrBlock(stack) : null;
    }

    public int store(ItemStack stack, int limit) {
        GolemType type = typeOf(stack);
        if (type == null) return 0;
        int stored = this.add(type, GolemType.byShardBlock(stack) != null, Math.min(limit, stack.getCount()));
        if (stored > 0) {
            stack.shrink(stored);
            this.changed.run();
        }
        return stored;
    }

    public ItemStack take(GolemType type, boolean blocks) {
        ItemStack taken = blocks ? new ItemStack(type.shardBlock()) : new ItemStack(type.shard());
        int each = blocks ? PER_BLOCK : 1;
        int count = Math.min(taken.getMaxStackSize(), this.count(type) / each);
        if (count == 0) return ItemStack.EMPTY;
        this.counts[type.ordinal()] -= count * each;
        this.changed.run();
        return taken.copyWithCount(count);
    }

    private int add(GolemType type, boolean blocks, int amount) {
        int each = blocks ? PER_BLOCK : 1;
        int added = Math.min(amount, (ShardVaultBlockEntity.CAPACITY - this.count(type)) / each);
        this.counts[type.ordinal()] += added * each;
        return added;
    }

    private static boolean isShard(int index, ItemResource resource) {
        return resource.isComponentsPatchEmpty() && resource.is(GolemType.values()[index].shard());
    }

    private static boolean isBlock(int index, ItemResource resource) {
        return resource.isComponentsPatchEmpty() && resource.is(GolemType.values()[index].shardBlock().asItem());
    }

    @Override public int size() { return this.counts.length; }

    @Override
    public ItemResource getResource(int index) {
        return this.counts[index] > 0 ? ItemResource.of(GolemType.values()[index].shard()) : ItemResource.EMPTY;
    }

    @Override public long getAmountAsLong(int index) { return this.counts[index]; }

    @Override
    public long getCapacityAsLong(int index, ItemResource resource) {
        if (resource.isEmpty() || isShard(index, resource)) return ShardVaultBlockEntity.CAPACITY;
        return isBlock(index, resource) ? ShardVaultBlockEntity.CAPACITY / PER_BLOCK : 0;
    }

    @Override public boolean isValid(int index, ItemResource resource) { return isShard(index, resource) || isBlock(index, resource); }

    @Override
    public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
        if (amount <= 0 || !this.isValid(index, resource)) return 0;
        this.updateSnapshots(transaction);
        return this.add(GolemType.values()[index], isBlock(index, resource), amount);
    }

    @Override
    public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
        if (amount <= 0 || this.counts[index] == 0 || !isShard(index, resource)) return 0;
        this.updateSnapshots(transaction);
        int taken = Math.min(amount, this.counts[index]);
        this.counts[index] -= taken;
        return taken;
    }

    @Override protected int[] createSnapshot() { return this.counts.clone(); }
    @Override protected void revertToSnapshot(int[] snapshot) { this.load(snapshot); }

    @Override
    protected void onRootCommit(int[] originalState) {
        if (!Arrays.equals(originalState, this.counts)) this.changed.run();
    }
}
