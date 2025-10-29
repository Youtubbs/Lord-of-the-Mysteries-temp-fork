package net.swimmingtuna.lotm.entity.EntityGoals;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.swimmingtuna.lotm.entity.Mobs.DragonEntity;

import java.util.EnumSet;

public class DragonAttackGoal extends Goal {
    private final DragonEntity dragon;
    private LivingEntity target;
    private int attackTicks;
    private AttackType currentAttackType;

    private static final int FIRE_BREATH_DURATION = 54;
    private static final int SLASH_DURATION = 45;
    private static final int BITE_DURATION = 56;
    private static final float MIN_FIRE_DISTANCE = 25.0F;
    private static final float MIN_SLASH_DISTANCE = 15.0F;
    private static final float MAX_SLASH_DISTANCE = 24.0F;
    private static final float MAX_BITE_DISTANCE = 15.0F;

    private enum AttackType {
        FIRE_BREATH,
        SLASH,
        BITE,
        NONE
    }

    public DragonAttackGoal(DragonEntity dragon) {
        this.dragon = dragon;
        this.currentAttackType = AttackType.NONE;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        this.target = this.dragon.getTarget();
        if (this.target == null || !this.target.isAlive()) {
            return false;
        }

        // Check if cooldown is ready
        if (this.dragon.getAttackCooldown() > 0) {
            return false;
        }

        float distanceToTarget = this.dragon.distanceTo(this.target);

        // Determine which attack to use based on distance
        if (distanceToTarget < MAX_BITE_DISTANCE) {
            this.currentAttackType = AttackType.BITE;
            return true;
        } else if (distanceToTarget >= MIN_SLASH_DISTANCE && distanceToTarget <= MAX_SLASH_DISTANCE) {
            this.currentAttackType = AttackType.SLASH;
            return true;
        } else if (distanceToTarget >= MIN_FIRE_DISTANCE) {
            this.currentAttackType = AttackType.FIRE_BREATH;
            return true;
        }

        return false;
    }

    @Override
    public boolean canContinueToUse() {
        return this.attackTicks > 0 && this.target != null && this.target.isAlive();
    }

    @Override
    public void start() {
        // Stop navigation and face the target
        this.dragon.getNavigation().stop();
        this.dragon.forceLookAtEntity(this.target);

        // Trigger appropriate attack based on type
        switch (this.currentAttackType) {
            case FIRE_BREATH:
                this.dragon.triggerFire();
                this.attackTicks = FIRE_BREATH_DURATION;
                this.dragon.setAttackCooldown(200);
                break;
            case SLASH:
                this.dragon.triggerSlash();
                this.attackTicks = SLASH_DURATION;
                this.dragon.setAttackCooldown(80);
                break;
            case BITE:
                this.dragon.triggerBite();
                this.attackTicks = BITE_DURATION;
                this.dragon.setAttackCooldown(160);
                break;
            default:
                this.attackTicks = 0;
                break;
        }
    }

    @Override
    public void stop() {
        this.attackTicks = 0;
        this.currentAttackType = AttackType.NONE;
        this.target = null;
    }

    @Override
    public void tick() {
        if (this.attackTicks > 0) {
            if (this.target != null && this.target.isAlive()) {
                this.dragon.forceLookAtEntity(this.target);
            }

            this.attackTicks--;
        }
    }
}