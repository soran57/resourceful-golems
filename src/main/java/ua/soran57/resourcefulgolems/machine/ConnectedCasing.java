package ua.soran57.resourcefulgolems.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import ua.soran57.resourcefulgolems.foundry.FoundryCasingBlock;

public final class ConnectedCasing {
    private ConnectedCasing() {}

    public static BooleanProperty side(Direction direction) {
        return PipeBlock.PROPERTY_BY_DIRECTION.get(direction);
    }

    public static boolean joins(BlockState other) {
        Block block = other.getBlock();
        return block instanceof FoundryCasingBlock || block instanceof MultiblockBlock;
    }

    public static void addTo(StateDefinition.Builder<Block, BlockState> builder) {
        for (Direction direction : Direction.values()) builder.add(side(direction));
    }

    public static BlockState alone(BlockState state) {
        for (Direction direction : Direction.values()) state = state.setValue(side(direction), false);
        return state;
    }

    public static BlockState around(BlockGetter level, BlockPos pos, BlockState state) {
        for (Direction direction : Direction.values()) {
            state = state.setValue(side(direction), joins(level.getBlockState(pos.relative(direction))));
        }
        return state;
    }
}
