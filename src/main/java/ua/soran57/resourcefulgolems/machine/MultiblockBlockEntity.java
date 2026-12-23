package ua.soran57.resourcefulgolems.machine;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import ua.soran57.resourcefulgolems.registry.ModRegistries;

public abstract class MultiblockBlockEntity extends MachineBlockEntity {
    private static final int CHECK_INTERVAL = 20;
    private static final double REACH = 8.0;

    private final List<Blueprint> shapes;
    private int checkTimer;
    private Blueprint blueprint;
    private int missing = -1;
    private boolean takingApart;

    protected MultiblockBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, Slots slots, int energyCapacity, int maxEnergyIn,
                                    List<Blueprint> shapes) {
        super(type, pos, state, slots, energyCapacity, maxEnergyIn, 0);
        this.shapes = shapes;
        this.blueprint = shapes.getFirst();
    }

    public abstract Component incompleteMessage(int missing);

    protected void onStructureChecked(ServerLevel level, boolean formed) {}

    protected BlockState formedState(BlockState state) { return state; }

    public final Blueprint blueprint() { return this.blueprint; }

    private Direction facing() { return this.getBlockState().getValue(MachineBlock.FACING); }

    public BlockPos structureCenter() { return this.blueprint.center(this.worldPosition, this.facing()); }

    public BoundingBox structureBounds() { return this.blueprint.bounds(this.worldPosition, this.facing()); }

    public boolean isFormed() {
        return this.getBlockState().getValue(MultiblockBlock.FORMED);
    }

    public boolean holds(Blueprint shape, Direction facing) {
        return !this.takingApart && this.isFormed() && this.blueprint == shape && this.facing() == facing;
    }

    public int countMissing() { return this.countMissing(this.blueprint); }

    private int countMissing(Blueprint shape) {
        if (this.level == null) return 1;
        Direction facing = this.facing();
        boolean built = this.isFormed() && shape == this.blueprint;
        int wrong = 0;
        for (Blueprint.Cell cell : shape.cells()) {
            if (cell.isController()) continue;
            BlockPos pos = shape.pos(this.worldPosition, facing, cell);
            boolean right = built && cell.part() >= 0 ? this.level.getBlockState(pos) == part(cell, facing) : shape.isRight(cell, this.level, pos);
            if (!right) wrong++;
        }
        return wrong;
    }

    private static BlockState part(Blueprint.Cell cell, Direction facing) {
        return ModRegistries.STRUCTURE_PART.get().defaultBlockState()
                .setValue(StructurePartBlock.CELL, cell.part()).setValue(StructurePartBlock.FACING, facing);
    }

    private boolean isLoaded(ServerLevel level, Blueprint shape) {
        BoundingBox box = shape.bounds(this.worldPosition, this.facing());
        return level.hasChunksAt(box.minX(), box.minZ(), box.maxX(), box.maxZ());
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state) {
        if (this.missing < 0 || ++this.checkTimer >= CHECK_INTERVAL) this.checkStructure(level);
        super.tick(level, pos, this.getBlockState());
    }

    @Override
    protected final MachineStatus work(ServerLevel level, BlockPos pos) {
        return this.missing == 0 ? this.workFormed(level) : MachineStatus.INCOMPLETE;
    }

    protected abstract MachineStatus workFormed(ServerLevel level);

    private void checkStructure(ServerLevel level) {
        boolean firstCheck = this.missing < 0;
        if (this.isFormed()) {
            if (!this.isLoaded(level, this.blueprint)) return;
            this.checkTimer = 0;
            this.missing = this.countMissing();
            if (this.missing > 0) this.takeApart(level);
            else if (firstCheck) this.tellNeighbours(level);
        } else {
            Blueprint nearest = null;
            int wrong = 0;
            for (Blueprint shape : this.shapes) {
                if (!this.isLoaded(level, shape)) return;
                int count = this.countMissing(shape);
                if (nearest == null || (long) count * nearest.cells().size() < (long) wrong * shape.cells().size()) {
                    nearest = shape;
                    wrong = count;
                }
            }
            this.checkTimer = 0;
            this.blueprint = nearest;
            this.missing = wrong;
            if (wrong == 0) this.putTogether(level);
        }
        this.onStructureChecked(level, this.isFormed());
    }

    private void putTogether(ServerLevel level) {
        Direction facing = this.facing();
        for (Blueprint.Cell cell : this.blueprint.cells()) {
            if (cell.part() < 0) continue;
            level.setBlock(this.blueprint.pos(this.worldPosition, facing, cell), part(cell, facing), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        level.setBlock(this.worldPosition, this.formedState(this.getBlockState().setValue(MultiblockBlock.FORMED, true)), Block.UPDATE_ALL);
        this.setChanged();
        this.tellNeighbours(level);
        BoundingBox box = this.structureBounds();
        level.sendParticles(ParticleTypes.WAX_ON, box.getCenter().getX() + 0.5, box.getCenter().getY() + 0.5, box.getCenter().getZ() + 0.5,
                60, 1.6, 1.2, 1.6, 0.1);
        level.playSound(null, this.worldPosition, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.7F, 1.2F);
    }

    public void takeApart(ServerLevel level) {
        if (this.takingApart || !this.isFormed()) return;
        this.takingApart = true;
        level.setBlock(this.worldPosition, this.getBlockState().setValue(MultiblockBlock.FORMED, false), Block.UPDATE_ALL);
        this.restore(level);
        this.takingApart = false;
        this.missing = this.countMissing();
        this.setChanged();
    }

    private void restore(ServerLevel level) {
        Direction facing = this.facing();
        for (boolean lava : new boolean[] {false, true}) {
            for (Blueprint.Cell cell : this.blueprint.cells()) {
                if (cell.part() < 0 || cell.isLava() != lava) continue;
                BlockPos pos = this.blueprint.pos(this.worldPosition, facing, cell);
                if (level.getBlockState(pos) == part(cell, facing)) {
                    level.setBlock(pos, this.blueprint.stateFor(cell, facing), Block.UPDATE_ALL);
                }
            }
        }
        this.tellNeighbours(level);
    }

    private void tellNeighbours(ServerLevel level) {
        Direction facing = this.facing();
        for (Blueprint.Cell cell : this.blueprint.cells()) {
            BlockPos pos = this.blueprint.pos(this.worldPosition, facing, cell);
            level.invalidateCapabilities(pos);
            level.updateNeighborsAt(pos, level.getBlockState(pos).getBlock());
        }
    }

    @Override
    protected boolean eject(ServerLevel level, BlockPos pos) {
        return this.missing == 0 && MachineAutoEject.eject(level, this.structureBounds(), this.items, this.outputSlots,
                side -> this.sideMode(side).allowsOutput());
    }

    @Override
    public boolean stillValid(Player player) {
        return this.level != null && this.level.getBlockEntity(this.worldPosition) == this
                && AABB.of(this.structureBounds()).distanceToSqr(player.getEyePosition()) <= REACH * REACH;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level instanceof ServerLevel serverLevel && state.getValue(MultiblockBlock.FORMED)) {
            this.takingApart = true;
            this.restore(serverLevel);
        }
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        if (this.level != null && !this.level.isClientSide() && this.isFormed()) {
            Direction facing = this.facing();
            for (Blueprint.Cell cell : this.blueprint.cells()) this.level.invalidateCapabilities(this.blueprint.pos(this.worldPosition, facing, cell));
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        String saved = input.getStringOr("blueprint", "");
        for (Blueprint shape : this.shapes) {
            if (shape.name().equals(saved)) this.blueprint = shape;
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putString("blueprint", this.blueprint.name());
    }
}
