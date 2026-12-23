package ua.soran57.resourcefulgolems.smelter;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import ua.soran57.resourcefulgolems.machine.MachineBlock;
import ua.soran57.resourcefulgolems.registry.ModRegistries;
//? if <26.3 {
/*import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.BaseEntityBlock;
*///?}

public class GolemSmelterBlock extends MachineBlock {
    public GolemSmelterBlock(BlockBehaviour.Properties properties) {
        super(properties, () -> ModRegistries.GOLEM_SMELTER_BE.get());
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) {
            return;
        }
        double x = pos.getX() + 0.5;
        double y = pos.getY();
        double z = pos.getZ() + 0.5;
        if (random.nextDouble() < 0.1) {
            level.playLocalSound(x, y, z, SoundEvents.BLASTFURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.7F, 1.2F, false);
        }
        Direction facing = state.getValue(FACING);
        double side = random.nextDouble() * 0.5 - 0.25;
        double dx = facing.getAxis() == Direction.Axis.X ? facing.getStepX() * 0.52 : side;
        double dz = facing.getAxis() == Direction.Axis.Z ? facing.getStepZ() * 0.52 : side;
        level.addParticle(ParticleTypes.ELECTRIC_SPARK, x + dx, y + 0.45, z + dz, 0.0, 0.02, 0.0);
        level.addParticle(ParticleTypes.SMOKE, x, y + 1.02, z, 0.0, 0.03, 0.0);
    }
//? if <26.3 {

    /*@Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(GolemSmelterBlock::new);
    }
*///?}
}
