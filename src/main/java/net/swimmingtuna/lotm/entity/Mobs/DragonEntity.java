package net.swimmingtuna.lotm.entity.Mobs;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.beyonder.api.BeyonderClass;
import net.swimmingtuna.lotm.entity.EntityGoals.DragonAttackGoal;
import net.swimmingtuna.lotm.entity.EntityGoals.DragonRandomFlyGoal;
import net.swimmingtuna.lotm.entity.EntityGoals.DragonTrackTargetGoal;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.init.ItemInit;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Spectator.DragonBreath;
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

public class DragonEntity extends LOTMob implements GeoEntity {

    private AnimatableInstanceCache cache = new SingletonAnimatableInstanceCache(this);

    private static final EntityDataAccessor<Integer> ATTACK_COOLDOWN = SynchedEntityData.defineId(DragonEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ANIMATION_STATE = SynchedEntityData.defineId(DragonEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DRAGON_SEQUENCE = SynchedEntityData.defineId(DragonEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> IS_SPECTATOR = SynchedEntityData.defineId(DragonEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> REST_TIME = SynchedEntityData.defineId(DragonEntity.class, EntityDataSerializers.INT);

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
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new DragonAttackGoal(this));
        this.goalSelector.addGoal(2, new DragonRandomFlyGoal(this, this.getFlySpeed(), 50, 150, 300));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0D));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        this.targetSelector.addGoal(2, new DragonTrackTargetGoal(this));
    }

    @Override
    public float getFlySpeed() {
        return 1.65f;
    }

    @Override
    public int getCurrentSequence() {
        return this.getDragonSequence();
    }

    @Override
    public int getIdealDistanceFromTarget() {
        return 4;
    }

    @Override
    public BeyonderClass getCurrentPathway() {
        if (this.getIsSpectator()) {
            return BeyonderClassInit.SPECTATOR.get();
        } else {
            return null;
        }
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
    public void handleFlyingWithTarget(LivingEntity target) {
        this.getNavigation().stop();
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
            if (Math.abs(currentDistance - idealDistance) > 1.0) {
                double moveX = (targetX - this.getX()) * moveStrength;
                double moveY = (targetY - this.getY()) * moveStrength;
                double moveZ = (targetZ - this.getZ()) * moveStrength;
                this.setDeltaMovement(this.getDeltaMovement().add(moveX, moveY, moveZ));
                this.hurtMarked = true;
            }
        }
        if (distance >= 10) {
            forceLookAtEntity(target);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide()) {
            if (BeyonderUtil.inCombat(this)) {
                LivingEntity attacker = this.getLastAttacker();
                if (attacker != null && attacker.distanceTo(this) < 40) {
                    this.setTarget(attacker);
                }
            }
            int fireTickCounter = this.getFireTicks();
            int slashTickCounter = this.getSlashTicks();
            int biteTickCounter = this.getBiteTicks();
            if (fireTickCounter == 40) {
                LOTM.sendMessageToAllPlayers("TRIGGERED");
                DragonBreath.dragonbreath(this);
            }
            if (this.tickCount % 12000 == 0 && this.tickCount >= 1) {
                this.setIsResting(true);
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
                }
                else if (this.getIsFlying()) {
                    this.forceLookAtEntity(this.getTarget());
                }
            } else {
                if (this.onGround()) {
                    this.setIsFlying(false);
                }
            }
            int fireTicks = getFireTicks();
            if (fireTicks > 0) {
                LOTM.sendMessageToAllPlayers("FIRE TICKS ARE " + fireTicks);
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

    public int getAttackCooldown() {
        return this.entityData.get(ATTACK_COOLDOWN);
    }

    public void setAttackCooldown(int cooldown) {
        this.entityData.set(ATTACK_COOLDOWN, cooldown);
    }

    @Override
    public double getMeleeAttackRangeSqr(@NotNull LivingEntity pEntity) {
        return 16.0D;
    }

    // Fire animation methods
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
                .add(Attributes.MAX_HEALTH, 600)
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

    public void setDragonSequence(int dragonSequence) {
        this.entityData.set(DRAGON_SEQUENCE, dragonSequence);
    }

    public int getDragonSequence() {
        return this.entityData.get(DRAGON_SEQUENCE);
    }

    public boolean getIsSpectator() {
        return this.entityData.get(IS_SPECTATOR);
    }

    public void setIsSpectator(boolean spectator) {
        this.entityData.set(IS_SPECTATOR, spectator);
    }

    public void setAnimationState(DragonAnimationState state) {
        this.entityData.set(ANIMATION_STATE, state.getId());
    }

    public boolean isPlayingAnimation(DragonAnimationState state) {
        return getCurrentAnimationState() == state;
    }

    @Override
    protected void actuallyHurt(DamageSource pDamageSource, float pDamageAmount) {
        if (pDamageSource.getEntity() instanceof LivingEntity living && this.getTarget() != null) {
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
        this.entityData.define(REST_TIME,0);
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
    public void addAdditionalSaveData(@NotNull CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putBoolean("IsSpectator", this.getIsSpectator());
        compound.putInt("DragonSequence", this.getDragonSequence());
        compound.putInt("AnimationState", getCurrentAnimationState().getId());
        compound.putInt("FireTicks", getFireTicks());
        compound.putInt("BiteTicks", getBiteTicks());
        compound.putInt("SlashTicks", getSlashTicks());
        compound.putInt("FlyTransitionTicks", getFlyTransitionTicks());
        compound.putBoolean("WasFlying", getWasFlying());
        compound.putBoolean("Resting", getIsResting());
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        this.setDragonSequence(compound.getInt("DragonSequence"));
        this.setIsSpectator(compound.getBoolean("IsSpectator"));
        setAnimationState(DragonAnimationState.fromId(compound.getInt("AnimationState")));
        setFireTicks(compound.getInt("FireTicks"));
        setBiteTicks(compound.getInt("BiteTicks"));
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

    @SuppressWarnings("deprecation")
    @Override
    protected void dropCustomDeathLoot(@NotNull DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        this.spawnAtLocation(ItemInit.SHADOWLESS_DEMONIC_WOLF_HEART.get());
    }

    @Override
    public SpawnGroupData finalizeSpawn(@NotNull ServerLevelAccessor level, @NotNull DifficultyInstance difficulty, @NotNull MobSpawnType spawnType, @Nullable SpawnGroupData spawnData, @Nullable CompoundTag dataTag) {
        super.finalizeSpawn(level, difficulty, spawnType, spawnData, dataTag);
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, spawnType, spawnData, dataTag);
        return result;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}