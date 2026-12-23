package ua.soran57.resourcefulgolems.golem.ai;

import java.util.EnumSet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import ua.soran57.resourcefulgolems.depot.GolemDepotBlockEntity;
import ua.soran57.resourcefulgolems.golem.ResourceGolem;
import ua.soran57.resourcefulgolems.golem.data.GolemTrait;

public class EnterDepotGoal extends Goal {
    private static final double ENTER_DISTANCE_SQR = 4.0;
    private static final int GIVE_UP_TICKS = 600;
    private static final int BLINK_AFTER_TICKS = 160;
    private static final int REPATH_TICKS = 40;

    private final ResourceGolem golem;
    private int ticksTrying;

    public EnterDepotGoal(ResourceGolem golem) {
        this.golem = golem;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return this.golem.wantsToEnterDepot();
    }

    @Override
    public boolean canContinueToUse() {
        return this.golem.wantsToEnterDepot() && this.ticksTrying < this.adjustedTickDelay(GIVE_UP_TICKS);
    }

    @Override
    public void start() {
        this.ticksTrying = 0;
        this.moveToDepot();
    }

    @Override
    public void stop() {
        this.golem.getNavigation().stop();
        if (this.ticksTrying >= this.adjustedTickDelay(GIVE_UP_TICKS)) {
            this.golem.postponeEnteringDepot();
        }
    }

    @Override
    public void tick() {
        this.ticksTrying++;
        BlockPos depotPos = this.golem.getDepotPos();
        if (depotPos == null) {
            return;
        }

        if (this.golem.distanceToSqr(Vec3.atCenterOf(depotPos)) < ENTER_DISTANCE_SQR) {
            this.enter(depotPos);
        } else if (this.ticksTrying >= this.adjustedTickDelay(BLINK_AFTER_TICKS) && this.golem.has(GolemTrait.BLINK)
                && this.golem.level() instanceof ServerLevel level && level.isLoaded(depotPos)) {
            level.sendParticles(ParticleTypes.PORTAL, this.golem.getX(), this.golem.getY(0.5), this.golem.getZ(), 12, 0.25, 0.35, 0.25, 0.1);
            level.sendParticles(ParticleTypes.PORTAL, depotPos.getX() + 0.5, depotPos.getY() + 1.2, depotPos.getZ() + 0.5, 12, 0.25, 0.35, 0.25, 0.1);
            level.playSound(null, depotPos, SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 0.7F, 1.2F);
            this.enter(depotPos);
        } else if (this.golem.getNavigation().isDone() || this.ticksTrying % this.adjustedTickDelay(REPATH_TICKS) == 0) {
            this.moveToDepot();
        }
    }

    private void enter(BlockPos depotPos) {
        if (this.golem.level().getBlockEntity(depotPos) instanceof GolemDepotBlockEntity depot && !depot.tryAddOccupant(this.golem)) {
            this.golem.postponeEnteringDepot();
        }
    }

    private void moveToDepot() {
        BlockPos depotPos = this.golem.getDepotPos();
        if (depotPos != null) {
            this.golem.getNavigation().moveTo(depotPos.getX() + 0.5, depotPos.getY(), depotPos.getZ() + 0.5, 1, 1.0);
        }
    }
}
