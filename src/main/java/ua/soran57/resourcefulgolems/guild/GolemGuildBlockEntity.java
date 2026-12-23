package ua.soran57.resourcefulgolems.guild;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
//? if >=26.3 {
import net.minecraft.util.Prediction;
//?}
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LightningRodBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.Config;
import ua.soran57.resourcefulgolems.depot.DepotTier;
import ua.soran57.resourcefulgolems.depot.DepotUpgrade;
import ua.soran57.resourcefulgolems.depot.GolemDepotBlock;
import ua.soran57.resourcefulgolems.golem.data.GolemTrait;
import ua.soran57.resourcefulgolems.golem.data.GolemType;
import ua.soran57.resourcefulgolems.machine.Blueprint;
import ua.soran57.resourcefulgolems.machine.MachineBlock;
import ua.soran57.resourcefulgolems.machine.MachineStatus;
import ua.soran57.resourcefulgolems.machine.MultiblockBlockEntity;
import ua.soran57.resourcefulgolems.machine.SlotStorage;
import ua.soran57.resourcefulgolems.registry.ModRegistries;

public class GolemGuildBlockEntity extends MultiblockBlockEntity {
    public static final int OUTPUT_SLOTS = 18;
    public static final int UPGRADE_SLOTS = 4;
    public static final int SLOTS = OUTPUT_SLOTS + UPGRADE_SLOTS;
    public static final int BASE_GOLEMS = 16;
    public static final int MAX_GOLEMS = 32;
    public static final int CAPACITY = 300_000;
    public static final int MAX_INSERT = 4_000;
    private static final int MIN_TICKS = 20;
    public static final int DATA_HEADER = 4;
    public static final int EXTRA_DATA = DATA_HEADER + MAX_GOLEMS;
    public static final Set<DepotUpgrade> UPGRADES = Set.of(DepotUpgrade.SPEED, DepotUpgrade.YIELD, DepotUpgrade.CAPACITY, DepotUpgrade.EFFICIENCY);

    private static final class Worker {
        private final GolemType type;
        private final ItemStack statue;
        private int ticks;
        private boolean waiting;

        Worker(GolemType type, ItemStack statue, int ticks) {
            this.type = type;
            this.statue = statue;
            this.ticks = ticks;
        }
    }

    private final List<Worker> golems = new ArrayList<>();
    private DepotTier tier = DepotTier.COPPER;
    private boolean compactBlocks;
    private int rodBoost;

    public GolemGuildBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.GOLEM_GUILD_BE.get(), pos, state,
                new Slots(SLOTS, new int[0], SlotStorage.range(0, OUTPUT_SLOTS), OUTPUT_SLOTS, SLOTS, UPGRADES), CAPACITY, MAX_INSERT, List.of(Blueprint.GUILD));
    }

    @Override public int progress() { return this.golems.stream().filter(golem -> !golem.waiting).mapToInt(this::percentDone).max().orElse(0); }
    @Override public int progressTotal() { return 100; }
    @Override protected int extraDataCount() { return EXTRA_DATA; }
    @Override protected boolean acceptsInput(int slot, ItemStack stack) { return false; }
    @Override public Component incompleteMessage(int missing) { return Component.translatable("message.resourcefulgolems.guild.incomplete", missing); }

    @Override
    protected int extraData(int index) {
        return switch (index) {
            case 0 -> this.golems.size();
            case 1 -> this.maxGolems();
            case 2 -> this.compactBlocks ? 1 : 0;
            case 3 -> this.rodBoost;
            default -> index - DATA_HEADER < this.golems.size() ? this.describe(this.golems.get(index - DATA_HEADER)) : -1;
        };
    }

    private int describe(Worker golem) { return golem.type.ordinal() * 128 + this.percentDone(golem); }
    private int percentDone(Worker golem) { return Math.min(100, golem.ticks * 100 / this.ticksFor(golem.type)); }

    public int getGolemCount() { return this.golems.size(); }
    public boolean isCompactBlocks() { return this.compactBlocks; }
    public int getRodBoost() { return this.rodBoost; }

    public int maxGolems() {
        return Math.min(MAX_GOLEMS, BASE_GOLEMS + this.upgradeCount(DepotUpgrade.CAPACITY) * 4);
    }

    @Override
    public int fePerTick() {
        int working = 0;
        for (Worker golem : this.golems) if (!golem.waiting) working++;
        return DepotUpgrade.adjustedFe(Config.GUILD_FE_PER_GOLEM.getAsInt() * working, this.upgradeCount(DepotUpgrade.EFFICIENCY));
    }

    public int ticksFor(GolemType type) {
        double rodMult = switch (type.has(GolemTrait.CONDUCTIVE) ? this.rodBoost : 0) {
            case 2 -> 0.5;
            case 1 -> 0.85;
            default -> 1.0;
        };
        return Math.max(MIN_TICKS, (int) (Config.DEPOT_WORK_TICKS.getAsInt() * Config.GUILD_WORK_TIME_MULTIPLIER.getAsDouble()
                * type.workTimeMultiplier() * this.tier.workTimeFactor() * rodMult
                * Math.pow(DepotUpgrade.SPEED_FACTOR, this.upgradeCount(DepotUpgrade.SPEED))));
    }

    public boolean addGolem(GolemType type) {
        return this.addGolem(new ItemStack(type.statue()));
    }

    public boolean addGolem(ItemStack statue) {
        GolemType type = GolemType.byStatue(statue);
        if (type == null || this.golems.size() >= this.maxGolems()) return false;
        this.golems.add(new Worker(type, statue.copyWithCount(1), 0));
        this.setChanged();
        return true;
    }

    public boolean extractGolemAt(int index, GolemType expected, Player player) {
        if (this.level == null || index < 0 || index >= this.golems.size() || this.golems.get(index).type != expected) return false;
        ItemStack statue = this.golems.remove(index).statue;
//? if >=26.3 {
        player.getInventory().placeItemBackInInventory(statue.copy(), Prediction.SERVER_ONLY);
//?} else {
        /*player.getInventory().placeItemBackInInventory(statue.copy());
*///?}
        this.level.playSound(null, this.worldPosition, SoundEvents.COPPER_DOOR_OPEN, SoundSource.BLOCKS, 0.7F, 1.3F);
        this.setChanged();
        return true;
    }

    public void toggleCompact() {
        this.compactBlocks = !this.compactBlocks;
        this.markForSaving();
    }

    private void returnExtraGolems(Level level) {
        while (this.golems.size() > this.maxGolems()) {
            dropStatue(level, this.worldPosition.relative(this.getBlockState().getValue(MachineBlock.FACING)), this.golems.removeLast().statue);
            this.setChanged();
        }
    }

    private static void dropStatue(Level level, BlockPos at, ItemStack statue) {
        Containers.dropItemStack(level, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, statue.copy());
    }

    private boolean hasRoofLightningRod(Level level) {
        if (!Config.LIGHTNING_ROD_SYNERGY.getAsBoolean()) return false;
        BlockPos center = this.structureCenter();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, 4, -1), center.offset(1, 5, 1))) {
            if (level.getBlockState(pos).getBlock() instanceof LightningRodBlock) return true;
        }
        return false;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level != null) {
            for (Worker golem : this.golems) dropStatue(this.level, pos, golem.statue);
            this.golems.clear();
        }
    }

    @Override
    protected void onStructureChecked(ServerLevel level, boolean formed) {
        this.returnExtraGolems(level);
        this.rodBoost = formed && this.hasRoofLightningRod(level) ? (level.isThundering() ? 2 : 1) : 0;
        this.tier = level.getBlockState(this.structureCenter()).getBlock() instanceof GolemDepotBlock depot ? depot.tier() : DepotTier.COPPER;
        for (Worker golem : this.golems) {
            if (golem.waiting) this.finishShift(level, golem);
        }
    }

    @Override
    protected MachineStatus workFormed(ServerLevel level) {
        if (this.rodBoost == 2 && level.getGameTime() % 15 == 0) {
            BlockPos c = this.structureCenter();
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.getX() + 0.5, c.getY() + 2.4, c.getZ() + 0.5, 4, 0.8, 0.2, 0.8, 0.05);
        }
        if (this.golems.isEmpty()) return MachineStatus.NO_GOLEMS;
        if (this.golems.stream().allMatch(golem -> golem.waiting)) return MachineStatus.OUTPUT_FULL;
        if (!this.usePower()) return MachineStatus.NO_POWER;
        for (Worker golem : this.golems) {
            if (!golem.waiting && ++golem.ticks >= this.ticksFor(golem.type)) this.finishShift(level, golem);
        }
        return MachineStatus.WORKING;
    }

    private void finishShift(ServerLevel level, Worker golem) {
        int count = golem.type.has(GolemTrait.LUCKY) && level.getRandom().nextFloat() < GolemTrait.LUCKY_CHANCE ? 2 : 1;
        int yield = this.upgradeCount(DepotUpgrade.YIELD);
        for (int i = 0; i < yield; i++) {
            if (level.getRandom().nextFloat() < DepotUpgrade.YIELD_CHANCE) count++;
        }
        golem.waiting = !this.produce(golem.type, count);
        if (!golem.waiting) {
            golem.ticks = 0;
            this.setChanged();
        }
    }

    private boolean produce(GolemType type, int count) {
        ItemStack shards = new ItemStack(type.shard(), count);
        boolean fits = SlotStorage.fits(this.items, this.outputSlots, shards);
        if (!fits && this.compactBlocks) {
            this.compact(type);
            fits = SlotStorage.fits(this.items, this.outputSlots, shards);
        }
        if (fits) SlotStorage.store(this.items, this.outputSlots, shards);
        if (this.compactBlocks) this.compact(type);
        return fits;
    }

    private void compact(GolemType type) {
        SlotStorage.compact(this.items, this.outputSlots, type.shard(), type.shardBlock().asItem());
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new GolemGuildMenu(id, inv, this, this.data, this);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.golems.clear();
        int[] ticks = input.getIntArray("guild_shifts").orElse(new int[0]);
        List<ItemStack> statues = input.read("guild_statues", ItemStack.OPTIONAL_CODEC.listOf()).orElse(List.of());
        for (String id : input.read("guild_golems", Codec.STRING.listOf()).orElse(List.of())) {
            GolemType type = GolemType.byId(id);
            int i = this.golems.size();
            ItemStack statue = i < statues.size() && GolemType.byStatue(statues.get(i)) == type ? statues.get(i) : new ItemStack(type.statue());
            this.golems.add(new Worker(type, statue, i < ticks.length ? ticks[i] : 0));
        }
        this.compactBlocks = input.getBooleanOr("compact", false);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("guild_golems", Codec.STRING.listOf(), this.golems.stream().map(golem -> golem.type.id()).toList());
        output.store("guild_statues", ItemStack.OPTIONAL_CODEC.listOf(), this.golems.stream().map(golem -> golem.statue).toList());
        output.putIntArray("guild_shifts", this.golems.stream().mapToInt(golem -> golem.ticks).toArray());
        output.putBoolean("compact", this.compactBlocks);
    }
}
