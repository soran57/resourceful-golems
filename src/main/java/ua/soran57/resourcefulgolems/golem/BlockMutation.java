package ua.soran57.resourcefulgolems.golem;

import java.util.List;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import ua.soran57.resourcefulgolems.Config;
import ua.soran57.resourcefulgolems.golem.data.GolemType;

public record BlockMutation(GolemType golem, Block input, Block output, boolean rare) {
    public static List<BlockMutation> all() {
        return GolemType.available().stream().map(BlockMutation::forGolem).flatMap(Optional::stream).toList();
    }

    public double chance() {
        return (this.rare ? Config.RARE_BLOCK_MUTATION_CHANCE : Config.BLOCK_MUTATION_CHANCE).getAsDouble();
    }

    public static Optional<BlockMutation> forGolem(GolemType type) {
        GolemType.BlockChange change = type.blockChange();
        if (change == null) return Optional.empty();
        Block from = change.from().resolveBlock(false);
        Block to = change.to().resolveBlock(from == Blocks.DEEPSLATE);
        return from == null || to == null ? Optional.empty() : Optional.of(new BlockMutation(type, from, to, change.rare()));
    }

    public static boolean tryMutate(ServerLevel level, ResourceGolem golem) {
        if (!Config.ENABLE_BLOCK_MUTATIONS.getAsBoolean()) return false;
        Optional<BlockMutation> opt = forGolem(golem.getGolemType());
        if (opt.isEmpty()) return false;

        BlockMutation m = opt.get();
        BlockPos below = golem.blockPosition().below();
        BlockState state = level.getBlockState(below);
        if (!state.is(m.input)) return false;
        if (golem.getRandom().nextDouble() >= m.chance()) return false;

        level.setBlock(below, m.output.defaultBlockState(), Block.UPDATE_ALL);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, below.getX() + 0.5, below.getY() + 1.05, below.getZ() + 0.5, 8, 0.3, 0.15, 0.3, 0.02);
        level.sendParticles(ParticleTypes.END_ROD, below.getX() + 0.5, below.getY() + 1.05, below.getZ() + 0.5, 4, 0.25, 0.1, 0.25, 0.01);
        level.playSound(null, below, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.45F, 1.35F);
        return true;
    }
}
