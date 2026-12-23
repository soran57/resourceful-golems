package ua.soran57.resourcefulgolems.energy;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.energy.EnergyHandlerUtil;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.Config;
import ua.soran57.resourcefulgolems.machine.MachineBlockEntity;
import ua.soran57.resourcefulgolems.machine.MachineStatus;
import ua.soran57.resourcefulgolems.registry.ModRegistries;
import ua.soran57.resourcefulgolems.smelter.ShardSmelting;

public class GolemGeneratorBlockEntity extends MachineBlockEntity {
    public static final int FUEL = 0;
    public static final int SLOTS = 1;
    public static final int CAPACITY = 100_000;
    public static final int MAX_EXTRACT = 800;

    private int burnTime;
    private int burnTotal;
    private int lastSignal = -1;

    public GolemGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.GOLEM_GENERATOR_BE.get(), pos, state,
                new Slots(SLOTS, new int[] {FUEL}, new int[] {FUEL}, SLOTS, SLOTS, Set.of()), CAPACITY, 0, MAX_EXTRACT);
    }

    public boolean isBurning() { return this.burnTime > 0; }
    @Override public int progress() { return this.burnTime; }
    @Override public int progressTotal() { return this.burnTotal; }
    @Override public boolean hasAutoEject() { return false; }
    @Override protected int[] automaticSlots(Direction side) { return this.inputSlots; }
    @Override protected boolean acceptsInput(int slot, ItemStack stack) { return ShardSmelting.isFuel(this.level, stack); }

    @Override
    public int fePerTick() {
        return this.burnTime > 0 ? Config.GENERATOR_FE_PER_TICK.getAsInt() : 0;
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return !ShardSmelting.isFuel(this.level, stack) && super.canTakeItemThroughFace(slot, stack, side);
    }

    @Override
    public int comparatorSignal() {
        return EnergyHandlerUtil.getRedstoneSignalFromEnergyHandler(this.energy);
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state) {
        super.tick(level, pos, state);
        if (this.energy.getAmountAsInt() > 0) EnergyNetwork.pushFrom(level, pos, this.energy, MAX_EXTRACT, false);
        int signal = this.comparatorSignal();
        if (signal != this.lastSignal) {
            this.lastSignal = signal;
            this.setChanged();
        }
    }

    @Override
    protected MachineStatus work(ServerLevel level, BlockPos pos) {
        if (this.burnTime <= 0) {
            if (this.energy.getAmountAsInt() >= CAPACITY) return MachineStatus.OUTPUT_FULL;
            if (!this.lightFuel(level, pos)) return MachineStatus.IDLE;
        }
        this.burnTime--;
        this.energy.set(Math.min(CAPACITY, this.energy.getAmountAsInt() + Config.GENERATOR_FE_PER_TICK.getAsInt()));
        this.markForSaving();
        return MachineStatus.WORKING;
    }

    private boolean lightFuel(ServerLevel level, BlockPos pos) {
        ItemStack fuel = this.items.get(FUEL);
        int duration = ShardSmelting.burnTime(level, pos, fuel);
        if (duration <= 0) return false;
        this.burnTime = duration;
        this.burnTotal = duration;
        var remainder = fuel.getCraftingRemainder();
        fuel.shrink(1);
        if (fuel.isEmpty() && remainder != null) this.items.set(FUEL, remainder.create());
        this.setChanged();
        return true;
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new GolemGeneratorMenu(containerId, inventory, this, this.data, this);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.burnTime = input.getIntOr("burn_time", 0);
        this.burnTotal = input.getIntOr("burn_total", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("burn_time", this.burnTime);
        output.putInt("burn_total", this.burnTotal);
    }
}
