package ua.soran57.resourcefulgolems.golemforge;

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

public class AutoForgeBlock extends MachineBlock {
    public AutoForgeBlock(BlockBehaviour.Properties properties) {
        super(properties, () -> ModRegistries.AUTO_FORGE_BE.get());
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT) && random.nextDouble() < 0.3) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 0.85, pos.getZ() + 0.5, 0.0, 0.04, 0.0);
        }
    }
//? if <26.3 {

    /*@Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(AutoForgeBlock::new);
    }
*///?}
}
