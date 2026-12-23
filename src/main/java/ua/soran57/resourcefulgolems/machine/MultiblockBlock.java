package ua.soran57.resourcefulgolems.machine;

import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public abstract class MultiblockBlock extends MachineBlock {
    public static final BooleanProperty FORMED = BooleanProperty.create("formed");

    protected MultiblockBlock(BlockBehaviour.Properties properties, Supplier<? extends BlockEntityType<? extends MultiblockBlockEntity>> blockEntityType) {
        super(properties, blockEntityType);
        this.registerDefaultState(ConnectedCasing.alone(this.stateDefinition.any())
                .setValue(FACING, Direction.NORTH)
                .setValue(FORMED, false)
                .setValue(LIT, false));
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state) {
        return state.getValue(FORMED) ? Shapes.empty() : super.getOcclusionShape(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, FORMED, LIT);
        ConnectedCasing.addTo(builder);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return ConnectedCasing.around(context.getLevel(), context.getClickedPos(), super.getStateForPlacement(context));
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        return state.setValue(ConnectedCasing.side(direction), ConnectedCasing.joins(neighborState));
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        BlockState joined = ConnectedCasing.around(level, pos, state);
        if (!oldState.is(this) && joined != state) level.setBlock(pos, joined, Block.UPDATE_CLIENTS);
    }

    @Override
    protected void open(MachineBlockEntity machine, Player player) {
        if (!(machine instanceof MultiblockBlockEntity controller)) return;
        int missing = controller.countMissing();
        if (missing == 0) player.openMenu(controller);
        else player.sendOverlayMessage(controller.incompleteMessage(missing));
    }
}
