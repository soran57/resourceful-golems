package ua.soran57.resourcefulgolems.golemforge;

import java.util.List;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.Config;
import ua.soran57.resourcefulgolems.golem.Discoveries;
import ua.soran57.resourcefulgolems.golem.data.GolemType;
import ua.soran57.resourcefulgolems.golem.ResourceGolem;
//? if <26.3 {
/*import com.mojang.serialization.MapCodec;
*///?}

public class GolemForgeBlock extends BaseEntityBlock {
    public static final double GOLEM_RANGE = 3.5;

    public enum Result {
        NEED_GOLEMS("need_golems"),
        NO_RECIPE("no_recipe"),
        WRONG_PLACE("wrong_place"),
        SUCCESS("success"),
        FAIL("fail");

        private final String key;

        Result(String key) { this.key = key; }

        public String messageKey() { return "message.resourcefulgolems.forge." + this.key; }
    }

    public GolemForgeBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GolemForgeBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (!ForgeRecipe.isCatalyst(stack)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (level instanceof ServerLevel serverLevel) {
            ForgeRecipe[] used = new ForgeRecipe[1];
            double[] usedChance = new double[1];
            Result result = tryFuse(serverLevel, pos, stack, player, used, usedChance);
            if (result == Result.SUCCESS) {
                ItemStack statue = new ItemStack(used[0].result().statue());
                player.sendOverlayMessage(Component.translatable(result.messageKey(), statue.getHoverName()));
            } else if (result == Result.WRONG_PLACE) {
                player.sendOverlayMessage(Component.translatable(result.messageKey(), Discoveries.conditions(player, used[0])));
            } else if (result == Result.FAIL) {
                player.sendOverlayMessage(Component.translatable("message.resourcefulgolems.forge.fail_pity",
                        Math.round(Math.min(1.0, usedChance[0]) * 100)));
            } else {
                player.sendOverlayMessage(Component.translatable(result.messageKey()));
            }
        }
        return InteractionResult.SUCCESS;
    }

    public static Result tryFuse(ServerLevel level, BlockPos pos, ItemStack catalyst, @Nullable Player player, ForgeRecipe @Nullable [] usedRecipe) {
        return tryFuse(level, pos, catalyst, player, usedRecipe, null);
    }

    public static Result tryFuse(ServerLevel level, BlockPos pos, ItemStack catalyst, @Nullable Player player,
                                 ForgeRecipe @Nullable [] usedRecipe, double @Nullable [] nextChanceOut) {
        List<ResourceGolem> golems = level.getEntitiesOfClass(ResourceGolem.class, new AABB(pos).inflate(GOLEM_RANGE),
                golem -> golem.isAlive() && !golem.isAsleep() && golem.getForgeCooldown() == 0);
        if (golems.size() < 2) {
            return Result.NEED_GOLEMS;
        }

        GolemForgeBlockEntity forgeBe = level.getBlockEntity(pos) instanceof GolemForgeBlockEntity be ? be : null;
        GolemType preferredA = forgeBe != null ? forgeBe.getPreferredA() : null;
        GolemType preferredB = forgeBe != null ? forgeBe.getPreferredB() : null;

        if (preferredA != null && preferredB != null) {
            Optional<ForgeRecipe> prefRecipe = ForgeRecipe.find(preferredA, preferredB, catalyst);
            if (prefRecipe.isPresent()) {
                ResourceGolem ga = golems.stream().filter(g -> g.getGolemType() == preferredA).findFirst().orElse(null);
                ResourceGolem gb = golems.stream().filter(g -> g != ga && g.getGolemType() == preferredB).findFirst().orElse(null);
                if (ga != null && gb != null) {
                    if (usedRecipe != null) usedRecipe[0] = prefRecipe.get();
                    return fuse(level, pos, forgeBe, catalyst, player, ga, gb, prefRecipe.get(), nextChanceOut);
                }
            }
        }

        for (int i = 0; i < golems.size(); i++) {
            for (int j = i + 1; j < golems.size(); j++) {
                ResourceGolem a = golems.get(i);
                ResourceGolem b = golems.get(j);
                Optional<ForgeRecipe> recipe = ForgeRecipe.find(a.getGolemType(), b.getGolemType(), catalyst);
                if (recipe.isPresent()) {
                    if (usedRecipe != null) usedRecipe[0] = recipe.get();
                    return fuse(level, pos, forgeBe, catalyst, player, a, b, recipe.get(), nextChanceOut);
                }
            }
        }
        return Result.NO_RECIPE;
    }

    private static Result fuse(ServerLevel level, BlockPos pos, @Nullable GolemForgeBlockEntity be,
                               ItemStack catalyst, @Nullable Player player, ResourceGolem a, ResourceGolem b,
                               ForgeRecipe recipe, double @Nullable [] nextChanceOut) {
        if (!recipe.allows(level, pos)) {
            return Result.WRONG_PLACE;
        }

        boolean feBoost = be != null && be.consumeBoostEnergy();
        int cooldown = Config.FORGE_COOLDOWN_TICKS.getAsInt() / (feBoost ? 2 : 1);
        a.setForgeCooldown(cooldown);
        b.setForgeCooldown(cooldown);

        int fails = be != null ? be.pity().fails(recipe) : 0;
        double baseChance = recipe.chance() * Config.FORGE_CHANCE_MULTIPLIER.getAsDouble();
        double bonus = fails * Config.FORGE_FAILURE_BONUS.getAsDouble() + (feBoost ? 0.10 : 0.0);
        double finalChance = Math.min(1.0, baseChance + bonus);

        double x = pos.getX() + 0.5;
        double y = pos.getY() + 1.1;
        double z = pos.getZ() + 0.5;

        if (level.getRandom().nextDouble() < finalChance) {
            catalyst.consume(1, player);
            if (be != null) {
                be.pity().reset(recipe);
                be.setChanged();
            }
            Block.popResource(level, pos.above(), new ItemStack(recipe.result().statue()));
            if (player != null) Discoveries.found(player, recipe.result());
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y, z, 18, 0.4, 0.3, 0.4, 0.0);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 10, 0.3, 0.3, 0.3, 0.1);
            level.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
            return Result.SUCCESS;
        }

        if (recipe.losesCatalyst()) {
            catalyst.consume(1, player);
        }
        if (be != null) {
            be.pity().add(recipe);
            be.setChanged();
            if (nextChanceOut != null) {
                nextChanceOut[0] = Math.min(1.0, baseChance + (fails + 1) * Config.FORGE_FAILURE_BONUS.getAsDouble() + (feBoost ? 0.10 : 0.0));
            }
        }
        level.sendParticles(ParticleTypes.LARGE_SMOKE, x, y, z, 12, 0.3, 0.2, 0.3, 0.02);
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.8F, 1.0F);
        return Result.FAIL;
    }
//? if <26.3 {

    /*@Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(GolemForgeBlock::new);
    }
*///?}
}
