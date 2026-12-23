package ua.soran57.resourcefulgolems.golem.data;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityStruckByLightningEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.Config;
import ua.soran57.resourcefulgolems.ResourcefulGolems;
import ua.soran57.resourcefulgolems.golem.ResourceGolem;
import ua.soran57.resourcefulgolems.golemforge.ForgeCondition;
import ua.soran57.resourcefulgolems.registry.ModRegistries;

@EventBusSubscriber(modid = ResourcefulGolems.MODID)
public final class GolemOrigins {
    public static final int SOAK_BLOCKS = 4;
    private static final int SOAK_CHECK = 100;
    private static final int WILD_CHECK = 600;
    private static final String SOAK_TYPE = "resourcefulgolems_soak";
    private static final String SOAK_TICKS = "resourcefulgolems_soaked";
    private static final String PRIMED = "resourcefulgolems_primed";

    private GolemOrigins() {}

    public static @Nullable ResourceGolem convert(ServerLevel level, CopperGolem copper, GolemType type) {
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.MAINHAND, CopperGolem.EQUIPMENT_SLOT_ANTENNA}) {
            ItemStack carried = copper.getItemBySlot(slot);
            if (!carried.isEmpty()) {
                copper.spawnAtLocation(level, carried.copy());
                copper.setItemSlot(slot, ItemStack.EMPTY);
            }
        }
        ResourceGolem golem = copper.convertTo(ModRegistries.RESOURCE_GOLEM.get(), ConversionParams.single(copper, false, false),
                converted -> converted.setGolemType(type));
        if (golem != null) {
            level.sendParticles(ParticleTypes.WAX_OFF, golem.getX(), golem.getY(0.5), golem.getZ(), 20, 0.3, 0.4, 0.3, 0.05);
            level.playSound(null, golem.blockPosition(), SoundEvents.SMITHING_TABLE_USE, SoundSource.NEUTRAL, 1.0F, 1.0F);
        }
        return golem;
    }

    public static void prime(CopperGolem copper) {
        copper.getPersistentData().putBoolean(PRIMED, true);
    }

    @SubscribeEvent
    public static void onGreasingCopperGolem(PlayerInteractEvent.EntityInteract event) {
        ItemStack stack = event.getItemStack();
        if (!(event.getTarget() instanceof CopperGolem copper) || !stack.is(ModRegistries.GOLEM_GREASE.get())
                || copper.getPersistentData().getBooleanOr(PRIMED, false)) {
            return;
        }
        if (copper.level() instanceof ServerLevel level) {
            prime(copper);
            stack.consume(1, event.getEntity());
            level.sendParticles(ParticleTypes.WAX_ON, copper.getX(), copper.getY(0.5), copper.getZ(), 12, 0.25, 0.3, 0.25, 0.05);
            level.playSound(null, copper.blockPosition(), SoundEvents.HONEY_BLOCK_PLACE, SoundSource.NEUTRAL, 1.0F, 1.1F);
            event.getEntity().sendOverlayMessage(Component.translatable("message.resourcefulgolems.copper.primed"));
        }
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onCopperGolemTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof CopperGolem copper && copper.tickCount % SOAK_CHECK == 0
                && copper.level() instanceof ServerLevel level && copper.isAlive()) {
            soak(level, copper, SOAK_CHECK);
        }
    }

    public static @Nullable ResourceGolem soak(ServerLevel level, CopperGolem copper, int ticks) {
        CompoundTag data = copper.getPersistentData();
        if (!data.getBooleanOr(PRIMED, false)) return null;
        GolemType best = null;
        List<BlockPos> found = List.of();
        for (GolemType type : GolemType.available()) {
            String block = type.origin().soak();
            if (block == null) continue;
            List<BlockPos> around = around(level, copper.blockPosition(), block);
            if (around.size() >= SOAK_BLOCKS && around.size() > found.size()) {
                best = type;
                found = around;
            }
        }
        if (best == null) {
            data.remove(SOAK_TYPE);
            data.remove(SOAK_TICKS);
            return null;
        }
        int soaked = data.getStringOr(SOAK_TYPE, "").equals(best.id()) ? data.getIntOr(SOAK_TICKS, 0) + ticks : ticks;
        data.putString(SOAK_TYPE, best.id());
        data.putInt(SOAK_TICKS, soaked);

        BlockState material = level.getBlockState(found.getFirst());
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, material), copper.getX(), copper.getY(0.6), copper.getZ(),
                4 + 16 * Math.min(soaked, Config.SOAK_TICKS.getAsInt()) / Config.SOAK_TICKS.getAsInt(), 0.25, 0.35, 0.25, 0.02);
        if (soaked < Config.SOAK_TICKS.getAsInt()) return null;

        for (BlockPos pos : found.subList(0, SOAK_BLOCKS)) {
            level.destroyBlock(pos, false);
        }
        return convert(level, copper, best);
    }

    private static List<BlockPos> around(ServerLevel level, BlockPos center, String block) {
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-2, -1, -2), center.offset(2, 1, 2))) {
            if (ForgeCondition.isBlock(level.getBlockState(pos), block)) found.add(pos.immutable());
        }
        return found;
    }

    @SubscribeEvent
    public static void onStruckByLightning(EntityStruckByLightningEvent event) {
        if (!(event.getEntity() instanceof CopperGolem copper) || !(copper.level() instanceof ServerLevel level) || copper.isRemoved()) return;
        BlockState below = level.getBlockState(copper.getOnPos());
        for (GolemType type : GolemType.available()) {
            String block = type.origin().lightning();
            if (block != null && ForgeCondition.isBlock(below, block)) {
                event.setCanceled(true);
                convert(level, copper, type);
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD || level.getGameTime() % WILD_CHECK != 0) return;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || level.getRandom().nextDouble() >= Config.WILD_GOLEM_CHANCE.getAsDouble()) continue;
            trySpawnWild(level, player.blockPosition(), level.getRandom());
        }
    }

    private static void trySpawnWild(ServerLevel level, BlockPos player, RandomSource random) {
        if (!level.getEntitiesOfClass(ResourceGolem.class, new AABB(player).inflate(96), ResourceGolem::isWild).isEmpty()) return;
        boolean cave = random.nextBoolean();
        for (int attempt = 0; attempt < 12; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2;
            int distance = 24 + random.nextInt(24);
            int x = player.getX() + (int) (Math.cos(angle) * distance);
            int z = player.getZ() + (int) (Math.sin(angle) * distance);
            if (!level.isLoaded(new BlockPos(x, player.getY(), z))) continue;
            int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            int y = surface;
            if (cave) {
                int top = Math.min(surface - 8, 50);
                if (top <= level.getMinY() + 8) continue;
                y = level.getMinY() + 4 + random.nextInt(top - level.getMinY() - 4);
            }
            BlockPos pos = new BlockPos(x, y, z);
            if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
                    || !level.getBlockState(pos).is(Blocks.AIR) && !level.getBlockState(pos).is(Blocks.CAVE_AIR)
                    || !level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) {
                continue;
            }
            List<GolemType> living = new ArrayList<>();
            for (GolemType type : GolemType.available()) {
                String home = type.origin().wild();
                if (home != null && (cave ? home.equals(GolemOrigin.CAVES) : isBiome(level, pos, home))) living.add(type);
            }
            if (!living.isEmpty()) {
                spawnWild(level, pos, living.get(random.nextInt(living.size())));
                return;
            }
        }
    }

    public static @Nullable ResourceGolem spawnWild(ServerLevel level, BlockPos pos, GolemType type) {
        ResourceGolem golem = ModRegistries.RESOURCE_GOLEM.get().create(level, EntitySpawnReason.NATURAL);
        if (golem == null) return null;
        golem.setGolemType(type);
        golem.setWild(true);
        golem.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
        level.addFreshEntity(golem);
        return golem;
    }

    private static boolean isBiome(ServerLevel level, BlockPos pos, String name) {
        if (name.equals(GolemOrigin.CAVES)) return false;
        return name.startsWith("#") ? level.getBiome(pos).is(TagKey.create(Registries.BIOME, Identifier.parse(name.substring(1))))
                : level.getBiome(pos).is(Identifier.parse(name));
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel level)) return;
        Identifier killed = BuiltInRegistries.ENTITY_TYPE.getKey(event.getEntity().getType());
        for (GolemType type : GolemType.available()) {
            if (killed.equals(type.origin().trophy()) && level.getRandom().nextDouble() < Config.TROPHY_CHANCE.getAsDouble()) {
                ItemEntity drop = new ItemEntity(level, event.getEntity().getX(), event.getEntity().getY(), event.getEntity().getZ(),
                        new ItemStack(type.statue()));
                drop.setExtendedLifetime();
                event.getDrops().add(drop);
            }
        }
    }
}
