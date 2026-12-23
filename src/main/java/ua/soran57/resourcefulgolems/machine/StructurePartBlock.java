package ua.soran57.resourcefulgolems.machine;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.guild.GolemGuildBlock;
import ua.soran57.resourcefulgolems.guild.GolemGuildBlockEntity;

public class StructurePartBlock extends Block {
    public static final IntegerProperty CELL = IntegerProperty.create("cell", 0, Blueprint.totalParts() - 1);
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

    public StructurePartBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CELL, FACING);
    }

    public static Blueprint blueprint(BlockState state) { return Blueprint.ofPart(state.getValue(CELL)); }
    public static Blueprint.Cell cell(BlockState state) { return Blueprint.part(state.getValue(CELL)); }

    public static BlockPos controllerPos(BlockState state, BlockPos pos) {
        return blueprint(state).controllerPos(pos, state.getValue(FACING), cell(state));
    }

    public static @Nullable MultiblockBlockEntity controller(BlockGetter level, BlockPos pos, BlockState state) {
        return level.getBlockEntity(controllerPos(state, pos)) instanceof MultiblockBlockEntity controller
                && controller.holds(blueprint(state), state.getValue(FACING)) ? controller : null;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (!level.isClientSide() && controller(level, pos, state) instanceof GolemGuildBlockEntity guild) {
            return GolemGuildBlock.houseGolem(guild, stack, player);
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide()) {
            MultiblockBlockEntity controller = controller(level, pos, state);
            if (controller != null) player.openMenu(controller);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        level.invalidateCapabilities(pos);
        MultiblockBlockEntity controller = controller(level, pos, state);
        if (controller == null) return;
        controller.takeApart(level);
        if (cell(state).isLava() && level.getBlockState(pos).isAir()) level.setBlock(pos, Blocks.LAVA.defaultBlockState(), Block.UPDATE_ALL);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return cell(state).isLava() ? List.of() : List.of(new ItemStack(blueprint(state).block(cell(state))));
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return new ItemStack(blueprint(state).block(cell(state)));
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0F;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return true;
    }
}
