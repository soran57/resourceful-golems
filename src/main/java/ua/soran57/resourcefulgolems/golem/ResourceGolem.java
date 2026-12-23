package ua.soran57.resourcefulgolems.golem;

import java.util.UUID;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.event.EventHooks;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import ua.soran57.resourcefulgolems.Config;
import ua.soran57.resourcefulgolems.depot.GolemDepotBlockEntity;
import ua.soran57.resourcefulgolems.golem.ai.EnterDepotGoal;
import ua.soran57.resourcefulgolems.golem.ai.GatherSourceGoal;
import ua.soran57.resourcefulgolems.golem.ai.StayByForgeGoal;
import ua.soran57.resourcefulgolems.golem.data.GolemTrait;
import ua.soran57.resourcefulgolems.golem.data.GolemType;
import ua.soran57.resourcefulgolems.item.GolemGreaseItem;
import ua.soran57.resourcefulgolems.registry.ModRegistries;

public class ResourceGolem extends AbstractGolem {
    private static final EntityDataAccessor<String> DATA_TYPE = SynchedEntityData.defineId(ResourceGolem.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_WEAR = SynchedEntityData.defineId(ResourceGolem.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_GREASED = SynchedEntityData.defineId(ResourceGolem.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<String> DATA_ADDITIVE = SynchedEntityData.defineId(ResourceGolem.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> DATA_RESTING = SynchedEntityData.defineId(ResourceGolem.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_SUPERCHARGED = SynchedEntityData.defineId(ResourceGolem.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_GATHERED = SynchedEntityData.defineId(ResourceGolem.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_ASLEEP = SynchedEntityData.defineId(ResourceGolem.class, EntityDataSerializers.BOOLEAN);

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int DEPOT_SEARCH_INTERVAL = 100;
    public static final int DEPOT_SEARCH_RADIUS = 10;
    private static final int HOME_RADIUS = 12;
    private static final int WEAR_INTERVAL_MIN = 24000;
    private static final int WEAR_INTERVAL_MAX = 48000;
    public static final int GREASE_TICKS = 72000;
    public static final int SUPERCHARGE_DURATION = 2400;
    private static final int DEPOT_RETRY_TICKS = 200;
    private static final int DEPOT_CHECK_INTERVAL = 20;

    private @Nullable BlockPos depotPos;
    private @Nullable UUID ownerUuid;
    private @Nullable UUID lastLightningUuid;
    private int ticksOutside;
    private int forgeCooldown;
    private int superchargedTicks;
    private int depotSearchCooldown;
    private int depotRetryDelay;
    private @Nullable GolemType cachedType;
    private int wearTimer;
    private int greaseTicks;
    private boolean wild;
    private int passiveTimer;
    private boolean mutatedThisTrip;

    private final AnimationState idleAnimationState = new AnimationState();
    private int idleAnimationStartTick;

    public ResourceGolem(EntityType<? extends ResourceGolem> type, Level level) {
        super(type, level);
        this.setPathfindingMalus(PathType.FIRE_IN_NEIGHBOR, 16.0F);
        this.setPathfindingMalus(PathType.DAMAGING_IN_NEIGHBOR, 16.0F);
        this.setPathfindingMalus(PathType.FIRE, -1.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MOVEMENT_SPEED, 0.22F)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.ARMOR, 2.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.35);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(DATA_TYPE, GolemType.IRON.id());
        entityData.define(DATA_WEAR, JointWear.FRESH.ordinal());
        entityData.define(DATA_GREASED, false);
        entityData.define(DATA_ADDITIVE, "");
        entityData.define(DATA_RESTING, false);
        entityData.define(DATA_SUPERCHARGED, false);
        entityData.define(DATA_GATHERED, false);
        entityData.define(DATA_ASLEEP, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new EnterDepotGoal(this));
        this.goalSelector.addGoal(2, new GatherSourceGoal(this));
        this.goalSelector.addGoal(4, new StayByForgeGoal(this));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    public GolemType getGolemType() {
        GolemType type = this.cachedType;
        if (type == null) {
            type = GolemType.byId(this.entityData.get(DATA_TYPE));
            this.cachedType = type;
        }
        return type;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (DATA_TYPE.equals(accessor)) this.cachedType = null;
    }

    public void setGolemType(GolemType type) {
        this.entityData.set(DATA_TYPE, type.id());
        this.applyTypeAttributes(type);
    }

    private void applyTypeAttributes(GolemType type) {
        AttributeInstance hp = this.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) {
            boolean wasFull = this.getHealth() >= hp.getBaseValue() - 0.5;
            hp.setBaseValue(type.maxHealth());
            if (wasFull || this.getHealth() > type.maxHealth()) {
                this.setHealth((float) type.maxHealth());
            }
        }
        AttributeInstance armor = this.getAttribute(Attributes.ARMOR);
        if (armor != null) {
            armor.setBaseValue(type.armor() + (this.hasFromGrease(GolemTrait.STURDY) ? GolemTrait.STURDY_ARMOR : 0.0));
        }
        AttributeInstance speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.setBaseValue(this.has(GolemTrait.SWIFT) ? 0.30F : 0.22F);
        }
    }

    public JointWear getWear() { return JointWear.byOrdinal(this.entityData.get(DATA_WEAR)); }
    public void setWear(JointWear wear) { this.entityData.set(DATA_WEAR, wear.ordinal()); }
    public boolean isGreased() { return this.entityData.get(DATA_GREASED); }
    public int getGreaseTicks() { return this.greaseTicks; }

    public @Nullable GolemTrait getAdditive() { return GolemTrait.byId(this.entityData.get(DATA_ADDITIVE)); }

    public boolean has(GolemTrait trait) { return this.getGolemType().has(trait) || this.getAdditive() == trait; }

    private boolean hasFromGrease(GolemTrait trait) { return this.getAdditive() == trait && !this.getGolemType().has(trait); }

    public void grease(@Nullable GolemTrait additive) {
        this.setWear(JointWear.FRESH);
        this.setGrease(GREASE_TICKS, additive);
    }

    private void setGrease(int ticks, @Nullable GolemTrait additive) {
        this.greaseTicks = Math.max(0, ticks);
        this.entityData.set(DATA_GREASED, this.greaseTicks > 0);
        this.entityData.set(DATA_ADDITIVE, additive == null || this.greaseTicks == 0 ? "" : additive.id());
        this.applyTypeAttributes(this.getGolemType());
    }

    public boolean isAsleep() { return this.entityData.get(DATA_ASLEEP); }

    public void setAsleep(boolean asleep) {
        this.entityData.set(DATA_ASLEEP, asleep);
        if (asleep) this.getNavigation().stop();
    }

    public boolean isWild() { return this.wild; }
    public void setWild(boolean wild) { this.wild = wild; }

    public void putToSleep(ServerLevel level) {
        ItemStack carried = this.getItemBySlot(EquipmentSlot.MAINHAND);
        if (!carried.isEmpty()) {
            this.spawnAtLocation(level, carried.copy());
            this.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }
        this.spawnAtLocation(level, this.toStatue(this.getHealth()));
        level.sendParticles(ParticleTypes.WAX_ON, this.getX(), this.getY(0.5), this.getZ(), 16, 0.3, 0.4, 0.3, 0.05);
        level.playSound(null, this.blockPosition(), SoundEvents.COPPER_PLACE, SoundSource.NEUTRAL, 1.0F, 0.8F);
        this.discard();
    }

    @Override
    protected boolean isImmobile() {
        return this.isAsleep() || super.isImmobile();
    }

    @Override
    public boolean isPushable() {
        return !this.isAsleep() && super.isPushable();
    }

    @Override
    public boolean removeWhenFarAway(double distanceSqr) {
        return this.wild;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return !this.wild || super.requiresCustomPersistence();
    }

    public int getForgeCooldown() {
        return this.forgeCooldown;
    }

    public void setForgeCooldown(int ticks) {
        this.forgeCooldown = Math.max(0, ticks);
        this.entityData.set(DATA_RESTING, this.forgeCooldown > 0);
    }

    public boolean isResting() {
        return this.entityData.get(DATA_RESTING);
    }

    public int getSuperchargedTicks() {
        return this.superchargedTicks;
    }

    public void setSuperchargedTicks(int ticks) {
        this.superchargedTicks = Math.max(0, ticks);
        this.entityData.set(DATA_SUPERCHARGED, this.superchargedTicks > 0);
    }

    public boolean isSupercharged() {
        return this.entityData.get(DATA_SUPERCHARGED);
    }

    public boolean hasGatheredShard() {
        return this.entityData.get(DATA_GATHERED);
    }

    public void setGatheredShard(boolean gathered) {
        this.entityData.set(DATA_GATHERED, gathered);
    }

    public @Nullable UUID getOwnerUuid() {
        return this.ownerUuid;
    }

    public void setOwnerUuid(@Nullable UUID owner) {
        this.ownerUuid = owner;
        if (owner != null) this.wild = false;
    }

    public boolean isOwnedByOrUnowned(Player player) {
        return this.ownerUuid == null || this.ownerUuid.equals(player.getUUID()) || player.isCreative();
    }

    public double getWorkSpeedFactor() {
        double grease = this.hasFromGrease(GolemTrait.DILIGENT) ? GolemTrait.DILIGENT_FACTOR : 1.0;
        double charge = this.getSuperchargedTicks() > 0 ? 0.5 : 1.0;
        double source = this.hasGatheredShard() ? 0.75 : Config.NO_SOURCE_PENALTY.getAsDouble();
        return this.getWear().shiftFactor() * grease * charge * source;
    }

    public @Nullable BlockPos getDepotPos() {
        return this.depotPos;
    }

    @Override
    protected Component getTypeName() {
        return Component.translatable("entity.resourcefulgolems.resource_golem." + this.getGolemType().id());
    }

    @Override
    public boolean fireImmune() {
        return this.has(GolemTrait.FIREPROOF) || super.fireImmune();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (this.getGolemType().immunities().stream().anyMatch(immunity -> immunity.blocks(source))) {
            return false;
        }
        if (Config.GOLEMS_PROTECTED_FROM_MONSTERS.getAsBoolean() && source.getEntity() instanceof Enemy) {
            amount *= 0.25F;
        }
        return super.hurtServer(level, source, amount);
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        if (this.getGolemType().immunities().stream().anyMatch(immunity -> immunity.blocks(effect))) {
            return false;
        }
        return super.canBeAffected(effect);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (this.isAsleep()) return this.tryWake(player, hand, stack);
        if (stack.isEmpty()) {
            return super.mobInteract(player, hand);
        }

        if (stack.is(ModRegistries.GOLEM_GREASE.get())) {
            GolemTrait additive = GolemGreaseItem.additive(stack);
            if (this.isGreased() && this.getAdditive() == additive && this.getWear() == JointWear.FRESH
                    && (this.level().isClientSide() || this.greaseTicks > GREASE_TICKS * 9 / 10)) {
                return this.level().isClientSide() ? InteractionResult.SUCCESS : InteractionResult.PASS;
            }
            if (this.level() instanceof ServerLevel sl) {
                this.grease(additive);
                stack.consume(1, player);
                sl.sendParticles(ParticleTypes.WAX_ON, this.getX(), this.getY(0.5), this.getZ(), 10, 0.25, 0.3, 0.25, 0.05);
                sl.playSound(null, this.blockPosition(), SoundEvents.HONEY_BLOCK_PLACE, SoundSource.NEUTRAL, 1.0F, 1.1F);
                player.sendOverlayMessage(additive == null ? Component.translatable("message.resourcefulgolems.golem.greased")
                        : Component.translatable("message.resourcefulgolems.golem.greased_with", additive.describe()));
            }
            return InteractionResult.SUCCESS;
        }

        if (this.getHealth() < this.getMaxHealth()
                && (stack.is(this.getGolemType().shard()) || stack.is(Items.IRON_INGOT) || stack.is(ModRegistries.GOLEM_SLAG.get()))) {
            if (this.level() instanceof ServerLevel sl) {
                this.heal(Math.max(6.0F, this.getMaxHealth() * 0.35F));
                stack.consume(1, player);
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY(0.6), this.getZ(), 8, 0.25, 0.25, 0.25, 0.0);
                sl.playSound(null, this.blockPosition(), SoundEvents.IRON_GOLEM_REPAIR, SoundSource.NEUTRAL, 0.8F, 1.2F);
            }
            return InteractionResult.SUCCESS;
        }

        if (this.getForgeCooldown() > 0
                && (stack.is(ModRegistries.GOLEM_SLAG.get()) || stack.is(Items.ICE) || stack.is(Items.PACKED_ICE) || stack.is(Items.BLUE_ICE))) {
            if (this.level() instanceof ServerLevel sl) {
                int cut = stack.is(Items.BLUE_ICE) ? this.getForgeCooldown() : stack.is(Items.PACKED_ICE) ? 1200 : 600;
                this.setForgeCooldown(this.getForgeCooldown() - cut);
                stack.consume(1, player);
                sl.sendParticles(ParticleTypes.SNOWFLAKE, this.getX(), this.getY(0.6), this.getZ(), 10, 0.25, 0.3, 0.25, 0.05);
                sl.playSound(null, this.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, 0.6F, 1.4F);
                player.sendOverlayMessage(Component.translatable("message.resourcefulgolems.golem.cooled", this.getForgeCooldown() / 20));
            }
            return InteractionResult.SUCCESS;
        }

        return super.mobInteract(player, hand);
    }

    private InteractionResult tryWake(Player player, InteractionHand hand, ItemStack stack) {
        boolean wrench = stack.is(ModRegistries.GOLEM_WRENCH.get());
        if (stack.is(ModRegistries.GOLEM_CAPSULE.get()) || wrench && player.isSecondaryUseActive()) return InteractionResult.PASS;
        if (!wrench || !this.isOwnedByOrUnowned(player)) {
            if (!this.level().isClientSide()) {
                player.sendOverlayMessage(Component.translatable(this.isOwnedByOrUnowned(player)
                        ? "message.resourcefulgolems.golem.asleep" : "message.resourcefulgolems.not_owner"));
            }
            return InteractionResult.SUCCESS;
        }
        if (this.level() instanceof ServerLevel level) {
            this.setAsleep(false);
            if (this.ownerUuid == null) this.setOwnerUuid(player.getUUID());
            level.sendParticles(ParticleTypes.WAX_ON, this.getX(), this.getY(0.5), this.getZ(), 20, 0.3, 0.4, 0.3, 0.05);
            level.playSound(null, this.blockPosition(), SoundEvents.SMITHING_TABLE_USE, SoundSource.NEUTRAL, 1.0F, 1.1F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void thunderHit(ServerLevel level, LightningBolt lightningBolt) {
        if (!lightningBolt.getUUID().equals(this.lastLightningUuid)) {
            this.lastLightningUuid = lightningBolt.getUUID();
            if (!this.has(GolemTrait.CONDUCTIVE)) return;
            this.setForgeCooldown(0);
            this.setSuperchargedTicks(SUPERCHARGE_DURATION);
            this.heal(this.getMaxHealth());
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY(0.6), this.getZ(), 24, 0.4, 0.5, 0.4, 0.2);
            level.playSound(null, this.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.NEUTRAL, 0.5F, 1.5F);
        }
    }

    public AnimationState getIdleAnimationState() {
        return this.idleAnimationState;
    }

    public boolean wantsToEnterDepot() {
        return this.depotPos != null && this.depotRetryDelay <= 0
                && (this.hasGatheredShard() || this.ticksOutside >= Config.GOLEM_OUTSIDE_TICKS.getAsInt());
    }

    public void postponeEnteringDepot() {
        this.depotRetryDelay = DEPOT_RETRY_TICKS;
        if (this.level() instanceof ServerLevel level) this.findDepot(level);
    }

    public void onReleasedFromDepot(BlockPos depot) {
        this.wild = false;
        this.depotPos = depot.immutable();
        this.ticksOutside = 0;
        this.depotRetryDelay = 0;
        this.mutatedThisTrip = false;
        this.setGatheredShard(false);
        this.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        this.setHomeTo(this.depotPos, HOME_RADIUS);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        this.ticksOutside++;
        if (this.depotRetryDelay > 0) this.depotRetryDelay--;

        int cd = this.getForgeCooldown();
        if (cd > 0) {
            this.setForgeCooldown(cd - 1);
        }
        int sc = this.getSuperchargedTicks();
        if (sc > 0) {
            this.setSuperchargedTicks(sc - 1);
            if (sc % 10 == 0) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY(0.6), this.getZ(), 2, 0.25, 0.3, 0.25, 0.05);
            }
        }

        if (this.greaseTicks > 0) {
            if (--this.greaseTicks == 0) this.setGrease(0, null);
        } else if (Config.GOLEMS_WEAR_OUT.getAsBoolean() && this.getWear() != JointWear.SEIZED) {
            if (this.wearTimer <= 0) {
                this.wearTimer = this.random.nextInt(WEAR_INTERVAL_MIN, WEAR_INTERVAL_MAX);
            } else if (--this.wearTimer == 0) {
                this.setWear(this.getWear().next());
            }
        }

        if (++this.passiveTimer >= 40) {
            this.passiveTimer = 0;
            this.runPassiveAbility(level);
            if (this.hasGatheredShard() && !this.mutatedThisTrip && BlockMutation.tryMutate(level, this)) {
                this.mutatedThisTrip = true;
            }
        }

        if (this.depotPos != null && this.tickCount % DEPOT_CHECK_INTERVAL == 0 && level.isLoaded(this.depotPos)
                && !(level.getBlockEntity(this.depotPos) instanceof GolemDepotBlockEntity)) {
            this.depotPos = null;
            this.clearHome();
        }

        if (this.depotPos == null && --this.depotSearchCooldown <= 0) {
            this.depotSearchCooldown = DEPOT_SEARCH_INTERVAL;
            this.findDepot(level);
        }
    }

    private void runPassiveAbility(ServerLevel level) {
        GolemAura aura = this.getGolemType().aura();
        if (aura != null) aura.apply(level, this);
        if (this.has(GolemTrait.SELF_REPAIR)) this.heal(0.5F);
        if (this.has(GolemTrait.HOP) && this.onGround() && this.random.nextFloat() < 0.35F) this.getJumpControl().jump();
        if (this.has(GolemTrait.HOT)) this.scatter(level, ParticleTypes.SMALL_FLAME, 1, 0.01);
        if (this.has(GolemTrait.SPARK)) this.scatter(level, ParticleTypes.ELECTRIC_SPARK, 2, 0.02);
        if (this.has(GolemTrait.ECHO)) this.scatter(level, ParticleTypes.SCULK_SOUL, 1, 0.01);
        if (this.has(GolemTrait.CHIME) && this.random.nextFloat() < 0.15F) this.chime(level);
        if (this.has(GolemTrait.COOLS_LAVA) && this.random.nextFloat() < 0.1F && EventHooks.canEntityGrief(level, this)) this.coolLava(level);
    }

    private void scatter(ServerLevel level, ParticleOptions particle, int count, double speed) {
        level.sendParticles(particle, this.getX(), this.getY(0.6), this.getZ(), count, 0.2, 0.25, 0.2, speed);
    }

    private void chime(ServerLevel level) {
        level.playSound(null, this.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.35F, 1.0F + this.random.nextFloat() * 0.4F);
        BlockPos below = this.blockPosition().below();
        if (!level.getBlockState(below).is(Blocks.BUDDING_AMETHYST)) return;
        level.getBlockState(below).randomTick(level, below, this.random);
        BlockPos side = below.relative(Direction.getRandom(this.random));
        level.sendParticles(ParticleTypes.GLOW, side.getX() + 0.5, side.getY() + 0.5, side.getZ() + 0.5, 2, 0.1, 0.1, 0.1, 0.0);
    }

    private void coolLava(ServerLevel level) {
        BlockPos origin = this.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-1, -1, -1), origin.offset(1, 0, 1))) {
            FluidState fluid = level.getFluidState(pos);
            if (!fluid.is(FluidTags.LAVA) || fluid.isSource()) continue;
            level.setBlock(pos, Blocks.COBBLESTONE.defaultBlockState(), 3);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 4, 0.2, 0.1, 0.2, 0.01);
            level.playSound(null, pos, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 1.2F);
            return;
        }
    }

    private void findDepot(ServerLevel level) {
        BlockPos origin = this.blockPosition();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (int cx = origin.getX() - DEPOT_SEARCH_RADIUS >> 4; cx <= origin.getX() + DEPOT_SEARCH_RADIUS >> 4; cx++) {
            for (int cz = origin.getZ() - DEPOT_SEARCH_RADIUS >> 4; cz <= origin.getZ() + DEPOT_SEARCH_RADIUS >> 4; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                    if (!(blockEntity instanceof GolemDepotBlockEntity depot) || depot.isFull()) continue;
                    BlockPos pos = depot.getBlockPos();
                    double dist = pos.distSqr(origin);
                    if (dist < bestDist && Math.abs(pos.getX() - origin.getX()) <= DEPOT_SEARCH_RADIUS
                            && Math.abs(pos.getZ() - origin.getZ()) <= DEPOT_SEARCH_RADIUS && Math.abs(pos.getY() - origin.getY()) <= 4) {
                        bestDist = dist;
                        best = pos;
                    }
                }
            }
        }
        if (best != null) {
            this.depotPos = best;
            this.setHomeTo(this.depotPos, HOME_RADIUS);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide() && !this.isNoAi()) {
            if (this.idleAnimationStartTick == this.tickCount) {
                this.idleAnimationState.start(this.tickCount);
            } else if (this.idleAnimationStartTick == 0) {
                this.idleAnimationStartTick = this.tickCount + this.random.nextInt(200, 240);
            }
            if (this.tickCount == this.idleAnimationStartTick + 10) {
                this.idleAnimationStartTick = 0;
            }
            if (this.isResting() && this.tickCount % 12 == 0) {
                this.level().addParticle(ParticleTypes.SMOKE,
                        this.getX() + (this.random.nextDouble() - 0.5) * 0.35,
                        this.getY(0.9),
                        this.getZ() + (this.random.nextDouble() - 0.5) * 0.35,
                        0.0, 0.04, 0.0);
            }
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
        super.dropCustomDeathLoot(level, source, killedByPlayer);
        this.spawnAtLocation(level, this.toStatue(this.getMaxHealth() * 0.25F));
    }

    public ItemStack toStatue(float health) {
        try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(this.problemPath(), LOGGER)) {
            TagValueOutput output = TagValueOutput.createWithContext(reporter, this.registryAccess());
            this.saveWithoutId(output);
            CompoundTag saved = output.buildResult();
            saved.putFloat("Health", health);
            return GolemStatueItem.statueOf(this.getGolemType(), saved);
        }
    }

    void restoreState(CompoundTag kept) {
        this.setWear(JointWear.byOrdinal(kept.getIntOr("wear", 0)));
        this.setForgeCooldown(kept.getIntOr("forge_cooldown", 0));
        this.setGrease(kept.getIntOr("grease", 0), GolemTrait.byId(kept.getStringOr("additive", "")));
        this.setHealth(kept.getFloatOr("Health", this.getMaxHealth()));
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putString("golem_type", this.getGolemType().id());
        output.storeNullable("depot_pos", BlockPos.CODEC, this.depotPos);
        output.storeNullable("owner_uuid", UUIDUtil.CODEC, this.ownerUuid);
        output.putInt("ticks_outside", this.ticksOutside);
        output.putInt("forge_cooldown", this.getForgeCooldown());
        output.putInt("wear", this.getWear().ordinal());
        output.putInt("wear_timer", this.wearTimer);
        output.putInt("grease", this.greaseTicks);
        output.storeNullable("additive", GolemTrait.CODEC, this.getAdditive());
        output.putBoolean("asleep", this.isAsleep());
        output.putBoolean("wild", this.wild);
        output.putInt("supercharged", this.getSuperchargedTicks());
        output.putBoolean("gathered_shard", this.hasGatheredShard());
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.setGolemType(GolemType.byId(input.getStringOr("golem_type", GolemType.IRON.id())));
        this.depotPos = input.read("depot_pos", BlockPos.CODEC).orElse(null);
        this.ownerUuid = input.read("owner_uuid", UUIDUtil.CODEC).orElse(null);
        this.ticksOutside = input.getIntOr("ticks_outside", 0);
        this.setForgeCooldown(input.getIntOr("forge_cooldown", 0));
        int oldWeather = input.getIntOr("weather_state", 0);
        boolean oldWax = input.getBooleanOr("waxed", false);
        this.setWear(JointWear.byOrdinal(input.getIntOr("wear", oldWeather)));
        this.wearTimer = input.getIntOr("wear_timer", input.getIntOr("weather_timer", 0));
        this.setGrease(input.getIntOr("grease", oldWax ? GREASE_TICKS : 0), input.read("additive", GolemTrait.CODEC).orElse(null));
        this.setAsleep(input.getBooleanOr("asleep", false));
        this.wild = input.getBooleanOr("wild", false);
        this.setSuperchargedTicks(input.getIntOr("supercharged", 0));
        this.setGatheredShard(input.getBooleanOr("gathered_shard", false));
        if (this.depotPos != null) {
            this.setHomeTo(this.depotPos, HOME_RADIUS);
        }
    }
}
