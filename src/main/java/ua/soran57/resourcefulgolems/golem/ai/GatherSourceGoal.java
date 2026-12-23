package ua.soran57.resourcefulgolems.golem.ai;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.golem.ResourceGolem;
import ua.soran57.resourcefulgolems.golem.data.GolemType;

public class GatherSourceGoal extends Goal {
    public static final int SEARCH_RADIUS = 8;
    private static final int WORK_TICKS = 60;
    private static final int GIVE_UP_TICKS = 320;
    private static final int REPATH_TICKS = 40;
    private static final int SEARCH_INTERVAL = 80;
    private static final int SEARCH_INTERVAL_IDLE = 200;
    private static final int MAX_UNREACHABLE = 16;
    private static final double REACH_SQR = 4.5;

    private final ResourceGolem golem;
    private @Nullable BlockPos targetPos;
    private int workTimer;
    private int searchCooldown;
    private int ticksTrying;
    private final Set<BlockPos> unreachable = new HashSet<>();

    public GatherSourceGoal(ResourceGolem golem) {
        this.golem = golem;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (this.golem.hasGatheredShard() || this.golem.getDepotPos() == null) {
            return false;
        }
        if (--this.searchCooldown > 0) {
            return false;
        }
        this.targetPos = this.findSource(this.golem.level(), this.golem.blockPosition(), this.golem.getGolemType());
        if (this.targetPos == null && !this.unreachable.isEmpty()) {
            this.unreachable.clear();
        }
        this.searchCooldown = this.adjustedTickDelay(this.targetPos != null ? SEARCH_INTERVAL : SEARCH_INTERVAL_IDLE);
        return this.targetPos != null;
    }

    @Override
    public boolean canContinueToUse() {
        return !this.golem.hasGatheredShard()
                && this.targetPos != null
                && this.ticksTrying < this.adjustedTickDelay(GIVE_UP_TICKS)
                && this.golem.getGolemType().isSourceBlock(this.golem.level().getBlockState(this.targetPos));
    }

    @Override
    public void start() {
        this.workTimer = 0;
        this.ticksTrying = 0;
        this.moveToTarget();
    }

    @Override
    public void stop() {
        if (this.targetPos != null && this.ticksTrying >= this.adjustedTickDelay(GIVE_UP_TICKS)) {
            if (this.unreachable.size() >= MAX_UNREACHABLE) this.unreachable.clear();
            this.unreachable.add(this.targetPos);
            this.searchCooldown = 0;
        }
        this.targetPos = null;
        this.workTimer = 0;
        this.golem.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (this.targetPos == null) {
            return;
        }
        this.ticksTrying++;
        Vec3 center = Vec3.atCenterOf(this.targetPos);
        this.golem.getLookControl().setLookAt(center.x, center.y, center.z);

        if (this.golem.distanceToSqr(center) <= REACH_SQR) {
            this.golem.getNavigation().stop();
            this.workTimer++;
            if (this.golem.level() instanceof ServerLevel sl && this.workTimer % this.adjustedTickDelay(20) == 0) {
                sl.sendParticles(ParticleTypes.CRIT, center.x, center.y + 0.6, center.z, 3, 0.25, 0.25, 0.25, 0.05);
                sl.playSound(null, this.targetPos, SoundEvents.COPPER_STEP, SoundSource.NEUTRAL, 0.45F, 1.3F);
            }
            if (this.workTimer >= this.adjustedTickDelay(WORK_TICKS)) {
                this.golem.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(this.golem.getGolemType().shard()));
                this.golem.setGatheredShard(true);
                if (this.golem.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.golem.getX(), this.golem.getY(0.8), this.golem.getZ(), 5, 0.2, 0.2, 0.2, 0.0);
                    sl.playSound(null, this.golem.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.5F, 1.4F);
                }
            }
        } else if (this.golem.getNavigation().isDone() || this.ticksTrying % this.adjustedTickDelay(REPATH_TICKS) == 0) {
            this.moveToTarget();
        }
    }

    private void moveToTarget() {
        if (this.targetPos != null) {
            this.golem.getNavigation().moveTo(this.targetPos.getX() + 0.5, this.targetPos.getY(), this.targetPos.getZ() + 0.5, 1, 1.0);
        }
    }

    private static boolean mayHaveSource(Level level, BlockPos origin, GolemType type) {
        for (int x = SectionPos.blockToSectionCoord(origin.getX() - SEARCH_RADIUS); x <= SectionPos.blockToSectionCoord(origin.getX() + SEARCH_RADIUS); x++) {
            for (int z = SectionPos.blockToSectionCoord(origin.getZ() - SEARCH_RADIUS); z <= SectionPos.blockToSectionCoord(origin.getZ() + SEARCH_RADIUS); z++) {
                ChunkAccess chunk = level.getChunk(x, z);
                for (int y = origin.getY() - 3; y <= origin.getY() + 3; y += 3) {
                    if (!level.isOutsideBuildHeight(y) && chunk.getSection(chunk.getSectionIndex(y)).maybeHas(type::isSourceBlock)) return true;
                }
            }
        }
        return false;
    }

    private @Nullable BlockPos findSource(Level level, BlockPos origin, GolemType type) {
        if (!mayHaveSource(level, origin, type)) return null;
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(
                origin.offset(-SEARCH_RADIUS, -3, -SEARCH_RADIUS),
                origin.offset(SEARCH_RADIUS, 3, SEARCH_RADIUS))) {
            double dist = pos.distSqr(origin);
            if (dist >= bestDist) continue;
            BlockState state = level.getBlockState(pos);
            if (type.isSourceBlock(state) && !this.unreachable.contains(pos)) {
                bestDist = dist;
                best = pos.immutable();
            }
        }
        return best;
    }
}
