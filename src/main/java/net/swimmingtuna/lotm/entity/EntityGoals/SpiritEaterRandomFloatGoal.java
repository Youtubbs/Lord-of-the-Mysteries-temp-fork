package net.swimmingtuna.lotm.entity.EntityGoals;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.entity.Mobs.SpiritEaterEntity;
import net.swimmingtuna.lotm.util.BeyonderUtil;

import java.util.EnumSet;

/**
 * AI Goal that makes Spirit Eaters constantly float around randomly when not in combat
 * Unlike dragons, Spirit Eaters are always floating and moving through the air
 */
public class SpiritEaterRandomFloatGoal extends Goal {
    private final SpiritEaterEntity spiritEater;
    private Vec3 targetPosition;
    private final double floatSpeed;
    private final int minHeight;
    private final int maxHeight;
    private final int horizontalRange;
    private int ticksSinceTargetChange;
    private static final int TARGET_CHANGE_INTERVAL = 300;

    public SpiritEaterRandomFloatGoal(SpiritEaterEntity spiritEater) {
        this(spiritEater, 0.212, 5, 20, 20);
    }

    public SpiritEaterRandomFloatGoal(SpiritEaterEntity spiritEater, double floatSpeed, int minHeight, int maxHeight, int horizontalRange) {
        this.spiritEater = spiritEater;
        this.floatSpeed = floatSpeed;
        this.minHeight = minHeight;
        this.maxHeight = maxHeight;
        this.horizontalRange = horizontalRange;
        this.ticksSinceTargetChange = 0;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (this.spiritEater.getTarget() != null) {
            return false;
        }

        return !this.spiritEater.isAttacking();
    }

    @Override
    public boolean canContinueToUse() {
        if (this.spiritEater.getTarget() != null) {
            return false;
        }

        return !this.spiritEater.isAttacking();
    }

    @Override
    public void start() {
        this.targetPosition = this.findRandomFloatTarget();
        this.ticksSinceTargetChange = 0;
    }

    @Override
    public void stop() {
        this.targetPosition = null;
        this.ticksSinceTargetChange = 0;
    }

    @Override
    public void tick() {
        this.ticksSinceTargetChange++;

        if (this.targetPosition == null || this.hasReachedTarget() || this.ticksSinceTargetChange >= TARGET_CHANGE_INTERVAL) {
            this.targetPosition = this.findRandomFloatTarget();
            this.ticksSinceTargetChange = 0;
        }

        if (this.targetPosition == null) {
            return;
        }

        double dx = this.targetPosition.x - this.spiritEater.getX();
        double dy = this.targetPosition.y - this.spiritEater.getY();
        double dz = this.targetPosition.z - this.spiritEater.getZ();
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (distance > 0.5) {
            dx = (dx / distance) * this.floatSpeed;
            dy = (dy / distance) * this.floatSpeed;
            dz = (dz / distance) * this.floatSpeed;
            Vec3 currentMovement = this.spiritEater.getDeltaMovement();
            Vec3 targetMovement = new Vec3(dx, dy, dz);
            Vec3 smoothedMovement = currentMovement.scale(0.8).add(targetMovement.scale(0.3));
            this.spiritEater.setDeltaMovement(smoothedMovement);
            this.spiritEater.hurtMarked = true;
            double horizontalDistance = Math.sqrt(dx * dx + dz * dz);
            if (horizontalDistance > 0.001) {
                float yaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
                this.spiritEater.setYRot(this.wrapDegrees(this.spiritEater.getYRot(), yaw, 5.0F));
                this.spiritEater.yBodyRot = this.spiritEater.getYRot();
                this.spiritEater.yHeadRot = this.spiritEater.getYRot();
            }
        }
    }

    /**
     * Finds a random position to float to
     */
    private Vec3 findRandomFloatTarget() {
        Level level = this.spiritEater.level();
        double offsetX = (this.spiritEater.getRandom().nextDouble() - 0.5) * 2 * this.horizontalRange;
        double offsetZ = (this.spiritEater.getRandom().nextDouble() - 0.5) * 2 * this.horizontalRange;
        double offsetY = (this.spiritEater.getRandom().nextDouble() - 0.3) * 25.0;
        double targetX = this.spiritEater.getX() + offsetX;
        double targetY = this.spiritEater.getY() + offsetY;
        double targetZ = this.spiritEater.getZ() + offsetZ;
        targetY = Mth.clamp(targetY, level.getMinBuildHeight() + 10, BeyonderUtil.findSurfaceY(this.spiritEater,targetX, targetZ, this.spiritEater.level().dimension()) + 70);

        return new Vec3(targetX, targetY, targetZ);
    }

    private boolean hasReachedTarget() {
        if (this.targetPosition == null) {
            return true;
        }
        return this.spiritEater.distanceToSqr(this.targetPosition) < 4.0;
    }

    /**
     * Wraps degrees for smooth rotation
     */
    private float wrapDegrees(float current, float target, float maxChange) {
        float delta = Mth.wrapDegrees(target - current);
        delta = Mth.clamp(delta, -maxChange, maxChange);
        return current + delta;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }
}