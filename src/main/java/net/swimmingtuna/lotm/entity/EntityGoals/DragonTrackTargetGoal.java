package net.swimmingtuna.lotm.entity.EntityGoals;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.swimmingtuna.lotm.entity.Mobs.LOTMob;

import java.util.EnumSet;

public class DragonTrackTargetGoal extends TargetGoal {
    private static final TargetingConditions TRACK_TARGET_CONDITIONS =
            TargetingConditions.forCombat().ignoreLineOfSight().range(100.0);

    private final LOTMob dragon;
    private LivingEntity persistentTarget;
    private int persistTime;
    private int cooldown = 0;

    public DragonTrackTargetGoal(LOTMob dragon) {
        super(dragon, false);
        this.dragon = dragon;
        this.setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        if (cooldown > 0) {
            cooldown--;
            return false;
        }
        LivingEntity currentTarget = this.dragon.getTarget();
        if (currentTarget != null && currentTarget.isAlive()) {
            this.persistentTarget = currentTarget;
            this.persistTime = 0;
            return true;
        }
        if (this.persistentTarget != null && this.persistentTarget.isAlive()) {
            double followRange = this.dragon.getAttributeValue(Attributes.FOLLOW_RANGE);
            double distanceSqr = this.dragon.distanceToSqr(this.persistentTarget);
            return distanceSqr <= followRange * followRange;
        }

        return false;
    }

    @Override
    public boolean canContinueToUse() {
        if (this.persistentTarget == null || !this.persistentTarget.isAlive()) {
            return false;
        }
        if (this.persistTime++ > 1800) {
            this.persistentTarget = null;
            return false;
        }

        double extendedRange = 200.0;
        return this.dragon.distanceToSqr(this.persistentTarget) <= extendedRange * extendedRange;
    }

    @Override
    public void start() {
        this.dragon.setTarget(this.persistentTarget);
        super.start();
    }

    @Override
    public void stop() {
        this.persistentTarget = null;
        this.persistTime = 0;
        this.cooldown = 20;
        super.stop();
    }

    @Override
    public void tick() {
        if (this.persistentTarget != null) {
            this.dragon.setTarget(this.persistentTarget);
            this.dragon.forceLookAtEntity(this.persistentTarget);
        }
    }
}