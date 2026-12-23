package ua.soran57.resourcefulgolems.energy;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;
import org.jspecify.annotations.Nullable;

public class EnergyConduitBlock extends Block {
    public enum Connection implements StringRepresentable {
        NONE("none"),
        CONDUIT("conduit"),
        MACHINE("machine");

        private final String name;

        Connection(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }
    }

    public static final EnumProperty<Connection> NORTH = EnumProperty.create("north", Connection.class);
    public static final EnumProperty<Connection> SOUTH = EnumProperty.create("south", Connection.class);
    public static final EnumProperty<Connection> EAST = EnumProperty.create("east", Connection.class);
    public static final EnumProperty<Connection> WEST = EnumProperty.create("west", Connection.class);
    public static final EnumProperty<Connection> UP = EnumProperty.create("up", Connection.class);
    public static final EnumProperty<Connection> DOWN = EnumProperty.create("down", Connection.class);

    private static final VoxelShape CORE = Block.box(5, 5, 5, 11, 11, 11);
    private static final VoxelShape ARM_N = Block.box(5, 5, 0, 11, 11, 5);
    private static final VoxelShape ARM_S = Block.box(5, 5, 11, 11, 11, 16);
    private static final VoxelShape ARM_W = Block.box(0, 5, 5, 5, 11, 11);
    private static final VoxelShape ARM_E = Block.box(11, 5, 5, 16, 11, 11);
    private static final VoxelShape ARM_D = Block.box(5, 0, 5, 11, 5, 11);
    private static final VoxelShape ARM_U = Block.box(5, 11, 5, 11, 16, 11);

    private static final VoxelShape FLANGE_N = Shapes.or(ARM_N, Block.box(4, 4, 0, 12, 12, 2));
    private static final VoxelShape FLANGE_S = Shapes.or(ARM_S, Block.box(4, 4, 14, 12, 12, 16));
    private static final VoxelShape FLANGE_W = Shapes.or(ARM_W, Block.box(0, 4, 4, 2, 12, 12));
    private static final VoxelShape FLANGE_E = Shapes.or(ARM_E, Block.box(14, 4, 4, 16, 12, 12));
    private static final VoxelShape FLANGE_D = Shapes.or(ARM_D, Block.box(4, 0, 4, 12, 2, 12));
    private static final VoxelShape FLANGE_U = Shapes.or(ARM_U, Block.box(4, 14, 4, 12, 16, 12));

    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    public EnergyConduitBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(NORTH, Connection.NONE).setValue(SOUTH, Connection.NONE)
                .setValue(EAST, Connection.NONE).setValue(WEST, Connection.NONE)
                .setValue(UP, Connection.NONE).setValue(DOWN, Connection.NONE)
                .setValue(POWERED, false));
    }

    public static EnumProperty<Connection> propertyFor(Direction dir) {
        return switch (dir) {
            case NORTH -> NORTH;
            case SOUTH -> SOUTH;
            case EAST -> EAST;
            case WEST -> WEST;
            case UP -> UP;
            case DOWN -> DOWN;
        };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, SOUTH, EAST, WEST, UP, DOWN, POWERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.computeState(context.getLevel(), context.getClickedPos());
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (level instanceof ServerLevel serverLevel) {
            if (!oldState.is(this) || oldState.setValue(POWERED, false) != state.setValue(POWERED, false)) {
                EnergyNetwork.changed(serverLevel, pos);
            }
            if (!oldState.is(this)) {
                level.invalidateCapabilities(pos);
                level.scheduleTick(pos, this, 1);
            }
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        EnergyNetwork.changed(level, pos);
        level.invalidateCapabilities(pos);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock,
                                   @Nullable Orientation orientation, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighborBlock, orientation, movedByPiston);
        if (!level.isClientSide()) {
            BlockState updated = computeState(level, pos).setValue(POWERED, state.getValue(POWERED));
            if (updated != state) {
                level.setBlock(pos, updated, Block.UPDATE_ALL);
            }
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockState connected = computeState(level, pos).setValue(POWERED, state.getValue(POWERED));
        if (state != connected) {
            level.setBlock(pos, connected, Block.UPDATE_ALL);
        }
        if (!connected.getValue(POWERED)) return;
        if (EnergyNetwork.isFed(level, pos)) {
            level.scheduleTick(pos, this, EnergyNetwork.DRY_AFTER);
        } else {
            level.setBlock(pos, connected.setValue(POWERED, false), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
                                     BlockPos pos, Direction direction, BlockPos neighborPos,
                                     BlockState neighborState, RandomSource random) {
        if (level instanceof Level realLevel) {
            return state.setValue(propertyFor(direction), connectionFor(realLevel, neighborPos, direction.getOpposite()));
        }
        return state.setValue(propertyFor(direction), neighborState.is(this) ? Connection.CONDUIT : Connection.NONE);
    }

    private BlockState computeState(Level level, BlockPos pos) {
        BlockState state = this.defaultBlockState();
        for (Direction dir : Direction.values()) {
            state = state.setValue(propertyFor(dir), connectionFor(level, pos.relative(dir), dir.getOpposite()));
        }
        return state;
    }

    private Connection connectionFor(Level level, BlockPos neighborPos, Direction face) {
        if (level.getBlockState(neighborPos).is(this)) {
            return Connection.CONDUIT;
        }
        if (level.getCapability(Capabilities.Energy.BLOCK, neighborPos, face) != null) {
            return Connection.MACHINE;
        }
        return Connection.NONE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = CORE;
        shape = addArm(shape, state.getValue(NORTH), ARM_N, FLANGE_N);
        shape = addArm(shape, state.getValue(SOUTH), ARM_S, FLANGE_S);
        shape = addArm(shape, state.getValue(WEST), ARM_W, FLANGE_W);
        shape = addArm(shape, state.getValue(EAST), ARM_E, FLANGE_E);
        shape = addArm(shape, state.getValue(DOWN), ARM_D, FLANGE_D);
        shape = addArm(shape, state.getValue(UP), ARM_U, FLANGE_U);
        return shape;
    }

    private static VoxelShape addArm(VoxelShape base, Connection conn, VoxelShape pipe, VoxelShape flange) {
        return switch (conn) {
            case NONE -> base;
            case CONDUIT -> Shapes.or(base, pipe);
            case MACHINE -> Shapes.or(base, flange);
        };
    }
}
