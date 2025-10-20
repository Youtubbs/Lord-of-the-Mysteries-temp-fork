package net.swimmingtuna.lotm.entity.EntityGoals;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.swimmingtuna.lotm.entity.Mobs.ShadowlessDemonicWolfEntity;

import java.util.EnumSet;

public class DemonicWolfTrackTargetGoal extends TargetGoal {
    private static final TargetingConditions TRACK_TARGET_CONDITIONS =
            TargetingConditions.forCombat().ignoreLineOfSight().range(100.0);

    private final ShadowlessDemonicWolfEntity wolf;
    private LivingEntity persistentTarget;
    private int persistTime;
    private int cooldown = 0;

    public DemonicWolfTrackTargetGoal(ShadowlessDemonicWolfEntity wolf) {
        super(wolf, false);
        this.wolf = wolf;
        this.setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        if (cooldown > 0) {
            cooldown--;
            return false;
        }
        LivingEntity currentTarget = this.wolf.getTarget();
        if (currentTarget != null && currentTarget.isAlive()) {
            this.persistentTarget = currentTarget;
            this.persistTime = 0;
            return true;
        }
        if (this.persistentTarget != null && this.persistentTarget.isAlive()) {
            double followRange = this.wolf.getAttributeValue(Attributes.FOLLOW_RANGE);
            double distanceSqr = this.wolf.distanceToSqr(this.persistentTarget);
            return distanceSqr <= followRange * followRange;
        }

        return false;
    }

    @Override
    public boolean canContinueToUse() {
        if (this.persistentTarget == null || !this.persistentTarget.isAlive()) {
            return false;
        }
        if (this.persistTime++ > 1200) {
            this.persistentTarget = null;
            return false;
        }

        double extendedRange = 100.0;
        return this.wolf.distanceToSqr(this.persistentTarget) <= extendedRange * extendedRange;
    }

    @Override
    public void start() {
        this.wolf.setTarget(this.persistentTarget);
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
            this.wolf.setTarget(this.persistentTarget);
            this.wolf.getLookControl().setLookAt(this.persistentTarget, 180.0F, 180.0F);
        }
    }
}