package ua.soran57.resourcefulgolems.foundry;

import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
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
import ua.soran57.resourcefulgolems.golem.data.GolemType;
import ua.soran57.resourcefulgolems.machine.Blueprint;
import ua.soran57.resourcefulgolems.machine.MachineStatus;
import ua.soran57.resourcefulgolems.machine.MultiblockBlockEntity;
import ua.soran57.resourcefulgolems.machine.SlotStorage;
import ua.soran57.resourcefulgolems.registry.ModRegistries;
import ua.soran57.resourcefulgolems.smelter.ShardSmelting;

public class FoundryControllerBlockEntity extends MultiblockBlockEntity {
    public static final int INPUT_SLOTS = 9;
    public static final int OUTPUT_SLOTS = 18;
    public static final int UPGRADE_SLOTS = 2;
    public static final int UPGRADE_START = INPUT_SLOTS + OUTPUT_SLOTS;
    public static final int SLOTS = UPGRADE_START + UPGRADE_SLOTS;
    public static final int OPS_PER_CYCLE = 4;
    public static final int GREAT_OPS_PER_CYCLE = 8;
    public static final int GREAT_OUTPUT_MULTIPLIER = 3;
    public static final int CYCLE_TICKS = 20;
    public static final int OUTPUT_MULTIPLIER = 2;
    public static final float SLAG_CHANCE = 0.3F;
    public static final int CAPACITY = 200_000;
    public static final int MAX_INSERT = 2_000;
    public static final int EXTRA_DATA = 2;
    public static final Set<DepotUpgrade> UPGRADES = Set.of(DepotUpgrade.SPEED, DepotUpgrade.YIELD, DepotUpgrade.EFFICIENCY);

    private int workTimer;
    private boolean voidSlag;
    private @Nullable MachineStatus readiness;

    public FoundryControllerBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.FOUNDRY_CONTROLLER_BE.get(), pos, state,
                new Slots(SLOTS, SlotStorage.range(0, INPUT_SLOTS), SlotStorage.range(INPUT_SLOTS, UPGRADE_START), UPGRADE_START, SLOTS, UPGRADES),
                CAPACITY, MAX_INSERT, List.of(Blueprint.FOUNDRY, Blueprint.GREAT_FOUNDRY));
    }

    @Override public int progress() { return this.workTimer; }
    @Override public int progressTotal() { return Math.max(6, (int) (CYCLE_TICKS * Math.pow(DepotUpgrade.SPEED_FACTOR, this.upgradeCount(DepotUpgrade.SPEED)))); }
    @Override protected int extraDataCount() { return EXTRA_DATA; }
    @Override protected int extraData(int index) { return (index == 0 ? this.voidSlag : this.isGreat()) ? 1 : 0; }
    @Override protected boolean acceptsInput(int slot, ItemStack stack) { return GolemType.byShardOrBlock(stack) != null; }
    @Override public Component incompleteMessage(int missing) { return Component.translatable("message.resourcefulgolems.foundry.incomplete", missing); }
    public boolean isVoidSlag() { return this.voidSlag; }
    public boolean isGreat() { return this.isFormed() && this.blueprint() == Blueprint.GREAT_FOUNDRY; }

    @Override
    protected BlockState formedState(BlockState state) {
        return state.setValue(FoundryControllerBlock.GREAT, this.blueprint() == Blueprint.GREAT_FOUNDRY);
    }

    public void toggleVoidSlag() {
        this.voidSlag = !this.voidSlag;
        this.markForSaving();
    }

    @Override
    public int fePerTick() {
        return DepotUpgrade.adjustedFe((this.isGreat() ? Config.GREAT_FOUNDRY_FE_PER_TICK : Config.FOUNDRY_FE_PER_TICK).getAsInt(),
                this.upgradeCount(DepotUpgrade.EFFICIENCY));
    }

    @Override
    public void setChanged() {
        this.readiness = null;
        super.setChanged();
    }

    @Override
    protected void onStructureChecked(ServerLevel level, boolean formed) {
        this.readiness = null;
    }

    @Override
    protected MachineStatus workFormed(ServerLevel level) {
        if (this.readiness == null) this.readiness = this.checkReadiness();
        if (this.readiness != MachineStatus.WORKING) return this.readiness;
        if (!this.usePower()) return MachineStatus.NO_POWER;
        if (++this.workTimer >= this.progressTotal()) {
            this.workTimer = 0;
            int operations = this.isGreat() ? GREAT_OPS_PER_CYCLE : OPS_PER_CYCLE;
            for (int op = 0; op < operations; op++) {
                if (!this.smeltOnce(level.getRandom())) break;
            }
            this.setChanged();
        }
        return MachineStatus.WORKING;
    }

    private MachineStatus checkReadiness() {
        MachineStatus result = MachineStatus.IDLE;
        for (int slot = 0; slot < INPUT_SLOTS; slot++) {
            ItemStack smelted = resultOf(this.items.get(slot));
            if (smelted.isEmpty()) continue;
            if (SlotStorage.fits(this.items, this.outputSlots, smelted)) return MachineStatus.WORKING;
            result = MachineStatus.OUTPUT_FULL;
        }
        return result;
    }

    private ItemStack resultOf(ItemStack input) {
        GolemType blockType = GolemType.byShardBlock(input);
        GolemType type = blockType != null ? blockType : GolemType.byShard(input);
        if (type == null || input.getCount() < type.smeltInput()) return ItemStack.EMPTY;
        ItemStack result = type.smeltResult();
        result.setCount(result.getCount() * (blockType != null ? 9 : 1) * (this.isGreat() ? GREAT_OUTPUT_MULTIPLIER : OUTPUT_MULTIPLIER));
        return result;
    }

    private boolean smeltOnce(RandomSource random) {
        for (int slot = 0; slot < INPUT_SLOTS; slot++) {
            ItemStack input = this.items.get(slot);
            ItemStack result = resultOf(input);
            if (result.isEmpty() || !SlotStorage.fits(this.items, this.outputSlots, result)) continue;

            GolemType type = GolemType.byShardOrBlock(input);
            int perRoll = GolemType.byShardBlock(input) != null ? 9 : 1;
            input.shrink(type.smeltInput());
            SlotStorage.store(this.items, this.outputSlots, result);
            int extra = 0;
            for (int i = 0; i < this.upgradeCount(DepotUpgrade.YIELD); i++) {
                if (random.nextFloat() < DepotUpgrade.YIELD_CHANCE) extra += perRoll;
            }
            if (extra > 0) SlotStorage.store(this.items, this.outputSlots, result.copyWithCount(extra));
            if (!this.voidSlag && random.nextFloat() < SLAG_CHANCE) {
                SlotStorage.store(this.items, this.outputSlots, ShardSmelting.slag());
            }
            return true;
        }
        return false;
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new FoundryMenu(containerId, inventory, this, this.data, this);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.voidSlag = input.getBooleanOr("void_slag", false);
        this.workTimer = input.getIntOr("work_timer", 0);
        this.readiness = null;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putBoolean("void_slag", this.voidSlag);
        output.putInt("work_timer", this.workTimer);
    }
}
