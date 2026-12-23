package ua.soran57.resourcefulgolems.golemforge;

import java.util.Optional;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import ua.soran57.resourcefulgolems.golem.GolemStatueItem;
import ua.soran57.resourcefulgolems.golem.data.GolemType;
import ua.soran57.resourcefulgolems.machine.MachineBlockEntity;
import ua.soran57.resourcefulgolems.machine.MachineStatus;
import ua.soran57.resourcefulgolems.machine.SlotStorage;
import ua.soran57.resourcefulgolems.registry.ModRegistries;

public class AutoForgeBlockEntity extends MachineBlockEntity {
    public static final int PARENT_A = 0;
    public static final int PARENT_B = 1;
    public static final int CATALYST = 2;
    public static final int OUTPUT = 3;
    public static final int UPGRADE = 4;
    public static final int SLOTS = 5;
    public static final int CAPACITY = 100_000;
    public static final int MAX_INSERT = 800;
    public static final int FUSE_TICKS = 600;
    public static final int EXTRA_DATA = 2;
    public static final Set<DepotUpgrade> UPGRADES = Set.of(DepotUpgrade.SPEED, DepotUpgrade.EFFICIENCY);

    private final PityCounter pity = new PityCounter();
    private int progress;
    private int chancePercent;
    private int recipeNumber;

    public AutoForgeBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.AUTO_FORGE_BE.get(), pos, state,
                new Slots(SLOTS, new int[] {CATALYST}, new int[] {OUTPUT}, UPGRADE, UPGRADE + 1, UPGRADES), CAPACITY, MAX_INSERT, 0);
    }

    @Override public int progress() { return this.progress; }
    @Override public int progressTotal() { return Math.max(40, (int) (FUSE_TICKS * Math.pow(DepotUpgrade.SPEED_FACTOR, this.upgradeCount(DepotUpgrade.SPEED)))); }
    @Override protected int extraDataCount() { return EXTRA_DATA; }
    @Override protected int extraData(int index) { return index == 0 ? this.chancePercent : this.recipeNumber; }
    @Override protected boolean acceptsInput(int slot, ItemStack stack) { return ForgeRecipe.isCatalyst(stack); }
    public int getChancePercent() { return this.chancePercent; }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == PARENT_A || slot == PARENT_B) return stack.getItem() instanceof GolemStatueItem;
        return super.canPlaceItem(slot, stack);
    }

    @Override
    public int fePerTick() {
        return DepotUpgrade.adjustedFe(Config.AUTO_FORGE_FE_PER_TICK.getAsInt(), this.upgradeCount(DepotUpgrade.EFFICIENCY));
    }

    @Override
    protected MachineStatus work(ServerLevel level, BlockPos pos) {
        GolemType a = GolemType.byStatue(this.items.get(PARENT_A));
        GolemType b = GolemType.byStatue(this.items.get(PARENT_B));
        ItemStack catalyst = this.items.get(CATALYST);
        Optional<ForgeRecipe> found = a != null && b != null && !catalyst.isEmpty() ? ForgeRecipe.find(a, b, catalyst) : Optional.empty();
        if (found.isEmpty()) {
            this.chancePercent = 0;
            this.recipeNumber = 0;
            this.progress = 0;
            return MachineStatus.IDLE;
        }

        ForgeRecipe recipe = found.get();
        double chance = Math.min(1.0, recipe.chance() * Config.FORGE_CHANCE_MULTIPLIER.getAsDouble()
                + this.pity.fails(recipe) * Config.FORGE_FAILURE_BONUS.getAsDouble()
                + this.upgradeCount(DepotUpgrade.EFFICIENCY) * DepotUpgrade.FORGE_CHANCE_BONUS);
        this.chancePercent = (int) Math.round(chance * 100.0);
        this.recipeNumber = ForgeRecipe.all().indexOf(recipe) + 1;
        int cost = recipe.autoForgeCatalysts();
        if (catalyst.getCount() < cost) return MachineStatus.NEED_CATALYST;
        if (!recipe.allows(level, pos)) {
            return MachineStatus.WRONG_PLACE;
        }
        ItemStack child = new ItemStack(recipe.result().statue());
        if (!SlotStorage.fits(this.items, this.outputSlots, child)) return MachineStatus.OUTPUT_FULL;
        if (!this.usePower()) return MachineStatus.NO_POWER;

        if (++this.progress >= this.progressTotal()) {
            this.progress = 0;
            if (level.getRandom().nextDouble() < chance) {
                catalyst.shrink(cost);
                this.pity.reset(recipe);
                SlotStorage.store(this.items, this.outputSlots, child);
                level.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 0.8F, 1.2F);
            } else {
                if (recipe.losesCatalyst()) catalyst.shrink(cost);
                this.pity.add(recipe);
                level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 1.3F);
            }
            this.setChanged();
        }
        return MachineStatus.WORKING;
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new AutoForgeMenu(containerId, inventory, this, this.data, this);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.progress = input.getIntOr("progress", 0);
        this.pity.load(input);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("progress", this.progress);
        this.pity.save(output);
    }
}
