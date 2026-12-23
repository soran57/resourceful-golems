package ua.soran57.resourcefulgolems.smelter;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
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

public class SlagProcessorBlock extends MachineBlock {
    public SlagProcessorBlock(BlockBehaviour.Properties properties) {
        super(properties, () -> ModRegistries.SLAG_PROCESSOR_BE.get());
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT) && random.nextDouble() < 0.35) {
            level.addParticle(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 0.0, 0.05, 0.0);
        }
    }
//? if <26.3 {

    /*@Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(SlagProcessorBlock::new);
    }
*///?}
}
