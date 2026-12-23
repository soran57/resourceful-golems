package ua.soran57.resourcefulgolems.machine;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.depot.DepotUpgrade;

public abstract class MachineBlockEntity extends BlockEntity implements WorldlyContainer, MenuProvider {
    public static final int DATA_PROGRESS = 0, DATA_TOTAL = 1, DATA_ENERGY_LOW = 2, DATA_ENERGY_HIGH = 3, DATA_FE_PER_TICK = 4,
            DATA_FLAGS = 5, DATA_SIDES_A = 6, DATA_SIDES_B = 7, DATA_STATUS = 8;
    public static final int COMMON_DATA = 9;

    private static final int EJECT_INTERVAL = 10;
    private static final int LIT_HOLD_TICKS = 20;
    private static final int[] NO_SLOTS = {};
    private static final int MAX_SYNCED = Short.MAX_VALUE;

    public record Slots(int count, int[] inputs, int[] outputs, int upgradeFrom, int upgradeTo, Set<DepotUpgrade> upgrades) {}

    protected final NonNullList<ItemStack> items;
    protected final int[] inputSlots;
    protected final int[] outputSlots;
    private final int[] storageSlots;
    private final int upgradeFrom;
    private final int upgradeTo;
    private final Set<DepotUpgrade> allowedUpgrades;
    protected final InstalledUpgrades upgrades;
    public final SimpleEnergyHandler energy;

    private final SideMode[] sides = new SideMode[RelativeSide.VALUES.length];
    private RedstoneMode redstoneMode = RedstoneMode.IGNORED;
    private MachineStatus status = MachineStatus.IDLE;
    private boolean autoEject;
    private int ejectTicker;
    private int litHold;

    protected final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return index < COMMON_DATA ? MachineBlockEntity.this.commonData(index) : MachineBlockEntity.this.extraData(index - COMMON_DATA);
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() {
            return COMMON_DATA + MachineBlockEntity.this.extraDataCount();
        }
    };

    protected MachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, Slots slots,
                                 int energyCapacity, int maxEnergyIn, int maxEnergyOut) {
        super(type, pos, state);
        this.items = NonNullList.withSize(slots.count(), ItemStack.EMPTY);
        this.inputSlots = slots.inputs();
        this.outputSlots = slots.outputs();
        this.storageSlots = IntStream.concat(IntStream.of(slots.inputs()), IntStream.of(slots.outputs())).distinct().toArray();
        this.upgradeFrom = slots.upgradeFrom();
        this.upgradeTo = slots.upgradeTo();
        this.allowedUpgrades = slots.upgrades();
        this.upgrades = new InstalledUpgrades(this.items, slots.upgradeFrom(), slots.upgradeTo(), this::maxUpgrades);
        this.energy = new SimpleEnergyHandler(energyCapacity, maxEnergyIn, maxEnergyOut) {
            @Override
            protected void onEnergyChanged(int previousAmount) {
                MachineBlockEntity.this.markForSaving();
            }
        };
        Arrays.fill(this.sides, SideMode.AUTO);
    }

    protected abstract MachineStatus work(ServerLevel level, BlockPos pos);

    public abstract int progress();
    public abstract int progressTotal();

    public abstract int fePerTick();

    protected abstract boolean acceptsInput(int slot, ItemStack stack);

    protected int[] automaticSlots(Direction side) {
        return side == Direction.DOWN ? this.outputSlots : this.inputSlots;
    }

    public boolean hasAutoEject() { return true; }
    protected int maxUpgrades() { return Integer.MAX_VALUE; }
    protected int extraDataCount() { return 0; }
    protected int extraData(int index) { return 0; }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MachineBlockEntity machine) {
        if (level instanceof ServerLevel serverLevel) machine.tick(serverLevel, pos, state);
    }

    protected void tick(ServerLevel level, BlockPos pos, BlockState state) {
        if (this.autoEject && ++this.ejectTicker >= EJECT_INTERVAL) {
            this.ejectTicker = 0;
            if (this.eject(level, pos)) this.setChanged();
        }
        this.status = this.redstoneMode.allowsWork(level, pos) ? this.work(level, pos) : MachineStatus.PAUSED;
        this.showWorking(level, pos, state, this.status == MachineStatus.WORKING);
    }

    protected boolean eject(ServerLevel level, BlockPos pos) {
        return MachineAutoEject.eject(level, pos, 0, this.items, this.outputSlots, side -> this.sideMode(side).allowsOutput());
    }

    private void showWorking(Level level, BlockPos pos, BlockState state, boolean working) {
        if (working) this.litHold = LIT_HOLD_TICKS;
        else if (this.litHold > 0) this.litHold--;
        boolean lit = working || (this.litHold > 0 && state.getValueOrElse(BlockStateProperties.LIT, false));
        if (state.hasProperty(BlockStateProperties.LIT) && state.getValue(BlockStateProperties.LIT) != lit) {
            level.setBlock(pos, state.setValue(BlockStateProperties.LIT, lit), Block.UPDATE_ALL);
        }
    }

    protected boolean usePower() {
        int cost = this.fePerTick();
        int stored = this.energy.getAmountAsInt();
        if (stored < cost) return false;
        this.energy.set(stored - cost);
        return true;
    }

    protected void markForSaving() {
        if (this.level != null) this.level.blockEntityChanged(this.worldPosition);
    }

    @Override
    public void setChanged() {
        this.upgrades.invalidate();
        super.setChanged();
    }

    public MachineStatus status() { return this.status; }
    public int upgradeCount(DepotUpgrade upgrade) { return this.upgrades.count(upgrade); }
    public int getEnergyStored() { return this.energy.getAmountAsInt(); }
    public boolean isAutoEject() { return this.autoEject; }
    public RedstoneMode redstoneMode() { return this.redstoneMode; }

    public void toggleAutoEject() {
        if (!this.hasAutoEject()) return;
        this.autoEject = !this.autoEject;
        this.markForSaving();
    }

    public void setRedstoneMode(RedstoneMode mode) {
        this.redstoneMode = mode;
        this.markForSaving();
    }

    public SideMode sideMode(RelativeSide side) {
        return this.sides[side.ordinal()];
    }

    public void setSideMode(RelativeSide side, SideMode mode) {
        this.sides[side.ordinal()] = mode;
        this.setChanged();
        if (this.level != null) this.level.updateNeighborsAt(this.worldPosition, this.getBlockState().getBlock());
    }

    protected final SideMode sideMode(@Nullable Direction side) {
        if (side == null) return SideMode.AUTO;
        Direction facing = this.getBlockState().getValueOrElse(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
        return this.sides[RelativeSide.of(facing, side).ordinal()];
    }

    private int packSides(int from, int to) {
        int packed = 0;
        for (int i = to - 1; i >= from; i--) packed = packed << 3 | this.sides[i].ordinal();
        return packed;
    }

    public int comparatorSignal() {
        return SlotStorage.comparatorSignal(this.items, this.storageSlots);
    }

    private int commonData(int index) {
        int stored = this.energy.getAmountAsInt();
        int total = this.progressTotal();
        int divisor = total / MAX_SYNCED + 1;
        return switch (index) {
            case DATA_PROGRESS -> this.progress() / divisor;
            case DATA_TOTAL -> total / divisor;
            case DATA_ENERGY_LOW -> stored & 0xFFFF;
            case DATA_ENERGY_HIGH -> stored >>> 16 & 0xFFFF;
            case DATA_FE_PER_TICK -> Math.min(MAX_SYNCED, this.fePerTick());
            case DATA_FLAGS -> (this.autoEject ? 1 : 0) | this.redstoneMode.ordinal() << 1;
            case DATA_SIDES_A -> this.packSides(0, 3);
            case DATA_SIDES_B -> this.packSides(3, 6);
            case DATA_STATUS -> this.status.ordinal();
            default -> 0;
        };
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.items.clear();
        ContainerHelper.loadAllItems(input, this.items);
        this.upgrades.invalidate();
        this.energy.deserialize(input.childOrEmpty("energy"));
        this.autoEject = input.getBooleanOr("auto_eject", false);
        this.redstoneMode = RedstoneMode.byOrdinal(input.getIntOr("redstone_mode", 0));
        int packed = input.getIntOr("sides", 0);
        for (int i = 0; i < this.sides.length; i++) this.sides[i] = SideMode.byOrdinal(packed >>> 3 * i & 7);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, this.items);
        if (this.energy.getCapacityAsLong() > 0) this.energy.serialize(output.child("energy"));
        output.putBoolean("auto_eject", this.autoEject);
        output.putInt("redstone_mode", this.redstoneMode.ordinal());
        output.putInt("sides", this.packSides(0, this.sides.length));
    }

    protected final boolean isUpgradeSlot(int slot) {
        return slot >= this.upgradeFrom && slot < this.upgradeTo;
    }

    protected static boolean contains(int[] slots, int slot) {
        for (int s : slots) {
            if (s == slot) return true;
        }
        return false;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return switch (this.sideMode(side)) {
            case AUTO -> this.automaticSlots(side);
            case INPUT -> this.inputSlots;
            case OUTPUT -> this.outputSlots;
            case BOTH -> this.storageSlots;
            case CLOSED -> NO_SLOTS;
        };
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return this.sideMode(side).allowsInput() && contains(this.inputSlots, slot) && this.acceptsInput(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return this.sideMode(side).allowsOutput() && contains(this.outputSlots, slot);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (this.isUpgradeSlot(slot)) return UpgradeSlot.accepts(this.allowedUpgrades, stack);
        return contains(this.inputSlots, slot) && this.acceptsInput(slot, stack);
    }

    @Override public int getContainerSize() { return this.items.size(); }
    @Override public boolean isEmpty() { return this.items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return this.items.get(slot); }
    protected final List<ItemStack> items() { return this.items; }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack removed = ContainerHelper.removeItem(this.items, slot, count);
        if (!removed.isEmpty()) this.setChanged();
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        this.upgrades.invalidate();
        return ContainerHelper.takeItem(this.items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        this.items.set(slot, stack);
        stack.limitSize(this.getMaxStackSize(stack));
        this.setChanged();
    }

    @Override
    public void clearContent() {
        this.items.clear();
        this.setChanged();
    }

    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public Component getDisplayName() { return this.getBlockState().getBlock().getName(); }
}
