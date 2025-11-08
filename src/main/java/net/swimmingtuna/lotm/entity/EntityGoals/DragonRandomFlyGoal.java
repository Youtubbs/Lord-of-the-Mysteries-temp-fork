package net.swimmingtuna.lotm.entity.EntityGoals;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.swimmingtuna.lotm.entity.Mobs.DragonEntity;
import net.swimmingtuna.lotm.util.BeyonderUtil;

import java.util.EnumSet;

/**
 * AI Goal that makes dragons fly around randomly when not in combat
 * Dragons fly rarely (about twice per Minecraft day) but stay airborne for 2-3 minutes
 * Also handles ground movement without using pathfinding
 */
public class DragonRandomFlyGoal extends Goal {
    private final DragonEntity dragon;
    private Vec3 targetPosition;
    private int flyTime;
    private int maxFlyTime;
    private final double flySpeed;
    private final int minHeight;
    private final int maxHeight;
    private final int horizontalRange;
    private int cooldownTicks; // Cooldown between flight sessions
    private static final int MIN_COOLDOWN = 12000; // ~10 minutes (12000 ticks)
    private static final int MAX_COOLDOWN = 14400; // ~12 minutes (14400 ticks)
    private static final int MIN_FLIGHT_DURATION = 2400; // 2 minutes (2400 ticks)
    private static final int MAX_FLIGHT_DURATION = 3600;

    // Ground movement variables
    private BlockPos groundTarget;
    private int groundMovementCooldown;
    private static final int GROUND_MOVEMENT_CHECK_INTERVAL = 100; // Check every 5 seconds

    public DragonRandomFlyGoal(DragonEntity dragon) {
        this(dragon, 0.15, 10, 30, 40);
    }

    public DragonRandomFlyGoal(DragonEntity dragon, double flySpeed, int minHeight, int maxHeight, int horizontalRange) {
        this.dragon = dragon;
        this.flySpeed = flySpeed;
        this.minHeight = minHeight;
        this.maxHeight = maxHeight;
        this.horizontalRange = horizontalRange;
        this.cooldownTicks = 0;
        this.groundMovementCooldown = 0;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (this.dragon.getTarget() != null) {
            return false;
        }

        // If currently flying, continue
        if (this.flyTime > 0) {
            return true;
        }

        // Handle ground movement when not flying
        if (!this.dragon.getIsFlying() && !this.dragon.getIsResting()) {
            if (this.groundMovementCooldown > 0) {
                this.groundMovementCooldown--;
                return false;
            }

            // 1/100 chance to start walking
            if (this.dragon.getRandom().nextInt(100) == 0) {
                this.groundTarget = this.findRandomGroundTarget();
                if (this.groundTarget != null) {
                    return true;
                }
            }
            return false;
        }

        if (this.cooldownTicks > 0) {
            this.cooldownTicks--;
            return false;
        }

        if (this.dragon.getRandom().nextInt(1000) != 0) {
            return false;
        }

        if (this.dragon.getIsResting()) {
            return false;
        }

        this.targetPosition = this.findRandomFlyTarget();
        this.maxFlyTime = this.dragon.getRandom().nextInt(MAX_FLIGHT_DURATION - MIN_FLIGHT_DURATION) + MIN_FLIGHT_DURATION;
        this.flyTime = this.maxFlyTime;
        this.dragon.setIsFlying(true);

        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (this.dragon.getTarget() != null) {
            return false;
        }

        // Handle flying
        if (this.dragon.getIsFlying()) {
            return this.flyTime > 0;
        }

        // Handle ground movement
        if (this.groundTarget != null) {
            // Stop if reached target or target is too far away
            double distanceToTarget = this.dragon.position().distanceTo(Vec3.atBottomCenterOf(this.groundTarget));
            return distanceToTarget > 2.0 && distanceToTarget < this.horizontalRange * 2;
        }

        return false;
    }

    @Override
    public void start() {
        if (this.dragon.getIsFlying()) {
            this.flyTime = this.maxFlyTime;
        }
    }

    @Override
    public void stop() {
        if (!BeyonderUtil.inCombat(this.dragon)) {
            this.dragon.setIsFlying(false);
        }
        this.cooldownTicks = this.dragon.getRandom().nextInt(MAX_COOLDOWN - MIN_COOLDOWN) + MIN_COOLDOWN;
        this.targetPosition = null;
        this.flyTime = 0;

        // Reset ground movement
        this.groundTarget = null;
        this.groundMovementCooldown = GROUND_MOVEMENT_CHECK_INTERVAL;
    }

    @Override
    public void tick() {
        // Handle flying movement
        if (this.dragon.getIsFlying() && this.targetPosition != null) {
            this.tickFlyingMovement();
            return;
        }

        // Handle ground movement
        if (this.groundTarget != null) {
            this.tickGroundMovement();
        }
    }

    /**
     * Handles flying movement logic
     */
    private void tickFlyingMovement() {
        this.flyTime--;

        // Calculate direction to target
        double dx = this.targetPosition.x - this.dragon.getX();
        double dy = this.targetPosition.y - this.dragon.getY();
        double dz = this.targetPosition.z - this.dragon.getZ();
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);

        if (distance > 0.5) {
            dx = (dx / distance) * this.flySpeed;
            dy = (dy / distance) * this.flySpeed;
            dz = (dz / distance) * this.flySpeed;

            Vec3 currentMovement = this.dragon.getDeltaMovement();
            Vec3 targetMovement = new Vec3(dx, dy, dz);
            Vec3 smoothedMovement = currentMovement.scale(0.7).add(targetMovement.scale(0.3));

            this.dragon.setDeltaMovement(smoothedMovement);
            this.dragon.hurtMarked = true;

            double horizontalDistance = Math.sqrt(dx * dx + dz * dz);
            float yaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
            float pitch = (float) -(Mth.atan2(dy, horizontalDistance) * (180.0 / Math.PI));

            this.dragon.setYRot(this.wrapDegrees(this.dragon.getYRot(), yaw, 10.0F));
            this.dragon.yBodyRot = this.dragon.getYRot();
            this.dragon.yHeadRot = this.dragon.getYRot();
        }

        // Pick new target position every 3 seconds or when reached current target
        if (this.hasReachedFlyTarget() || this.flyTime % 60 == 0) {
            this.targetPosition = this.findRandomFlyTarget();
        }
    }

    /**
     * Handles ground movement logic without pathfinding
     */
    private void tickGroundMovement() {
        Vec3 targetVec = Vec3.atBottomCenterOf(this.groundTarget);
        double dx = targetVec.x - this.dragon.getX();
        double dz = targetVec.z - this.dragon.getZ();
        double horizontalDistance = Math.sqrt(dx * dx + dz * dz);

        if (horizontalDistance < 2.0) {
            // Reached target
            this.groundTarget = null;
            this.groundMovementCooldown = GROUND_MOVEMENT_CHECK_INTERVAL;
            return;
        }

        // Check for obstacles in the path
        if (this.hasObstacleInPath(targetVec)) {
            // Try to fly over the obstacle
            if (!this.dragon.getIsFlying()) {
                this.dragon.setIsFlying(true);
                // Set a flying target above the obstacle
                Level level = this.dragon.level();
                BlockPos obstaclePos = this.findObstaclePosition(targetVec);
                if (obstaclePos != null) {
                    int clearHeight = this.findClearHeightAbove(obstaclePos);
                    this.targetPosition = new Vec3(
                            targetVec.x,
                            clearHeight + 5,
                            targetVec.z
                    );
                    this.flyTime = 200; // Give enough time to fly over
                    this.maxFlyTime = 200;
                }
                return;
            }
        }

        // Calculate movement direction
        double moveSpeed = 0.35; // Use dragon's movement speed
        dx = (dx / horizontalDistance) * moveSpeed;
        dz = (dz / horizontalDistance) * moveSpeed;

        // Apply movement
        Vec3 movement = new Vec3(dx, this.dragon.getDeltaMovement().y, dz);
        this.dragon.setDeltaMovement(movement);
        this.dragon.hurtMarked = true;

        // Update rotation to face target
        float yaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        this.dragon.setYRot(this.wrapDegrees(this.dragon.getYRot(), yaw, 10.0F));
        this.dragon.yBodyRot = this.dragon.getYRot();
        this.dragon.yHeadRot = this.dragon.getYRot();
    }

    /**
     * Checks if there are obstacles in the path to the target
     */
    private boolean hasObstacleInPath(Vec3 target) {
        Level level = this.dragon.level();
        Vec3 start = this.dragon.position();

        // Sample points along the path
        int samples = 5;
        for (int i = 1; i <= samples; i++) {
            double t = (double) i / samples;
            Vec3 checkPos = start.add(target.subtract(start).scale(t));
            BlockPos blockPos = new BlockPos((int) checkPos.x, (int) checkPos.y, (int) checkPos.z);

            // Check if there's a solid block at head height
            if (!level.isEmptyBlock(blockPos) || !level.isEmptyBlock(blockPos.above())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Finds the position of the obstacle in the path
     */
    private BlockPos findObstaclePosition(Vec3 target) {
        Level level = this.dragon.level();
        Vec3 start = this.dragon.position();

        // Sample points along the path to find first obstacle
        int samples = 10;
        for (int i = 1; i <= samples; i++) {
            double t = (double) i / samples;
            Vec3 checkPos = start.add(target.subtract(start).scale(t));
            BlockPos blockPos = new BlockPos((int) checkPos.x, (int) checkPos.y, (int) checkPos.z);

            if (!level.isEmptyBlock(blockPos) || !level.isEmptyBlock(blockPos.above())) {
                return blockPos;
            }
        }
        return null;
    }

    /**
     * Finds a clear height above the given position
     */
    private int findClearHeightAbove(BlockPos pos) {
        Level level = this.dragon.level();
        int maxCheck = 20; // Don't check too high

        for (int y = 0; y < maxCheck; y++) {
            BlockPos checkPos = pos.above(y);
            if (level.isEmptyBlock(checkPos) &&
                    level.isEmptyBlock(checkPos.above()) &&
                    level.isEmptyBlock(checkPos.above(2))) {
                return checkPos.getY();
            }
        }
        return pos.getY() + maxCheck; // Default to high up
    }

    /**
     * Finds a random ground position to walk to
     */
    private BlockPos findRandomGroundTarget() {
        Level level = this.dragon.level();

        for (int attempt = 0; attempt < 10; attempt++) {
            double offsetX = (this.dragon.getRandom().nextDouble() - 0.5) * 2 * this.horizontalRange;
            double offsetZ = (this.dragon.getRandom().nextDouble() - 0.5) * 2 * this.horizontalRange;

            BlockPos targetPos = new BlockPos(
                    (int) (this.dragon.getX() + offsetX),
                    (int) this.dragon.getY(),
                    (int) (this.dragon.getZ() + offsetZ)
            );

            // Find ground level
            while (targetPos.getY() > level.getMinBuildHeight() && level.isEmptyBlock(targetPos)) {
                targetPos = targetPos.below();
            }

            // Move up to surface
            while (targetPos.getY() < level.getMaxBuildHeight() && !level.isEmptyBlock(targetPos)) {
                targetPos = targetPos.above();
            }

            // Check if position is valid (has solid ground below and space above)
            if (targetPos.getY() > level.getMinBuildHeight() &&
                    targetPos.getY() < level.getMaxBuildHeight() &&
                    !level.isEmptyBlock(targetPos.below()) &&
                    level.isEmptyBlock(targetPos) &&
                    level.isEmptyBlock(targetPos.above())) {
                return targetPos;
            }
        }

        return null;
    }

    /**
     * Finds a random position to fly to
     */
    private Vec3 findRandomFlyTarget() {
        Level level = this.dragon.level();
        double offsetX = (this.dragon.getRandom().nextDouble() - 0.5) * 2 * this.horizontalRange;
        double offsetZ = (this.dragon.getRandom().nextDouble() - 0.5) * 2 * this.horizontalRange;
        double targetX = this.dragon.getX() + offsetX;
        double targetZ = this.dragon.getZ() + offsetZ;
        BlockPos groundPos = new BlockPos((int) targetX, (int) this.dragon.getY(), (int) targetZ);

        while (groundPos.getY() > level.getMinBuildHeight() && level.isEmptyBlock(groundPos)) {
            groundPos = groundPos.below();
        }

        int heightAboveGround = this.dragon.getRandom().nextInt(this.maxHeight - this.minHeight) + this.minHeight;
        double targetY = groundPos.getY() + heightAboveGround;
        targetY = Mth.clamp(targetY, level.getMinBuildHeight() + 10, level.getMaxBuildHeight() - 10);

        return new Vec3(targetX, targetY, targetZ);
    }

    /**
     * Checks if the dragon has reached the flying target position
     */
    private boolean hasReachedFlyTarget() {
        if (this.targetPosition == null) {
            return true;
        }
        return this.dragon.distanceToSqr(this.targetPosition) < 9.0; // Within 3 blocks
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