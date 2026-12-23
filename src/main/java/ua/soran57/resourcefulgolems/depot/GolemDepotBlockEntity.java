package ua.soran57.resourcefulgolems.depot;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
//? if >=26.3 {
import net.minecraft.util.Prediction;
//?}
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityProcessor;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LightningRodBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import ua.soran57.resourcefulgolems.Config;
import ua.soran57.resourcefulgolems.golem.data.GolemTrait;
import ua.soran57.resourcefulgolems.golem.data.GolemType;
import ua.soran57.resourcefulgolems.golem.ResourceGolem;
import ua.soran57.resourcefulgolems.machine.MachineBlockEntity;
import ua.soran57.resourcefulgolems.machine.MachineStatus;
import ua.soran57.resourcefulgolems.machine.SlotStorage;
import ua.soran57.resourcefulgolems.registry.ModRegistries;

public class GolemDepotBlockEntity extends MachineBlockEntity {
    private static final Logger LOGGER = LogUtils.getLogger();
    public static final int OUTPUT_SLOTS = 9;
    public static final int UPGRADE_SLOTS = 4;
    public static final int TOTAL_SLOTS = OUTPUT_SLOTS + UPGRADE_SLOTS;
    public static final int MAX_SYNCED_OCCUPANTS = 16;
    public static final int DATA_HEADER = 5;
    public static final int EXTRA_DATA = DATA_HEADER + MAX_SYNCED_OCCUPANTS;
    public static final Set<DepotUpgrade> UPGRADES = Set.of(DepotUpgrade.values());

    private static final List<String> IGNORED_TAGS = List.of(
            "Air", "Brain", "DeathTime", "fall_distance", "FallFlying", "Fire", "HurtTime",
            "Motion", "OnGround", "PortalCooldown", "Pos", "Rotation", "Passengers", "leash", "UUID");

    private final List<Occupant> occupants = new ArrayList<>();
    private boolean outputFull;
    private int rodBoost;

    public GolemDepotBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.GOLEM_DEPOT_BE.get(), pos, state,
                new Slots(TOTAL_SLOTS, new int[0], SlotStorage.range(0, OUTPUT_SLOTS), OUTPUT_SLOTS, TOTAL_SLOTS, UPGRADES), 0, 0, 0);
    }

    @Override
    public int progress() {
        int best = 0;
        for (Occupant occupant : this.occupants) best = Math.max(best, this.percentDone(occupant));
        return best;
    }

    @Override public int progressTotal() { return 100; }
    @Override public int fePerTick() { return 0; }
    @Override protected int extraDataCount() { return EXTRA_DATA; }
    @Override protected boolean acceptsInput(int slot, ItemStack stack) { return false; }
    @Override protected int[] automaticSlots(Direction side) { return this.outputSlots; }

    @Override
    protected int extraData(int index) {
        return switch (index) {
            case 0 -> this.occupants.size();
            case 1 -> this.maxOccupants();
            case 2 -> this.tier().level();
            case 3 -> this.maxUpgrades();
            case 4 -> this.rodBoost;
            default -> {
                int i = index - DATA_HEADER;
                if (i >= this.occupants.size()) yield -1;
                Occupant occupant = this.occupants.get(i);
                yield this.percentDone(occupant) << 8 | occupant.golemType().ordinal();
            }
        };
    }

    private int percentDone(Occupant occupant) {
        int need = this.workTicksFor(occupant.golemType(), occupant.speedFactor, occupant.has(GolemTrait.CONDUCTIVE));
        return Math.min(100, (int) (occupant.ticksInside * 100L / Math.max(1, need)));
    }

    public DepotTier tier() {
        return this.getBlockState().getBlock() instanceof GolemDepotBlock db ? db.tier() : DepotTier.COPPER;
    }

    public boolean isFull() { return this.occupants.size() >= this.maxOccupants(); }
    public int getRodBoost() { return this.rodBoost; }

    public int maxOccupants() {
        return this.tier().baseOccupants() + this.upgradeCount(DepotUpgrade.CAPACITY);
    }

    @Override
    public int maxUpgrades() {
        return this.tier().maxUpgrades();
    }

    public int totalUpgrades() {
        return this.upgrades.total();
    }

    public boolean installUpgrade(DepotUpgrade upgrade) {
        if (this.totalUpgrades() >= this.maxUpgrades() || this.upgradeCount(upgrade) >= upgrade.maxCount()) {
            return false;
        }
        for (int i = OUTPUT_SLOTS; i < TOTAL_SLOTS; i++) {
            ItemStack existing = this.items.get(i);
            if (existing.isEmpty()) {
                this.items.set(i, new ItemStack(upgrade.item(), 1));
                this.setChanged();
                return true;
            }
            if (existing.is(upgrade.item()) && existing.getCount() < existing.getMaxStackSize()) {
                existing.grow(1);
                this.setChanged();
                return true;
            }
        }
        return false;
    }

    private int workTicksFor(GolemType type, double golemFactor, boolean conductive) {
        double rodMult = switch (conductive ? this.rodBoost : 0) {
            case 2 -> 0.5;
            case 1 -> 0.85;
            default -> 1.0;
        };
        double effMult = Math.pow(0.92, this.upgradeCount(DepotUpgrade.EFFICIENCY));
        double ticks = Config.DEPOT_WORK_TICKS.getAsInt()
                * type.workTimeMultiplier()
                * this.tier().workTimeFactor()
                * golemFactor
                * rodMult
                * effMult
                * Math.pow(DepotUpgrade.SPEED_FACTOR, this.upgradeCount(DepotUpgrade.SPEED));
        return Math.max(20, (int) ticks);
    }

    public int workTicksFor(GolemType type) {
        return this.workTicksFor(type, 1.0, type.has(GolemTrait.CONDUCTIVE));
    }

    public List<String> describeOccupants() {
        List<String> lines = new ArrayList<>();
        for (Occupant occupant : this.occupants) {
            lines.add(occupant.golemType().id() + ":" + this.percentDone(occupant));
        }
        return lines;
    }

    public int getOccupantCount() { return this.occupants.size(); }

    public boolean releaseOccupantAt(int index, GolemType expected) {
        if (this.level == null) return false;
        if (index >= this.occupants.size() || this.occupants.get(index).golemType() != expected) {
            index = 0;
            while (index < this.occupants.size() && this.occupants.get(index).golemType() != expected) index++;
            if (index == this.occupants.size()) return true;
        }
        BlockPos exit = findExitSpot(this.level, this.worldPosition);
        if (exit == null) return false;
        if (this.release(this.level, this.worldPosition, this.occupants.get(index), exit)) {
            this.occupants.remove(index);
            this.syncBlockState(this.level, this.worldPosition, this.getBlockState());
            this.setChanged();
            return true;
        }
        return false;
    }

    public boolean greasesGolems() {
        return this.tier() == DepotTier.DIAMOND || this.upgradeCount(DepotUpgrade.LUBRICATOR) > 0;
    }

    public boolean tryAddOccupant(ResourceGolem golem) {
        if (this.isFull() || this.level == null) {
            return false;
        }
        if (this.greasesGolems()) golem.grease(golem.getAdditive());
        double factor = golem.getWorkSpeedFactor();
        golem.stopRiding();
        golem.ejectPassengers();
        golem.dropLeash();
        this.occupants.add(new Occupant(capture(golem), 0, false, factor));
        this.level.playSound(null, this.worldPosition, SoundEvents.COPPER_DOOR_CLOSE, SoundSource.BLOCKS, 0.8F, 1.2F);
        golem.discard();
        this.syncBlockState(this.level, this.worldPosition, this.getBlockState());
        this.setChanged();
        return true;
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state) {
        this.rodBoost = 0;
        if (Config.LIGHTNING_ROD_SYNERGY.getAsBoolean() && level.getBlockState(pos.above()).getBlock() instanceof LightningRodBlock) {
            this.rodBoost = level.isThundering() ? 2 : 1;
            if (this.rodBoost == 2 && level.getGameTime() % 15 == 0) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 1.4, pos.getZ() + 0.5, 3, 0.25, 0.2, 0.25, 0.04);
            }
        }
        super.tick(level, pos, state);
        this.syncBlockState(level, pos, this.getBlockState());
    }

    @Override
    protected MachineStatus work(ServerLevel level, BlockPos pos) {
        if (this.occupants.isEmpty()) {
            this.outputFull = false;
            return MachineStatus.NO_GOLEMS;
        }
        boolean changed = false;
        boolean anyFull = false;
        int coolant = this.upgradeCount(DepotUpgrade.COOLANT);
        int yield = this.upgradeCount(DepotUpgrade.YIELD);
        Iterator<Occupant> it = this.occupants.iterator();
        while (it.hasNext()) {
            Occupant occupant = it.next();
            occupant.restTicks += 1 + coolant;
            occupant.ticksInside++;
            int need = this.workTicksFor(occupant.golemType(), occupant.speedFactor, occupant.has(GolemTrait.CONDUCTIVE));
            if (occupant.ticksInside < need) {
                continue;
            }
            if (!occupant.worked) {
                int shards = occupant.has(GolemTrait.LUCKY) && level.getRandom().nextFloat() < GolemTrait.LUCKY_CHANCE ? 2 : 1;
                for (int i = 0; i < yield; i++) {
                    if (level.getRandom().nextFloat() < DepotUpgrade.YIELD_CHANCE) {
                        shards++;
                    }
                }
                ItemStack produced = new ItemStack(occupant.golemType().shard(), shards);
                if (!SlotStorage.fits(this.items, this.outputSlots, produced)) {
                    occupant.ticksInside = need;
                    anyFull = true;
                    continue;
                }
                SlotStorage.store(this.items, this.outputSlots, produced);
                occupant.worked = true;
                changed = true;
            }
            BlockPos exit = findExitSpot(level, pos);
            if (exit != null && this.release(level, pos, occupant, exit)) {
                it.remove();
                changed = true;
            }
        }

        if (this.outputFull != anyFull) {
            this.outputFull = anyFull;
            changed = true;
        }
        if (changed) this.setChanged();
        else this.markForSaving();
        return anyFull ? MachineStatus.OUTPUT_FULL : MachineStatus.WORKING;
    }

    private void syncBlockState(Level level, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof GolemDepotBlock)) return;
        boolean occ = !this.occupants.isEmpty();
        if (state.getValue(GolemDepotBlock.OCCUPIED) != occ || state.getValue(GolemDepotBlock.FULL) != this.outputFull) {
            level.setBlock(pos, state.setValue(GolemDepotBlock.OCCUPIED, occ).setValue(GolemDepotBlock.FULL, this.outputFull), 3);
        }
    }

    private boolean release(Level level, BlockPos pos, Occupant occupant, BlockPos at) {
        CompoundTag tag = occupant.entityData.copyTagWithoutId();
        IGNORED_TAGS.forEach(tag::remove);
        tag.putInt("forge_cooldown", Math.max(0, tag.getIntOr("forge_cooldown", 0) - occupant.restTicks));
        Entity entity = EntityType.loadEntityRecursive(occupant.entityData.type(), tag, level, EntitySpawnReason.LOAD, EntityProcessor.NOP);
        if (entity == null) {
            LOGGER.warn("Depot at {} could not recreate a {} golem, dropping its statue instead", pos, occupant.golemType().id());
            Containers.dropItemStack(level, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, new ItemStack(occupant.golemType().statue()));
            return true;
        }
        entity.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
        if (entity instanceof ResourceGolem golem) {
            golem.onReleasedFromDepot(pos);
            if (this.rodBoost == 2 && golem.has(GolemTrait.CONDUCTIVE)) {
                golem.setSuperchargedTicks(Math.max(golem.getSuperchargedTicks(), 1200));
            }
        }
        level.playSound(null, pos, SoundEvents.COPPER_DOOR_OPEN, SoundSource.BLOCKS, 0.8F, 1.2F);
        return level.addFreshEntity(entity);
    }

    private static @Nullable BlockPos findExitSpot(Level level, BlockPos pos) {
        for (Direction dir : new Direction[] {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.UP}) {
            BlockPos candidate = pos.relative(dir);
            if (level.getBlockState(candidate).getCollisionShape(level, candidate).isEmpty()
                    && level.getBlockState(candidate.above()).getCollisionShape(level, candidate.above()).isEmpty()) {
                return candidate;
            }
        }
        return null;
    }

    private void releaseAll() {
        if (this.level == null) return;
        BlockPos exit = findExitSpot(this.level, this.worldPosition);
        for (Occupant occupant : this.occupants) {
            this.release(this.level, this.worldPosition, occupant, exit != null ? exit : this.worldPosition);
        }
        this.occupants.clear();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        this.releaseAll();
    }

    public void giveContentsTo(Player player) {
        for (int i = 0; i < OUTPUT_SLOTS; i++) {
            ItemStack stack = this.items.get(i);
            if (!stack.isEmpty()) {
//? if >=26.3 {
                player.getInventory().placeItemBackInInventory(stack.copy(), Prediction.SERVER_ONLY);
//?} else {
                /*player.getInventory().placeItemBackInInventory(stack.copy());
*///?}
                this.items.set(i, ItemStack.EMPTY);
            }
        }
        this.outputFull = false;
        this.setChanged();
    }

    private static TypedEntityData<EntityType<?>> capture(Entity entity) {
        try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(entity.problemPath(), LOGGER)) {
            TagValueOutput output = TagValueOutput.createWithContext(reporter, entity.registryAccess());
            entity.save(output);
            return TypedEntityData.of(entity.getType(), output.buildResult());
        }
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new GolemDepotMenu(containerId, inventory, this, this.data, this);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.occupants.clear();
        input.read("golems", Occupant.CODEC.listOf()).orElse(List.of()).forEach(this.occupants::add);
        this.outputFull = input.getBooleanOr("output_full", false);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("golems", Occupant.CODEC.listOf(), List.copyOf(this.occupants));
        output.putBoolean("output_full", this.outputFull);
    }

    @Override
    public boolean isEmpty() {
        for (int slot : this.outputSlots) {
            if (!this.items.get(slot).isEmpty()) return false;
        }
        return true;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return super.canPlaceItem(slot, stack) && stack.getItem() instanceof DepotUpgradeItem up
                && this.totalUpgrades() < this.maxUpgrades() && this.upgradeCount(up.upgrade()) < up.upgrade().maxCount();
    }

    static final class Occupant {
        static final Codec<Occupant> CODEC = RecordCodecBuilder.create(i -> i.group(
                TypedEntityData.codec(EntityType.CODEC).fieldOf("entity_data").forGetter(o -> o.entityData),
                Codec.INT.fieldOf("ticks_inside").forGetter(o -> o.ticksInside),
                Codec.BOOL.optionalFieldOf("worked", false).forGetter(o -> o.worked),
                Codec.DOUBLE.optionalFieldOf("speed_factor", 1.0).forGetter(o -> o.speedFactor),
                Codec.INT.optionalFieldOf("cool_bonus", 0).forGetter(o -> o.restTicks)
        ).apply(i, Occupant::new));

        final TypedEntityData<EntityType<?>> entityData;
        int ticksInside;
        boolean worked;
        final double speedFactor;
        int restTicks;
        private final GolemType golemType;
        private final @Nullable GolemTrait additive;

        Occupant(TypedEntityData<EntityType<?>> entityData, int ticksInside, boolean worked, double speedFactor) {
            this(entityData, ticksInside, worked, speedFactor, 0);
        }

        Occupant(TypedEntityData<EntityType<?>> entityData, int ticksInside, boolean worked, double speedFactor, int restTicks) {
            this.entityData = entityData;
            this.ticksInside = ticksInside;
            this.worked = worked;
            this.speedFactor = speedFactor;
            this.restTicks = restTicks;
            CompoundTag tag = entityData.copyTagWithoutId();
            this.golemType = GolemType.byId(tag.getStringOr("golem_type", GolemType.IRON.id()));
            this.additive = GolemTrait.byId(tag.getStringOr("additive", ""));
        }

        boolean has(GolemTrait trait) { return this.golemType.has(trait) || this.additive == trait; }

        GolemType golemType() {
            return this.golemType;
        }
    }
}
