package net.swimmingtuna.lotm.entity.Mobs;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.swimmingtuna.lotm.entity.DragonBreathEntity;
import net.swimmingtuna.lotm.entity.EntityGoals.DragonAttackGoal;
import net.swimmingtuna.lotm.entity.EntityGoals.DragonRandomFlyGoal;
import net.swimmingtuna.lotm.entity.EntityGoals.PeriodicNearestTargetGoal;
import net.swimmingtuna.lotm.entity.EntityGoals.TrackTargetGoal;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.init.EntityInit;
import net.swimmingtuna.lotm.init.ItemInit;
import net.swimmingtuna.lotm.init.ParticleInit;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animatable.instance.SingletonAnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.core.object.PlayState;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class DragonEntity extends LOTMob implements GeoEntity {

    private AnimatableInstanceCache cache = new SingletonAnimatableInstanceCache(this);

    private static final EntityDataAccessor<Integer> ATTACK_COOLDOWN = SynchedEntityData.defineId(DragonEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ANIMATION_STATE = SynchedEntityData.defineId(DragonEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DRAGON_SEQUENCE = SynchedEntityData.defineId(DragonEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> IS_SPECTATOR = SynchedEntityData.defineId(DragonEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> REST_TIME = SynchedEntityData.defineId(DragonEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TEXTURE_CHOICE = SynchedEntityData.defineId(DragonEntity.class, EntityDataSerializers.INT);

    // Animation tick counters
    private static final EntityDataAccessor<Integer> FIRE_TICKS = SynchedEntityData.defineId(DragonEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BITE_TICKS = SynchedEntityData.defineId(DragonEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SLASH_TICKS = SynchedEntityData.defineId(DragonEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FLY_TRANSITION_TICKS = SynchedEntityData.defineId(DragonEntity.class, EntityDataSerializers.INT);

    // Animation state flags
    private static final EntityDataAccessor<Boolean> IS_FIRING = SynchedEntityData.defineId(DragonEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> IS_BITING = SynchedEntityData.defineId(DragonEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> IS_SLASHING = SynchedEntityData.defineId(DragonEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> WAS_FLYING = SynchedEntityData.defineId(DragonEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> IS_RESTING = SynchedEntityData.defineId(DragonEntity.class, EntityDataSerializers.BOOLEAN);

    private static final int FIRE_DURATION = 54;
    private static final int BITE_DURATION = 56;
    private static final int SLASH_DURATION = 45;
    private static final int FLY_TRANSITION_DELAY = 5;
    private static final UUID HEALTH_ADDITION_DRAGON = UUID.fromString("55a8b1a9-e56c-443a-ae85-277ff0d89788");

    public enum DragonAnimationState {
        IDLE(0),
        WALK(1),
        FLY(2),
        FIRE(3),
        BITE(4),
        SLASH(5),
        REST(6);

        private final int id;

        DragonAnimationState(int id) {
            this.id = id;
        }

        public int getId() {
            return id;
        }

        public static DragonAnimationState fromId(int id) {
            for (DragonAnimationState state : values()) {
                if (state.id == id) {
                    return state;
                }
            }
            return IDLE;
        }
    }

    public DragonEntity(EntityType<? extends DragonEntity> dragonEntityEntityType, Level level) {
        super(dragonEntityEntityType, level);
        int random = (int) BeyonderUtil.getPositiveRandomInRange(10);
        this.setTextureChoice(random);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new DragonAttackGoal(this));
        this.goalSelector.addGoal(2, new DragonRandomFlyGoal(this, this.getFlySpeed(), 50, 150, 300));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0D));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        this.targetSelector.addGoal(2, new TrackTargetGoal(this));
        this.targetSelector.addGoal(3, new PeriodicNearestTargetGoal(this, 2000, 100));

    }

    @Override
    public float getFlySpeed() {
        float flySpeed = 0.8f;
        if (this.getCurrentSequence() == 5) {
            flySpeed = 0.9f;
        }
        if (this.getCurrentSequence() == 4) {
            flySpeed = 1.2f;
        }
        if (this.getCurrentSequence() == 3) {
            flySpeed = 1.4f;
        }
        return flySpeed;
    }


    @Override
    public int getIdealDistanceFromTarget() {
        int distance = 4;
        if (this.getAttackCooldown() == 0) {
            return 10 + (40 - (this.getCurrentSequence() * 5));
        }
        if (this.getCurrentSequence() == 5) {
            distance = 15;
        }
        if (this.getCurrentSequence() == 4) {
            distance = 25;
        }
        if (this.getCurrentSequence() == 3) {
            distance = 40;
        }
        return distance;
    }

    @Override
    public double getEyeY() {
        double amount = 2;
        if (this.getCurrentSequence() == 5) {
            amount = 4.2;
        } else if (this.getCurrentSequence() == 4) {
            amount = 7.0;
        } else if (this.getCurrentSequence() == 3) {
            amount = 20.0;
        }
        return this.getY() + amount;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double pDistance) {
        return pDistance < 1000000;
    }

    @Override
    public boolean shouldRender(double pX, double pY, double pZ) {
        return true;
    }

    @Override
    public @NotNull AABB getBoundingBoxForCulling() {
        return new AABB(
                this.getX() - 3000,
                this.getY() - 3000,
                this.getZ() - 3000,
                this.getX() + 3000,
                this.getY() + 3000,
                this.getZ() + 3000
        );
    }

    @Override
    public void setTarget(@Nullable LivingEntity pTarget) {
        if (pTarget == this) {
            return;
        }

        super.setTarget(pTarget);
    }

    @Override
    public void handleFlyingWithTarget(LivingEntity target) {
        this.getNavigation().stop();
        boolean targetCanFly = BeyonderUtil.canFly(target);
        double idealDistance = this.getIdealDistanceFromTarget();
        double currentDistance = this.distanceTo(target);

        double deltaX = this.getX() - target.getX();
        double deltaY = this.getY() - target.getY();
        double deltaZ = this.getZ() - target.getZ();
        double distance = Math.sqrt(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ);
        if (distance > 0.1) {
            deltaX /= distance;
            deltaY /= distance;
            deltaZ /= distance;
            double targetX = target.getX() + deltaX * idealDistance;
            double targetY = target.getY() + deltaY * idealDistance + -3.0;
            double targetZ = target.getZ() + deltaZ * idealDistance;
            double moveStrength = this.getFlySpeed() / 40;
            if (targetCanFly) {
                double surfaceY = BeyonderUtil.findSurfaceY(this, target.getX(), target.getZ(), this.level().dimension());
                double maxY = surfaceY + 30.0;
                if (targetY > maxY) {
                    targetY = maxY;
                }
            }
            if (Math.abs(currentDistance - idealDistance) > 1.0) {
                double moveX = (targetX - this.getX()) * moveStrength;
                double moveY = (targetY - this.getY()) * moveStrength;
                double moveZ = (targetZ - this.getZ()) * moveStrength;
                this.setDeltaMovement(this.getDeltaMovement().add(moveX, moveY, moveZ));
                this.hurtMarked = true;
            }
        }
        if (distance >= 7) {
            forceLookAtEntity(target);
        }
    }


    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide()) {
            if (this.tickCount == 5) {
                AttributeInstance maxHealth = this.getAttribute(Attributes.MAX_HEALTH);
                int newHealth = 300;
                if (this.getCurrentSequence() == 6) {
                    newHealth = 500;
                }
                if (this.getCurrentSequence() == 5) {
                    newHealth = 800;
                }
                if (this.getCurrentSequence() == 4) {
                    newHealth = 1300;
                }
                if (this.getCurrentSequence() == 3) {
                    newHealth = 2000;
                }
                if (maxHealth != null) {
                    maxHealth.setBaseValue(newHealth);
                    this.setHealth(newHealth);
                    //maxHealth.addPermanentModifier(new AttributeModifier(HEALTH_ADDITION_DRAGON, "DRAGON HEALTH ADDITION", newHealth - 600, AttributeModifier.Operation.ADDITION));
                }
                this.setHealth(newHealth);
            }
            if (this.tickCount % 100000 == 0) {
                int multipliedTickCount = this.tickCount * 100000;
                if (this.tickCount > multipliedTickCount * 2) { //10 DAYS
                    if (this.getCurrentPathway() == null || this.getCurrentSequence() > 6) {
                        this.setPathway(BeyonderClassInit.SPECTATOR.get());
                        this.setSequence(6);
                        AttributeInstance maxHealth = this.getAttribute(Attributes.MAX_HEALTH);
                        if (maxHealth != null) {
                            maxHealth.setBaseValue(800);
                        }
                    }
                }
                if (this.tickCount > multipliedTickCount * 5) { //25 DAYS
                    this.setPathway(BeyonderClassInit.SPECTATOR.get());
                    this.setSequence(5);
                    AttributeInstance maxHealth = this.getAttribute(Attributes.MAX_HEALTH);
                    if (maxHealth != null) {
                        maxHealth.setBaseValue(1100);
                    }
                }
                if (this.tickCount > multipliedTickCount * 10) { //50 DAYS
                    this.setPathway(BeyonderClassInit.SPECTATOR.get());
                    this.setSequence(4);
                    AttributeInstance maxHealth = this.getAttribute(Attributes.MAX_HEALTH);
                    if (maxHealth != null) {
                        maxHealth.setBaseValue(2000);
                    }
                }
                if (this.tickCount > multipliedTickCount * 20) { //100 DAYS
                    this.setPathway(BeyonderClassInit.SPECTATOR.get());
                    this.setSequence(3);
                    AttributeInstance maxHealth = this.getAttribute(Attributes.MAX_HEALTH);
                    if (maxHealth != null) {
                        maxHealth.setBaseValue(3400);
                    }
                }
            }
            if (BeyonderUtil.inCombat(this)) {
                LivingEntity attacker = this.getLastAttacker();
                if (attacker != null && attacker.distanceTo(this) < 40 && attacker != this) {
                    this.setTarget(attacker);
                }
                if (this.getTarget() != null && this.tickCount % 40 == 0 && this.getBiteTicks() == 0 && this.getSlashTicks() == 0 && this.getFireTicks() == 0) {
                    for (LivingEntity entity : this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(6.0 + (10 - this.getCurrentSequence())))) {
                        if (entity instanceof DragonEntity) continue;
                        if (BeyonderUtil.isLookingAt(this, entity, 90)) {
                            entity.hurt(this.level().damageSources().mobAttack(this), 70.0F * this.getDamageMultiplier());
                        }
                    }
                }
            }
            int fireTickCounter = this.getFireTicks();
            int slashTickCounter = this.getSlashTicks();
            int biteTickCounter = this.getBiteTicks();
            if (fireTickCounter == 28) {
                dragonBreath();
            }
            if (slashTickCounter == 21) {
                performSlashAttack();
            }
            if (biteTickCounter == 25) {
                for (LivingEntity entity : this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(12.0 + (20 - this.getCurrentSequence() * 2)))) {
                    if (entity instanceof DragonEntity) continue;
                    if (BeyonderUtil.isLookingAt(this, entity, 90)) {
                        entity.hurt(this.level().damageSources().mobAttack(this), 130.0F * this.getDamageMultiplier());
                        BeyonderUtil.applyParalysis(entity, 40);
                    }
                }
            }

            if (this.tickCount % 12000 == 0 && this.tickCount >= 1) {
                this.setIsResting(true);
            }
            if (this.getAttackCooldown() >= 1) {
                this.setAttackCooldown(this.getAttackCooldown() - 1);
            }
            if (this.getIsResting()) {
                this.setRestTime(this.getRestTime() + 1);
            }
            if (this.getRestTime() >= 4800) {
                this.setIsResting(false);
                this.setRestTime(0);
            }
            if (this.getTarget() != null) {
                double distance = this.getTarget().distanceTo(this);
                if (distance <= 32.0D && !this.getIsFlying()) {
                    this.getNavigation().moveTo(this.getTarget(), 1.4D);
                } else if (this.getIsFlying()) {
                    this.forceLookAtEntity(this.getTarget());
                }
            } else {
                if (this.onGround() && !BeyonderUtil.inCombat(this)) {
                    this.setIsFlying(false);
                }
            }
            int fireTicks = getFireTicks();
            if (fireTicks > 0) {
                fireTicks--;
                setFireTicks(fireTicks);
                if (fireTicks == 0) {
                    setIsFiring(false);
                    setAnimationState(DragonAnimationState.IDLE);
                }
            }

            int biteTicks = getBiteTicks();
            if (biteTicks > 0) {
                biteTicks--;
                setBiteTicks(biteTicks);
                if (biteTicks == 0) {
                    setIsBiting(false);
                    setAnimationState(DragonAnimationState.IDLE);
                }
            }

            int slashTicks = getSlashTicks();
            if (slashTicks > 0) {
                slashTicks--;
                setSlashTicks(slashTicks);
                if (slashTicks == 0) {
                    setIsSlashing(false);
                    setAnimationState(DragonAnimationState.IDLE);
                }
            }

            boolean isFlyingNow = !this.onGround();
            int flyTransitionTicks = getFlyTransitionTicks();
            if (isFlyingNow) {
                flyTransitionTicks = FLY_TRANSITION_DELAY;
                setWasFlying(true);
                setFlyTransitionTicks(flyTransitionTicks);
            } else if (flyTransitionTicks > 0) {
                flyTransitionTicks--;
                setFlyTransitionTicks(flyTransitionTicks);
                if (flyTransitionTicks == 0) {
                    setWasFlying(false);
                }
            }

            if (!isFiring() && !isBiting() && !isSlashing()) {
                updateMovementAnimation();
            }
        }
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource pSource) {
        if (pSource.is(DamageTypeTags.IS_FIRE)) {
            return true;
        }
        return super.isInvulnerableTo(pSource);
    }

    private void performSlashAttack() {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        for (LivingEntity entity : this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(20.0 + (20 - this.getCurrentSequence() * 2)))) {
            if (entity instanceof DragonEntity) continue;
            if (BeyonderUtil.isLookingAt(this, entity, 90)) {
                entity.hurt(this.level().damageSources().mobAttack(this), 90.0F * this.getDamageMultiplier());
                BeyonderUtil.applyBleeding(entity, 200, 7 - this.getCurrentSequence());
            }
        }

        double slashDistance = 20.0;
        double spacing = 3.0;
        if (this.getCurrentSequence() == 5) {
            slashDistance += 5;
            spacing += 1;
        } else if (this.getCurrentSequence() == 4) {
            slashDistance += 12;
            spacing += 5;
        } else if (this.getCurrentSequence() == 3) {
            slashDistance += 25;
            spacing += 10;
        }
        Vec3 lookVec = this.getLookAngle();
        Vec3 rightVec = new Vec3(-lookVec.z, 0, lookVec.x).normalize();
        Vec3 centerPos = this.position().add(lookVec.x * slashDistance, this.getEyeHeight() / 2, lookVec.z * slashDistance);
        Vec3 slash1 = centerPos.add(rightVec.scale(-spacing * 1.5));
        if (this.getCurrentSequence() >= 5) {
            serverLevel.sendParticles(ParticleInit.SLASH_PARTICLE.get(), slash1.x, slash1.y, slash1.z, 1, 0, 0, 0, 0);
        } else {
            serverLevel.sendParticles(ParticleInit.LARGE_SLASH_PARTICLE.get(), slash1.x, slash1.y, slash1.z, 1, 0, 0, 0, 0);
        }
        Vec3 slash2 = centerPos.add(rightVec.scale(-spacing * 0.5));
        if (this.getCurrentSequence() >= 5) {
            serverLevel.sendParticles(ParticleInit.SLASH_PARTICLE.get(), slash2.x, slash2.y, slash2.z, 1, 0, 0, 0, 0);
        } else {
            serverLevel.sendParticles(ParticleInit.LARGE_SLASH_PARTICLE.get(), slash2.x, slash2.y, slash2.z, 1, 0, 0, 0, 0);
        }
        Vec3 slash3 = centerPos.add(rightVec.scale(spacing * 0.5));
        if (this.getCurrentSequence() >= 5) {
            serverLevel.sendParticles(ParticleInit.SLASH_PARTICLE.get(), slash3.x, slash3.y, slash3.z, 1, 0, 0, 0, 0);
        } else {
            serverLevel.sendParticles(ParticleInit.LARGE_SLASH_PARTICLE.get(), slash3.x, slash3.y, slash3.z, 1, 0, 0, 0, 0);
        }
        Vec3 slash4 = centerPos.add(rightVec.scale(spacing * 1.5));
        if (this.getCurrentSequence() >= 5) {
            serverLevel.sendParticles(ParticleInit.SLASH_PARTICLE.get(), slash4.x, slash4.y, slash4.z, 1, 0, 0, 0, 0);
        } else {
            serverLevel.sendParticles(ParticleInit.LARGE_SLASH_PARTICLE.get(), slash4.x, slash4.y, slash4.z, 1, 0, 0, 0, 0);
        }
    }


    public void dragonBreath() {
        DragonBreathEntity dragonBreath = new DragonBreathEntity(this, 7 - this.getCurrentSequence());
        dragonBreath.setDestroyBlocks(false);
        Vec3 lookVec = this.getLookAngle();
        float scaleFactor = 3.0f;
        if (this.getCurrentSequence() == 5) {
            scaleFactor = 4.2f;
        } else if (this.getCurrentSequence() == 4) {
            scaleFactor = 6.0f;
        } else if (this.getCurrentSequence() == 3) {
            scaleFactor = 10.0f;
        }
        double heightMultiplier = 1.4 * scaleFactor;
        double forwardDistance = 3.0 * scaleFactor;
        double baseHeight = 10 - this.getCurrentSequence();
        double spawnX = this.getX() + (lookVec.x * forwardDistance);
        double spawnY = this.getY() + (baseHeight * heightMultiplier);
        double spawnZ = this.getZ() + (lookVec.z * forwardDistance);
        dragonBreath.setIsDragonbreath(true);
        dragonBreath.teleportTo(spawnX, spawnY, spawnZ);
        dragonBreath.setPos(spawnX, spawnY, spawnZ);
        dragonBreath.setOwner(this);
        dragonBreath.setIsLivingOwner(true);
        dragonBreath.setCharge(0);
        dragonBreath.setDamage(20 - (this.getCurrentSequence() * 2));
        dragonBreath.setSize(9 - this.getCurrentSequence());
        dragonBreath.setFrenzyTime((int) (float) BeyonderUtil.getDamage(this, ItemInit.DRAGON_BREATH.get()));
        dragonBreath.setDuration(12);
        dragonBreath.setRange(150);
        this.level().addFreshEntity(dragonBreath);
    }


    public int getAttackCooldown() {
        return this.entityData.get(ATTACK_COOLDOWN);
    }

    protected EntityDataAccessor<Integer> getSequenceDataAccessor() {
        return SEQUENCE;
    }


    @Override
    public void onSyncedDataUpdated(@NotNull EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (key.equals(this.getSequenceDataAccessor())) {
            this.refreshDimensions();
        }
    }

    public float getDamageMultiplier() {
        float damageMultiplier = 0.3f;
        int sequence = this.getCurrentSequence();
        if (sequence == 5) {
            damageMultiplier = 0.45f;
        } else if (sequence == 4) {
            damageMultiplier = 0.65f;
        } else if (sequence == 3) {
            damageMultiplier = 0.85f;
        }
        return damageMultiplier;
    }

    @Override
    public @NotNull EntityDimensions getDimensions(@NotNull Pose pose) {
        if (!this.isBaby()) {
            int sequence = this.getCurrentSequence();
            float scale = 1.0f;
            if (sequence == 5) {
                scale = 1.4f;
            } else if (sequence == 4) {
                scale = 2.0f;
            } else if (sequence == 3) {
                scale = 3.3f;
            }
            EntityDimensions baseDimensions = super.getDimensions(pose);
            return baseDimensions.scale(scale);
        }
        return super.getDimensions(pose);
    }

    @Override
    public boolean getDestroyBlocks() {
        if (this.getCurrentSequence() <= 4) {
            return true;
        }
        return super.getDestroyBlocks();
    }

    public void setAttackCooldown(int cooldown) {
        this.entityData.set(ATTACK_COOLDOWN, cooldown);
    }

    @Override
    public double getMeleeAttackRangeSqr(@NotNull LivingEntity pEntity) {
        return 16.0D;
    }

    public void triggerFire() {
        setFireTicks(FIRE_DURATION);
        setIsFiring(true);
        setAnimationState(DragonAnimationState.FIRE);
    }

    public boolean isFiring() {
        return this.entityData.get(IS_FIRING);
    }

    public int getFireTicks() {
        return this.entityData.get(FIRE_TICKS);
    }

    private void setFireTicks(int ticks) {
        this.entityData.set(FIRE_TICKS, ticks);
    }

    private void setIsFiring(boolean firing) {
        this.entityData.set(IS_FIRING, firing);
    }

    public float getFireProgress() {
        return isFiring() ? 1.0f - ((float) getFireTicks() / FIRE_DURATION) : 0.0f;
    }

    // Bite animation methods
    public void triggerBite() {
        setBiteTicks(BITE_DURATION);
        setIsBiting(true);
        setAnimationState(DragonAnimationState.BITE);
    }

    public boolean isBiting() {
        return this.entityData.get(IS_BITING);
    }

    public int getBiteTicks() {
        return this.entityData.get(BITE_TICKS);
    }

    private void setBiteTicks(int ticks) {
        this.entityData.set(BITE_TICKS, ticks);
    }

    private void setIsBiting(boolean biting) {
        this.entityData.set(IS_BITING, biting);
    }

    public float getBiteProgress() {
        return isBiting() ? 1.0f - ((float) getBiteTicks() / BITE_DURATION) : 0.0f;
    }

    // Slash animation methods
    public void triggerSlash() {
        setSlashTicks(SLASH_DURATION);
        setIsSlashing(true);
        setAnimationState(DragonAnimationState.SLASH);
    }

    public boolean isSlashing() {
        return this.entityData.get(IS_SLASHING);
    }

    public int getSlashTicks() {
        return this.entityData.get(SLASH_TICKS);
    }

    private void setSlashTicks(int ticks) {
        this.entityData.set(SLASH_TICKS, ticks);
    }

    private void setIsSlashing(boolean slashing) {
        this.entityData.set(IS_SLASHING, slashing);
    }

    public float getSlashProgress() {
        return isSlashing() ? 1.0f - ((float) getSlashTicks() / SLASH_DURATION) : 0.0f;
    }

    // Flying state methods
    private int getFlyTransitionTicks() {
        return this.entityData.get(FLY_TRANSITION_TICKS);
    }

    private void setFlyTransitionTicks(int ticks) {
        this.entityData.set(FLY_TRANSITION_TICKS, ticks);
    }

    private boolean getWasFlying() {
        return this.entityData.get(WAS_FLYING);
    }

    private void setWasFlying(boolean wasFlying) {
        this.entityData.set(WAS_FLYING, wasFlying);
    }

    public boolean getIsResting() {
        return this.entityData.get(IS_RESTING);
    }

    public void setIsResting(boolean resting) {
        this.entityData.set(IS_RESTING, resting);
    }

    public int getRestTime() {
        return this.entityData.get(REST_TIME);
    }

    public void setRestTime(int restTime) {
        this.entityData.set(REST_TIME, restTime);
    }

    public boolean shouldUseFlyAnimation() {
        return getWasFlying() || getFlyTransitionTicks() > 0;
    }

    private void updateMovementAnimation() {
        if (shouldUseFlyAnimation() || this.getIsFlying()) {
            setAnimationState(DragonAnimationState.FLY);
        } else if (this.getDeltaMovement().horizontalDistanceSqr() > 0.0001) {
            setAnimationState(DragonAnimationState.WALK);
        } else {
            setAnimationState(DragonAnimationState.IDLE);
        }
    }

    public static AttributeSupplier setAttributes() {
        return Animal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 300)
                .add(Attributes.ATTACK_DAMAGE, 30.0f)
                .add(Attributes.FOLLOW_RANGE, 150.0f)
                .add(Attributes.ARMOR, 18.0f)
                .add(Attributes.ARMOR_TOUGHNESS, 10.0f)
                .add(Attributes.ATTACK_SPEED, 8.0f)
                .add(Attributes.MOVEMENT_SPEED, 0.35f).build();
    }

    public DragonAnimationState getCurrentAnimationState() {
        return DragonAnimationState.fromId(this.entityData.get(ANIMATION_STATE));
    }

    public void setAnimationState(DragonAnimationState state) {
        this.entityData.set(ANIMATION_STATE, state.getId());
    }

    public boolean isPlayingAnimation(DragonAnimationState state) {
        return getCurrentAnimationState() == state;
    }

    public void setTextureChoice(int textureChoice) {
        this.entityData.set(TEXTURE_CHOICE, textureChoice);
    }

    public int getTextureChoice() {
        return this.entityData.get(TEXTURE_CHOICE);
    }

    @Override
    protected void actuallyHurt(DamageSource pDamageSource, float pDamageAmount) {
        if (this.getTarget() == null || !this.getIsFlying()) {
            this.getDeltaMovement().add(0, 0.5, 0);
            this.setIsFlying(true);
        }
        if (pDamageSource.getEntity() instanceof LivingEntity living && this.getTarget() != null && living != this) {
            this.setIsFlying(true);
            this.setTarget(living);
        }
        this.setRestTime(0);
        this.setIsResting(false);
        super.actuallyHurt(pDamageSource, pDamageAmount);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ATTACK_COOLDOWN, 0);
        this.entityData.define(DRAGON_SEQUENCE, 6);
        this.entityData.define(REST_TIME, 0);
        this.entityData.define(TEXTURE_CHOICE, 0);
        this.entityData.define(IS_SPECTATOR, false);
        this.entityData.define(ANIMATION_STATE, DragonAnimationState.IDLE.getId());

        // Animation tick counters
        this.entityData.define(FIRE_TICKS, 0);
        this.entityData.define(BITE_TICKS, 0);
        this.entityData.define(SLASH_TICKS, 0);
        this.entityData.define(FLY_TRANSITION_TICKS, 0);

        // Animation state flags
        this.entityData.define(IS_RESTING, false);
        this.entityData.define(IS_FIRING, false);
        this.entityData.define(IS_BITING, false);
        this.entityData.define(IS_SLASHING, false);
        this.entityData.define(WAS_FLYING, false);
    }

    @Override
    public @Nullable LOTMob getBreedOffspring(ServerLevel serverLevel, LOTMob ageableMob) {
        return new DragonEntity(EntityInit.DRAGON.get(), serverLevel);
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putInt("AnimationState", getCurrentAnimationState().getId());
        compound.putInt("FireTicks", getFireTicks());
        compound.putInt("BiteTicks", getBiteTicks());
        compound.putInt("SlashTicks", getSlashTicks());
        compound.putInt("TextureChoice", getTextureChoice());
        compound.putInt("FlyTransitionTicks", getFlyTransitionTicks());
        compound.putBoolean("WasFlying", getWasFlying());
        compound.putBoolean("Resting", getIsResting());
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        setAnimationState(DragonAnimationState.fromId(compound.getInt("AnimationState")));
        setFireTicks(compound.getInt("FireTicks"));
        setBiteTicks(compound.getInt("BiteTicks"));
        setTextureChoice(compound.getInt("TextureChoice"));
        setSlashTicks(compound.getInt("SlashTicks"));
        setFlyTransitionTicks(compound.getInt("FlyTransitionTicks"));
        setWasFlying(compound.getBoolean("WasFlying"));

        // Restore animation flags based on ticks
        setIsFiring(getFireTicks() > 0);
        setIsBiting(getBiteTicks() > 0);
        setIsSlashing(getSlashTicks() > 0);
        setIsResting(compound.getBoolean("Resting"));
    }

    @Override
    public void knockback(double pStrength, double pX, double pZ) {

    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<>(this, "controller", 0, this::predicate));
    }

    private <T extends GeoAnimatable> PlayState predicate(AnimationState<T> animationState) {
        // Priority: Attack animations > Movement animations
        if (isFiring()) {
            animationState.getController().setAnimation(RawAnimation.begin().then("animation.dragon.fire", Animation.LoopType.PLAY_ONCE));
            return PlayState.CONTINUE;
        }
        if (isBiting()) {
            animationState.getController().setAnimation(RawAnimation.begin().then("animation.dragon.bite", Animation.LoopType.PLAY_ONCE));
            return PlayState.CONTINUE;
        }
        if (isSlashing()) {
            animationState.getController().setAnimation(RawAnimation.begin().then("animation.dragon.slash", Animation.LoopType.PLAY_ONCE));
            return PlayState.CONTINUE;
        }
        if (getCurrentAnimationState() == DragonAnimationState.FLY) {
            animationState.getController().setAnimation(RawAnimation.begin().then("animation.dragon.fly", Animation.LoopType.LOOP));
            return PlayState.CONTINUE;
        }
        if (getCurrentAnimationState() == DragonAnimationState.WALK) {
            animationState.getController().setAnimation(RawAnimation.begin().then("animation.dragon.walk", Animation.LoopType.LOOP));
            return PlayState.CONTINUE;
        }
        animationState.getController().setAnimation(RawAnimation.begin().then("animation.dragon.idle", Animation.LoopType.LOOP));
        return PlayState.CONTINUE;
    }

    public String getCurrentAnimation() {
        return switch (getCurrentAnimationState()) {
            case FIRE -> "fire";
            case SLASH -> "slash";
            case BITE -> "bite";
            case FLY -> "fly";
            case WALK -> "walk";
            case REST -> "rest";
            default -> "idle";
        };
    }

    @Override
    protected void dropCustomDeathLoot(@NotNull DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (this.getCurrentPathway() != null) {
            int sequence = this.getCurrentSequence();
            if (sequence == 6 || sequence == 5) {
                this.spawnAtLocation(ItemInit.ADULT_MIND_DRAGON_BRAIN.get());
            } else if (sequence == 4) {
                this.spawnAtLocation(ItemInit.ELDERLY_MIND_DRAGON_BRAIN.get());
            } else if (sequence == 3) {
                this.spawnAtLocation(ItemInit.DREAM_DRAGON_BRAIN.get());
            }
        }
    }


    @Override
    public boolean shouldUseAbilities() {
        return true;
    }

    @Override
    public boolean hasCustomAbilities() {
        return true;
    }

    @Override
    public void selectAndUseAbility() {
        String anim = this.getCurrentAnimation();
        if (!Set.of("walk", "fly", "idle").contains(anim)) {
            return;
        }

        super.selectAndUseAbility();
    }


    @Override
    public List<Item> getAbilities() {
        if (this.getCurrentPathway() == BeyonderClassInit.SPECTATOR.get()) {
            List<Item> abilityNames = new ArrayList<>();
            int sequence = this.getCurrentSequence();
            if (sequence <= 7) {
                abilityNames.add(ItemInit.AWE.get());
                abilityNames.add(ItemInit.PLACATE.get());
            }
            if (sequence == 7 || sequence == 6 || sequence == 5) {
                abilityNames.add(ItemInit.FRENZY.get());
            }
            if (sequence <= 6) {
                abilityNames.add(ItemInit.BATTLE_HYPNOTISM.get());
            }
            if (sequence <= 5) {
                abilityNames.add(ItemInit.GUIDANCE.get());
                abilityNames.add(ItemInit.ALTERATION.get());
                abilityNames.add(ItemInit.NIGHTMARE.get());
                abilityNames.add(ItemInit.DREAM_WALKING.get());
            }
            if (sequence <= 4) {
                abilityNames.add(ItemInit.PSYCHOLOGICAL_INVISIBILITY.get());
                abilityNames.add(ItemInit.APPLY_MANIPULATION.get());
                abilityNames.add(ItemInit.MANIPULATE_FONDNESS.get());
                abilityNames.add(ItemInit.MANIPULATE_EMOTION.get());
                abilityNames.add(ItemInit.MIND_STORM.get());
            }
            if (sequence <= 3) {
                abilityNames.add(ItemInit.CONSCIOUSNESS_STROLL.get());
                abilityNames.add(ItemInit.PLAGUE_STORM.get());
                abilityNames.add(ItemInit.DREAM_WEAVING.get());
            }
            return abilityNames;
        }
        return BeyonderUtil.getAbilities(this);
    }

    /*
    @Override
    protected PathNavigation createNavigation(Level world) {
        return new MMPathNavigateGround(this, world);
    }

     */

    @Override
    public SpawnGroupData finalizeSpawn(@NotNull ServerLevelAccessor level, @NotNull DifficultyInstance difficulty, @NotNull MobSpawnType spawnType, @Nullable SpawnGroupData spawnData, @Nullable CompoundTag dataTag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, spawnType, spawnData, dataTag);
        if (!this.isBaby()) {
            int setSequence = 6;
            if (Math.random() > 0.5) {
                this.setPathway(BeyonderClassInit.SPECTATOR.get());
                int random = (int) BeyonderUtil.getPositiveRandomInRange(1000);
                if (random <= 600) {
                    this.setSequence(6);
                } else if (random <= 900) {
                    setSequence = 5;
                    this.setSequence(5);
                } else if (random <= 998) {
                    setSequence = 4;
                    this.setSequence(4);
                } else {
                    setSequence = 3;
                    this.setSequence(3);
                }
            } else {
                this.setSequence(6);
            }
            AttributeInstance maxHealth = this.getAttribute(Attributes.MAX_HEALTH);
            int newHealth = 300;
            if (setSequence == 6) {
                newHealth = 500;
            }
            if (setSequence == 5) {
                newHealth = 800;
            }
            if (setSequence == 4) {
                newHealth = 1300;
            }
            if (setSequence == 3) {
                newHealth = 2000;
            }
            if (maxHealth != null) {
                maxHealth.setBaseValue(newHealth);
                this.setHealth(newHealth);
            }
        }
        return result;
    }

    @Override
    public void customServerAiStep() {
        if (this.getCurrentSequence() <= 4) {
            if (this.tickCount % 5 != 0) {
                return;
            }
        }
        super.customServerAiStep();
    }

    @Override
    protected PathNavigation createNavigation(Level world) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, world) {
            @Override
            public void tick() {
                // Don't do anything - we handle movement manually
            }

            @Override
            public boolean moveTo(double x, double y, double z, double speedModifier) {
                // Don't pathfind
                return false;
            }

            @Override
            public boolean moveTo(Entity entity, double speedModifier) {
                // Don't pathfind
                return false;
            }
        };
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(true);
        navigation.setCanPassDoors(true);
        return navigation;
    }


    @Override
    public float getPathfindingMalus(BlockPathTypes pathType) {
        // For flying entities, we want to prioritize open air
        if (pathType == BlockPathTypes.OPEN) {
            return 0.0F;
        }
        if (pathType == BlockPathTypes.BLOCKED || pathType == BlockPathTypes.FENCE) {
            return -1.0F; // Avoid these entirely
        }
        return super.getPathfindingMalus(pathType);
    }

    @Override
    public int getMaxFallDistance() {
        return this.getIsFlying() ? 100 : 3;
    }

    public static boolean checkDragonSpawnRules(EntityType<? extends DragonEntity> entityType, ServerLevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        if (level.getLevel().dimension() != Level.OVERWORLD) {
            return false;
        }
        BlockState blockBelow = level.getBlockState(pos.below());
        if (!blockBelow.isValidSpawn(level, pos.below(), entityType)) {
            return false;
        }
        if (Math.random() < 0.5) {
            return false;
        }

        return level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir();
    }

    @Override
    public boolean shouldStopNavigation() {
        return true;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}