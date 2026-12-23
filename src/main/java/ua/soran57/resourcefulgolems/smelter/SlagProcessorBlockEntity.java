package ua.soran57.resourcefulgolems.smelter;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.Config;
import ua.soran57.resourcefulgolems.depot.DepotUpgrade;
import ua.soran57.resourcefulgolems.machine.MachineBlockEntity;
import ua.soran57.resourcefulgolems.machine.MachineStatus;
import ua.soran57.resourcefulgolems.machine.SlotStorage;
import ua.soran57.resourcefulgolems.registry.ModRegistries;

public class SlagProcessorBlockEntity extends MachineBlockEntity {
    public static final int INPUT = 0;
    public static final int UPGRADE = 5;
    public static final int SLOTS = 6;
    public static final int CAPACITY = 50_000;
    public static final int MAX_INSERT = 800;
    public static final int PROCESS_TICKS = 60;
    public static final Set<DepotUpgrade> UPGRADES = Set.of(DepotUpgrade.SPEED, DepotUpgrade.YIELD, DepotUpgrade.EFFICIENCY);

    private final List<ItemStack> waiting = new ArrayList<>();
    private int progress;

    public SlagProcessorBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.SLAG_PROCESSOR_BE.get(), pos, state,
                new Slots(SLOTS, new int[] {INPUT}, SlotStorage.range(1, 5), UPGRADE, UPGRADE + 1, UPGRADES), CAPACITY, MAX_INSERT, 0);
    }

    @Override public int progress() { return this.progress; }
    @Override public int progressTotal() { return Math.max(12, (int) (PROCESS_TICKS * Math.pow(DepotUpgrade.SPEED_FACTOR, this.upgradeCount(DepotUpgrade.SPEED)))); }
    @Override protected boolean acceptsInput(int slot, ItemStack stack) { return stack.is(ModRegistries.GOLEM_SLAG.get()); }

    @Override
    public int fePerTick() {
        return DepotUpgrade.adjustedFe(Config.SLAG_PROCESSOR_FE_PER_TICK.getAsInt(), this.upgradeCount(DepotUpgrade.EFFICIENCY));
    }

    @Override
    protected MachineStatus work(ServerLevel level, BlockPos pos) {
        if (!this.waiting.isEmpty() && !this.storeWaiting()) return MachineStatus.OUTPUT_FULL;

        ItemStack input = this.items.get(INPUT);
        if (!input.is(ModRegistries.GOLEM_SLAG.get())) {
            this.progress = 0;
            return MachineStatus.IDLE;
        }
        if (!this.usePower()) {
            if (this.progress > 0) this.progress--;
            return MachineStatus.NO_POWER;
        }
        if (++this.progress >= this.progressTotal()) {
            this.progress = 0;
            input.shrink(1);
            this.waiting.add(ShardSmelting.rollSlagOutput(level.getRandom()));
            for (int i = 0; i < this.upgradeCount(DepotUpgrade.YIELD); i++) {
                if (level.getRandom().nextFloat() < DepotUpgrade.YIELD_CHANCE) {
                    this.waiting.add(ShardSmelting.rollSlagOutput(level.getRandom()));
                }
            }
            this.storeWaiting();
            this.setChanged();
        }
        return MachineStatus.WORKING;
    }

    private boolean storeWaiting() {
        boolean changed = false;
        for (int i = this.waiting.size() - 1; i >= 0; i--) {
            ItemStack before = this.waiting.get(i);
            ItemStack rest = SlotStorage.store(this.items, this.outputSlots, before);
            if (rest.getCount() == before.getCount()) continue;
            changed = true;
            if (rest.isEmpty()) this.waiting.remove(i);
            else this.waiting.set(i, rest);
        }
        if (changed) this.setChanged();
        return this.waiting.isEmpty();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level != null) {
            for (ItemStack stack : this.waiting) Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), stack);
            this.waiting.clear();
        }
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new SlagProcessorMenu(containerId, inventory, this, this.data, this);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.progress = input.getIntOr("progress", 0);
        this.waiting.clear();
        input.listOrEmpty("waiting", ItemStack.CODEC).stream().forEach(this.waiting::add);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("progress", this.progress);
        if (!this.waiting.isEmpty()) {
            ValueOutput.TypedOutputList<ItemStack> list = output.list("waiting", ItemStack.CODEC);
            this.waiting.forEach(list::add);
        }
    }
}
