package ua.soran57.resourcefulgolems.foundry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.Vec3;
import ua.soran57.resourcefulgolems.machine.Blueprint;
import ua.soran57.resourcefulgolems.machine.MultiblockBlock;
import ua.soran57.resourcefulgolems.registry.ModRegistries;
//? if <26.3 {
/*import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.BaseEntityBlock;
*///?}

public class FoundryControllerBlock extends MultiblockBlock {
    public static final BooleanProperty GREAT = BooleanProperty.create("great");

    public FoundryControllerBlock(BlockBehaviour.Properties properties) {
        super(properties, () -> ModRegistries.FOUNDRY_CONTROLLER_BE.get());
        this.registerDefaultState(this.defaultBlockState().setValue(GREAT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(GREAT);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(FORMED)) return;
        Direction facing = state.getValue(FACING);
        Blueprint blueprint = state.getValue(GREAT) ? Blueprint.GREAT_FOUNDRY : Blueprint.FOUNDRY;
        boolean lit = state.getValue(LIT);
        if (random.nextDouble() < (lit ? 0.5 : 0.2)) {
            Vec3 smoke = blueprint.smoke(pos, facing);
            level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    smoke.x + (random.nextDouble() - 0.5) * 0.3, smoke.y, smoke.z + (random.nextDouble() - 0.5) * 0.3, 0.0, 0.04, 0.0);
        }
        if (lit && random.nextDouble() < 0.4) {
            double fx = pos.getX() + 0.5 + facing.getStepX() * 0.55 + (random.nextDouble() - 0.5) * 0.35;
            double fy = pos.getY() + 0.35 + random.nextDouble() * 0.3;
            double fz = pos.getZ() + 0.5 + facing.getStepZ() * 0.55 + (random.nextDouble() - 0.5) * 0.35;
            level.addParticle(ParticleTypes.FLAME, fx, fy, fz, 0.0, 0.01, 0.0);
            if (random.nextDouble() < 0.3) {
                level.addParticle(ParticleTypes.LAVA, fx, fy, fz, 0.0, 0.02, 0.0);
            }
        }
    }
//? if <26.3 {

    /*@Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(FoundryControllerBlock::new);
    }
*///?}
}
