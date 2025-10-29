package net.swimmingtuna.lotm.entity.EntityGoals;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.entity.Mobs.DragonEntity;
import net.swimmingtuna.lotm.entity.Mobs.LOTMob;

import java.util.EnumSet;

/**
 * AI Goal that makes dragons fly around randomly when not in combat
 * Dragons fly rarely (about twice per Minecraft day) but stay airborne for 2-3 minutes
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

        if (this.cooldownTicks > 0) {
            this.cooldownTicks--;
            return false;
        }

        if (this.dragon.getRandom().nextInt(1000) != 0) {
            return false;
        }
        if (this.dragon.getRestTime() >= 0) {
            return false;
        }


        this.targetPosition = this.findRandomFlyTarget();
        this.maxFlyTime = this.dragon.getRandom().nextInt(MAX_FLIGHT_DURATION - MIN_FLIGHT_DURATION) + MIN_FLIGHT_DURATION;
        this.flyTime = this.maxFlyTime;
        this.dragon.setIsFlying(true);

        LOTM.sendMessageToAllPlayers("Dragon starting flight session for " + (this.maxFlyTime / 20) + " seconds");
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (this.dragon.getTarget() != null) {
            return false;
        }

        // Stop if dragon can't fly anymore
        if (!this.dragon.getIsFlying()) {
            return false;
        }

        // Continue flying until time runs out
        return this.flyTime > 0;
    }

    @Override
    public void start() {
        this.flyTime = this.maxFlyTime;
    }

    @Override
    public void stop() {
        // TURN OFF FLYING STATE
        this.dragon.setIsFlying(false);

        // Set cooldown when flight session ends
        this.cooldownTicks = this.dragon.getRandom().nextInt(MAX_COOLDOWN - MIN_COOLDOWN) + MIN_COOLDOWN;
        this.targetPosition = null;
        this.flyTime = 0;

        LOTM.sendMessageToAllPlayers("Dragon landed. Cooldown: " + (this.cooldownTicks / 20) + " seconds");
    }

    @Override
    public void tick() {
        if (this.targetPosition == null) {
            return;
        }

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
        if (this.hasReachedTarget() || this.flyTime % 60 == 0) {
            this.targetPosition = this.findRandomFlyTarget();
        }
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
     * Checks if the dragon has reached the target position
     */
    private boolean hasReachedTarget() {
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