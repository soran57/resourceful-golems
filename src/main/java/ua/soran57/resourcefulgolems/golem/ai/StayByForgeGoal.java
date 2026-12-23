package ua.soran57.resourcefulgolems.golem.ai;

import java.util.EnumSet;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.golem.ResourceGolem;
import ua.soran57.resourcefulgolems.golemforge.GolemForgeBlockEntity;

public class StayByForgeGoal extends Goal {
    private static final int RADIUS = 6;
    private static final int LOOK_EVERY = 40;

    private final ResourceGolem golem;
    private @Nullable BlockPos forge;
    private int cooldown;

    public StayByForgeGoal(ResourceGolem golem) {
        this.golem = golem;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (this.golem.getDepotPos() != null || this.golem.isWild()) return false;
        if (--this.cooldown > 0) return false;
        this.cooldown = reducedTickDelay(LOOK_EVERY);
        this.forge = this.find();
        return this.forge != null;
    }

    @Override
    public boolean canContinueToUse() {
        return this.forge != null && this.golem.getDepotPos() == null
                && this.golem.level().getBlockEntity(this.forge) instanceof GolemForgeBlockEntity;
    }

    @Override
    public void tick() {
        if (this.forge == null) return;
        if (this.golem.blockPosition().distSqr(this.forge) <= 6) {
            this.golem.getNavigation().stop();
        } else if (this.golem.getNavigation().isDone()) {
            this.golem.getNavigation().moveTo(this.forge.getX() + 0.5, this.forge.getY(), this.forge.getZ() + 0.5, 1, 1.0);
        }
    }

    private @Nullable BlockPos find() {
        BlockPos origin = this.golem.blockPosition();
        for (int cx = origin.getX() - RADIUS >> 4; cx <= origin.getX() + RADIUS >> 4; cx++) {
            for (int cz = origin.getZ() - RADIUS >> 4; cz <= origin.getZ() + RADIUS >> 4; cz++) {
                LevelChunk chunk = this.golem.level().getChunkSource().getChunkNow(cx, cz) instanceof LevelChunk loaded ? loaded : null;
                if (chunk == null) continue;
                for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                    if (blockEntity instanceof GolemForgeBlockEntity && blockEntity.getBlockPos().closerThan(origin, RADIUS)) {
                        return blockEntity.getBlockPos();
                    }
                }
            }
        }
        return null;
    }
}
