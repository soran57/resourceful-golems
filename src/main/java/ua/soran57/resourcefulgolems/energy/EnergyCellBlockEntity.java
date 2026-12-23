package ua.soran57.resourcefulgolems.energy;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.energy.EnergyHandlerUtil;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.registry.ModRegistries;

public class EnergyCellBlockEntity extends BlockEntity implements MenuProvider {
    public static final int CAPACITY = 500_000;
    public static final int MAX_TRANSFER = 4_000;

    private boolean pushOutput = true;
    private int lastEnergy;
    private int deltaPerTick;
    private int lastSignal = -1;

    public final SimpleEnergyHandler energy = new SimpleEnergyHandler(CAPACITY, MAX_TRANSFER, MAX_TRANSFER) {
        @Override
        protected void onEnergyChanged(int previousAmount) {
            EnergyCellBlockEntity cell = EnergyCellBlockEntity.this;
            if (cell.level != null) cell.level.blockEntityChanged(cell.worldPosition);
        }
    };

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            int stored = EnergyCellBlockEntity.this.energy.getAmountAsInt();
            return switch (index) {
                case 0 -> stored & 0xFFFF;
                case 1 -> (stored >>> 16) & 0xFFFF;
                case 2 -> CAPACITY & 0xFFFF;
                case 3 -> (CAPACITY >>> 16) & 0xFFFF;
                case 4 -> EnergyCellBlockEntity.this.pushOutput ? 1 : 0;
                case 5 -> EnergyCellBlockEntity.this.deltaPerTick;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            if (index == 4) EnergyCellBlockEntity.this.pushOutput = value != 0;
            else if (index == 5) EnergyCellBlockEntity.this.deltaPerTick = value;
        }

        @Override
        public int getCount() {
            return 6;
        }
    };

    public EnergyCellBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.ENERGY_CELL_BE.get(), pos, state);
    }

    public int getEnergyStored() {
        return this.energy.getAmountAsInt();
    }

    public boolean isPushOutput() {
        return this.pushOutput;
    }

    public int getDeltaPerTick() {
        return this.deltaPerTick;
    }

    public void togglePushOutput() {
        this.pushOutput = !this.pushOutput;
        this.setChanged();
    }

    public int getAnalogSignal() {
        return EnergyHandlerUtil.getRedstoneSignalFromEnergyHandler(this.energy);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, EnergyCellBlockEntity cell) {
        if (cell.pushOutput && level instanceof ServerLevel serverLevel) {
            EnergyNetwork.pushFrom(serverLevel, pos, cell.energy, MAX_TRANSFER, true);
        }
        int now = cell.energy.getAmountAsInt();
        cell.deltaPerTick = now - cell.lastEnergy;
        cell.lastEnergy = now;
        int signal = cell.getAnalogSignal();
        if (signal != cell.lastSignal) {
            cell.lastSignal = signal;
            cell.setChanged();
        }

        int levelStage = now <= 0 ? 0 : Math.min(4, 1 + (int) ((long) now * 4 / CAPACITY));
        if (now >= CAPACITY) levelStage = 4;
        if (state.getValue(EnergyCellBlock.CHARGE) != levelStage) {
            level.setBlock(pos, state.setValue(EnergyCellBlock.CHARGE, levelStage), 3);
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.resourcefulgolems.energy_cell");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new EnergyCellMenu(containerId, inventory, this.data, this);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.energy.deserialize(input.childOrEmpty("energy"));
        this.pushOutput = input.getBooleanOr("push_output", true);
        this.lastEnergy = this.energy.getAmountAsInt();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        this.energy.serialize(output.child("energy"));
        output.putBoolean("push_output", this.pushOutput);
    }
}
