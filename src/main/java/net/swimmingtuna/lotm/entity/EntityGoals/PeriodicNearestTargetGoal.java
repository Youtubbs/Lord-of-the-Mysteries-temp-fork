package net.swimmingtuna.lotm.entity.EntityGoals;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.phys.AABB;
import net.swimmingtuna.lotm.util.BeyonderUtil;

import java.util.List;

/**
 * AI Goal that makes an entity target the nearest living entity periodically
 */
public class PeriodicNearestTargetGoal extends TargetGoal {
    private final int intervalTicks;
    private int ticksSinceLastSearch;
    private final double searchRange;

    /**
     * @param mob The mob using this goal
     * @param intervalTicks How often to search for targets (in ticks, 20 ticks = 1 second)
     * @param searchRange The range to search for targets
     */
    public PeriodicNearestTargetGoal(Mob mob, int intervalTicks, double searchRange) {
        super(mob, false);
        this.intervalTicks = intervalTicks;
        this.searchRange = searchRange;
        this.ticksSinceLastSearch = 0;
    }

    /**
     * Convenience constructor with default 50 second interval
     */
    public PeriodicNearestTargetGoal(Mob mob) {
        this(mob, 1000, 50.0); // 1000 ticks = 50 seconds, 50 block range
    }

    @Override
    public boolean canUse() {
        this.ticksSinceLastSearch++;

        // Only search at the specified interval
        if (this.ticksSinceLastSearch < this.intervalTicks) {
            return false;
        }

        // Reset counter
        this.ticksSinceLastSearch = 0;

        // Find nearest target
        LivingEntity nearestTarget = findNearestTarget();

        if (nearestTarget != null) {
            this.mob.setTarget(nearestTarget);
            return true;
        }

        return false;
    }

    @Override
    public boolean canContinueToUse() {
        // Let other goals handle whether to keep the target
        return false;
    }

    @Override
    public void start() {
        super.start();
    }

    /**
     * Finds the nearest living entity within range
     */
    private LivingEntity findNearestTarget() {
        AABB searchBox = this.mob.getBoundingBox().inflate(this.searchRange);
        List<LivingEntity> nearbyEntities = this.mob.level().getEntitiesOfClass(
                LivingEntity.class,
                searchBox,
                this::isValidTarget
        );

        if (nearbyEntities.isEmpty()) {
            return null;
        }

        // Find the closest entity
        LivingEntity nearest = null;
        double closestDistance = Double.MAX_VALUE;

        for (LivingEntity entity : nearbyEntities) {
            double distance = this.mob.distanceToSqr(entity);
            if (distance < closestDistance) {
                closestDistance = distance;
                nearest = entity;
            }
        }

        return nearest;
    }

    /**
     * Checks if an entity is a valid target
     */
    private boolean isValidTarget(LivingEntity entity) {
        // Don't target self
        if (entity == this.mob) {
            return false;
        }

        // Don't target same type
        if (entity.getClass() == this.mob.getClass()) {
            return false;
        }

        // Don't target allies (if using BeyonderUtil)
        if (BeyonderUtil.isEntityAlly(this.mob, entity)) {
            return false;
        }

        // Don't target dead entities
        if (!entity.isAlive()) {
            return false;
        }

        // Don't target creative/spectator players
        if (entity instanceof net.minecraft.world.entity.player.Player player) {
            if (player.isSpectator() || player.isCreative()) {
                return false;
            }
        }

        return true;
    }
}