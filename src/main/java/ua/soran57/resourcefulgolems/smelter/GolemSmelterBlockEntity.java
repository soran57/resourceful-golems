package ua.soran57.resourcefulgolems.smelter;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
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
import ua.soran57.resourcefulgolems.machine.MachineBlockEntity;
import ua.soran57.resourcefulgolems.machine.MachineStatus;
import ua.soran57.resourcefulgolems.machine.SlotStorage;
import ua.soran57.resourcefulgolems.registry.ModRegistries;

public class GolemSmelterBlockEntity extends MachineBlockEntity {
    public static final int INPUT = 0;
    public static final int UPGRADE = 1;
    public static final int OUTPUT = 2;
    public static final int SLAG = 3;
    public static final int SLOTS = 4;
    public static final int CAPACITY = 50_000;
    public static final int MAX_INSERT = 800;
    public static final Set<DepotUpgrade> UPGRADES = Set.of(DepotUpgrade.SPEED, DepotUpgrade.YIELD, DepotUpgrade.EFFICIENCY);

    private int progress;
    private int progressTotal;

    public GolemSmelterBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.GOLEM_SMELTER_BE.get(), pos, state,
                new Slots(SLOTS, new int[] {INPUT}, new int[] {OUTPUT, SLAG}, UPGRADE, UPGRADE + 1, UPGRADES), CAPACITY, MAX_INSERT, 0);
    }

    @Override public int progress() { return this.progress; }
    @Override public int progressTotal() { return this.progressTotal; }
    @Override protected boolean acceptsInput(int slot, ItemStack stack) { return GolemType.byShardOrBlock(stack) != null; }

    @Override
    public int fePerTick() {
        return DepotUpgrade.adjustedFe(Config.SMELTER_FE_PER_TICK.getAsInt(), this.upgradeCount(DepotUpgrade.EFFICIENCY));
    }

    @Override
    protected MachineStatus work(ServerLevel level, BlockPos pos) {
        ItemStack input = this.items.get(INPUT);
        GolemType blockType = GolemType.byShardBlock(input);
        GolemType type = blockType != null ? blockType : GolemType.byShard(input);
        if (type == null || input.getCount() < type.smeltInput()) {
            this.progress = 0;
            return MachineStatus.IDLE;
        }

        ItemStack result = type.smeltResult();
        if (blockType != null) result.setCount(Math.min(result.getMaxStackSize(), result.getCount() * 9));
        if (!ShardSmelting.fits(this.items.get(OUTPUT), result)) {
            this.coolDown();
            return MachineStatus.OUTPUT_FULL;
        }
        if (!this.usePower()) {
            this.coolDown();
            return MachineStatus.NO_POWER;
        }

        this.progressTotal = smeltTicks(type, blockType != null, this.upgradeCount(DepotUpgrade.SPEED));
        if (++this.progress >= this.progressTotal) {
            this.progress = 0;
            input.shrink(type.smeltInput());
            for (int i = 0; i < this.upgradeCount(DepotUpgrade.YIELD); i++) {
                if (level.getRandom().nextFloat() < DepotUpgrade.YIELD_CHANCE) {
                    ItemStack bonus = result.copyWithCount(result.getCount() + (blockType != null ? 9 : 1));
                    if (ShardSmelting.fits(this.items.get(OUTPUT), bonus)) result = bonus;
                }
            }
            SlotStorage.store(this.items, new int[] {OUTPUT}, result);
            if (ShardSmelting.rollSlag(level.getRandom())) SlotStorage.store(this.items, new int[] {SLAG}, ShardSmelting.slag());
            this.setChanged();
        }
        return MachineStatus.WORKING;
    }

    public static int smeltTicks(GolemType type, boolean block, int speedUpgrades) {
        double ticks = ShardSmelting.smeltTicks(type) * (block ? 3.5 : 1.0) * Math.pow(DepotUpgrade.SPEED_FACTOR, speedUpgrades);
        return Math.max(10, (int) ticks);
    }

    private void coolDown() {
        if (this.progress > 0) this.progress--;
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new GolemSmelterMenu(containerId, inventory, this, this.data, this);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.progress = input.getIntOr("progress", 0);
        this.progressTotal = input.getIntOr("progress_total", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("progress", this.progress);
        output.putInt("progress_total", this.progressTotal);
    }
}
