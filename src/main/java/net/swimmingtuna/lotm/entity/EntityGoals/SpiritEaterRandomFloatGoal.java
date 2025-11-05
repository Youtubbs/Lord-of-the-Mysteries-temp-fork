package net.swimmingtuna.lotm.entity.EntityGoals;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.swimmingtuna.lotm.entity.Mobs.SpiritEaterEntity;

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
    private static final int TARGET_CHANGE_INTERVAL = 60; // Change target every 3 seconds

    public SpiritEaterRandomFloatGoal(SpiritEaterEntity spiritEater) {
        this(spiritEater, 0.08, 5, 15, 20);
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
        // Don't float randomly if we have a target
        if (this.spiritEater.getTarget() != null) {
            return false;
        }

        // Don't float if attacking
        if (this.spiritEater.isAttacking()) {
            return false;
        }

        // Always try to float when not in combat
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        // Stop if we get a target
        if (this.spiritEater.getTarget() != null) {
            return false;
        }

        // Stop if we start attacking
        if (this.spiritEater.isAttacking()) {
            return false;
        }

        return true;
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

        // Pick new target position when reached or after interval
        if (this.targetPosition == null || this.hasReachedTarget() || this.ticksSinceTargetChange >= TARGET_CHANGE_INTERVAL) {
            this.targetPosition = this.findRandomFloatTarget();
            this.ticksSinceTargetChange = 0;
        }

        if (this.targetPosition == null) {
            return;
        }

        // Calculate direction to target
        double dx = this.targetPosition.x - this.spiritEater.getX();
        double dy = this.targetPosition.y - this.spiritEater.getY();
        double dz = this.targetPosition.z - this.spiritEater.getZ();
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);

        if (distance > 0.5) {
            // Normalize and scale by float speed
            dx = (dx / distance) * this.floatSpeed;
            dy = (dy / distance) * this.floatSpeed;
            dz = (dz / distance) * this.floatSpeed;

            // Smooth movement for more ethereal floating
            Vec3 currentMovement = this.spiritEater.getDeltaMovement();
            Vec3 targetMovement = new Vec3(dx, dy, dz);
            Vec3 smoothedMovement = currentMovement.scale(0.8).add(targetMovement.scale(0.2));

            this.spiritEater.setDeltaMovement(smoothedMovement);
            this.spiritEater.hurtMarked = true;

            // Update rotation to face movement direction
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

        // Random offset from current position
        double offsetX = (this.spiritEater.getRandom().nextDouble() - 0.5) * 2 * this.horizontalRange;
        double offsetZ = (this.spiritEater.getRandom().nextDouble() - 0.5) * 2 * this.horizontalRange;

        double targetX = this.spiritEater.getX() + offsetX;
        double targetZ = this.spiritEater.getZ() + offsetZ;

        // Find ground level
        BlockPos groundPos = new BlockPos((int) targetX, (int) this.spiritEater.getY(), (int) targetZ);
        while (groundPos.getY() > level.getMinBuildHeight() && level.isEmptyBlock(groundPos)) {
            groundPos = groundPos.below();
        }

        // Random height above ground
        int heightAboveGround = this.spiritEater.getRandom().nextInt(this.maxHeight - this.minHeight) + this.minHeight;
        double targetY = groundPos.getY() + heightAboveGround;

        // Clamp to valid world bounds
        targetY = Mth.clamp(targetY, level.getMinBuildHeight() + 5, level.getMaxBuildHeight() - 5);

        return new Vec3(targetX, targetY, targetZ);
    }

    /**
     * Checks if the spirit eater has reached the target position
     */
    private boolean hasReachedTarget() {
        if (this.targetPosition == null) {
            return true;
        }
        // Within 2 blocks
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