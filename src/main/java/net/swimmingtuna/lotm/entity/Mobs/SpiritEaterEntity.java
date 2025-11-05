package net.swimmingtuna.lotm.entity.Mobs;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.swimmingtuna.lotm.beyonder.api.BeyonderClass;
import net.swimmingtuna.lotm.entity.EntityGoals.PeriodicNearestTargetGoal;
import net.swimmingtuna.lotm.entity.EntityGoals.SpiritEaterRandomFloatGoal;
import net.swimmingtuna.lotm.entity.EntityGoals.TrackTargetGoal;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.init.ItemInit;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animatable.instance.SingletonAnimatableInstanceCache;
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.core.object.PlayState;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class SpiritEaterEntity extends LOTMob implements GeoEntity {

    private static final EntityDataAccessor<Integer> ANIMATION_STATE = SynchedEntityData.defineId(SpiritEaterEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ATTACK_TICKS = SynchedEntityData.defineId(SpiritEaterEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> IS_ATTACKING = SynchedEntityData.defineId(SpiritEaterEntity.class, EntityDataSerializers.BOOLEAN);

    private AnimatableInstanceCache cache = new SingletonAnimatableInstanceCache(this);

    // Animation durations (in ticks at 20 TPS)
    private static final int ATTACK_DURATION = 31; // 2.2917 seconds * 20 ticks

    public enum SpiritEaterAnimationState {
        FLOAT(0),
        ATTACK(1);

        private final int id;

        SpiritEaterAnimationState(int id) {
            this.id = id;
        }

        public int getId() {
            return id;
        }

        public static SpiritEaterAnimationState fromId(int id) {
            for (SpiritEaterAnimationState state : values()) {
                if (state.id == id) {
                    return state;
                }
            }
            return FLOAT;
        }
    }

    public SpiritEaterEntity(EntityType<? extends SpiritEaterEntity> spiritEaterEntityType, Level level) {
        super(spiritEaterEntityType, level);
        this.setNoGravity(true);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new SpiritEaterRandomFloatGoal(this));
        this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        this.targetSelector.addGoal(2, new TrackTargetGoal(this));
        this.targetSelector.addGoal(3, new PeriodicNearestTargetGoal(this));

    }

    @Override
    public BeyonderClass getCurrentPathway() {
        return BeyonderClassInit.APPRENTICE.get();
    }

    @Override
    public int getCurrentSequence() {
        return 8;
    }

    @Override
    public float getFlySpeed() {
        return 0.2f;
    }

    @Override
    public int getIdealDistanceFromTarget() {
        return 0;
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
        if (pTarget == null && this.isAttacking()) {
            return;
        }
        super.setTarget(pTarget);
    }

    @Override
    public void handleFlyingWithTarget(LivingEntity target) {
        this.getNavigation().stop();
        this.getNavigation().setCanFloat(false);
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
            double targetY = target.getY() + deltaY * idealDistance + 3.0;
            double targetZ = target.getZ() + deltaZ * idealDistance;
            double moveStrength = this.getFlySpeed() / 25;
            if (Math.abs(currentDistance - idealDistance) > 1.0) {
                double moveX = (targetX - this.getX()) * moveStrength;
                double moveY = (targetY - this.getY()) * moveStrength;
                double moveZ = (targetZ - this.getZ()) * moveStrength;
                this.setDeltaMovement(this.getDeltaMovement().add(moveX, moveY, moveZ));
                this.hurtMarked = true;
            }
        }
        if (distance >= 3) {
            forceLookAtEntity(target);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide()) {
            if (BeyonderUtil.inCombat(this)) {
                LivingEntity attacker = this.getLastAttacker();
                if (attacker != null && attacker.distanceTo(this) < 40 && attacker != this) {
                    this.setTarget(attacker);
                }

                int attackTicks = getAttackTicks();
                if (attackTicks > 0) {
                    attackTicks--;
                    setAttackTicks(attackTicks);
                    if (attackTicks == 12 && this.getTarget() != null) {
                        for (LivingEntity entity : this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(4.0))) {
                            if (entity instanceof SpiritEaterEntity) continue;
                            if (BeyonderUtil.isLookingAt(this, entity, 60)) {
                                entity.hurt(this.level().damageSources().mobAttack(this), 25.0F);
                            }
                        }
                    }

                    if (attackTicks == 0) {
                        setIsAttacking(false);
                        setAnimationState(SpiritEaterAnimationState.FLOAT);
                    }
                } else if (this.getTarget() != null && this.tickCount % 40 == 0 && !this.isAttacking()) {
                    triggerAttack();
                }
            }
            this.getPersistentData().putInt("matterAccelerationEntitiesIgnoreCollision", 20);
        }
    }

    /**
     * Triggers the attack animation and sets up the attack state
     */
    public void triggerAttack() {
        setAttackTicks(ATTACK_DURATION);
        setIsAttacking(true);
        setAnimationState(SpiritEaterAnimationState.ATTACK);
    }

    /**
     * Returns true if the entity is currently playing the attack animation
     */
    public boolean isAttacking() {
        return this.entityData.get(IS_ATTACKING);
    }

    /**
     * Gets the remaining ticks in the attack animation
     */
    public int getAttackTicks() {
        return this.entityData.get(ATTACK_TICKS);
    }

    /**
     * Sets the remaining ticks in the attack animation
     */
    private void setAttackTicks(int ticks) {
        this.entityData.set(ATTACK_TICKS, ticks);
    }

    /**
     * Sets whether the entity is currently attacking
     */
    private void setIsAttacking(boolean attacking) {
        this.entityData.set(IS_ATTACKING, attacking);
    }

    /**
     * Gets the progress of the attack animation (0.0 to 1.0)
     */
    public float getAttackProgress() {
        return isAttacking() ? 1.0f - ((float) getAttackTicks() / ATTACK_DURATION) : 0.0f;
    }

    @Override
    public double getMeleeAttackRangeSqr(@NotNull LivingEntity pEntity) {
        return 9.0D;
    }

    public static AttributeSupplier setAttributes() {
        return Animal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 90)
                .add(Attributes.ATTACK_DAMAGE, 10.0f)
                .add(Attributes.FOLLOW_RANGE, 76.0f)
                .add(Attributes.ARMOR, 4.0f)
                .add(Attributes.ARMOR_TOUGHNESS, 2.0f)
                .add(Attributes.ATTACK_SPEED, 6.0f)
                .add(Attributes.MOVEMENT_SPEED, 0.25f).build();
    }

    public SpiritEaterAnimationState getCurrentAnimationState() {
        return SpiritEaterAnimationState.fromId(this.entityData.get(ANIMATION_STATE));
    }

    public void setAnimationState(SpiritEaterAnimationState state) {
        this.entityData.set(ANIMATION_STATE, state.getId());
    }

    public boolean isPlayingAnimation(SpiritEaterAnimationState state) {
        return getCurrentAnimationState() == state;
    }

    @Override
    public boolean getIsFlying() {
        return true;
    }

    @Override
    protected void actuallyHurt(DamageSource pDamageSource, float pDamageAmount) {
        if (pDamageSource.getEntity() instanceof LivingEntity living && this.getTarget() != null && living != this) {
            this.setTarget(living);
        }
        super.actuallyHurt(pDamageSource, pDamageAmount);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ANIMATION_STATE, SpiritEaterAnimationState.FLOAT.getId());
        this.entityData.define(ATTACK_TICKS, 0);
        this.entityData.define(IS_ATTACKING, false);
    }

    @Override
    public @Nullable LOTMob getBreedOffspring(ServerLevel serverLevel, LOTMob ageableMob) {
        return null;
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putInt("AnimationState", getCurrentAnimationState().getId());
        compound.putInt("AttackTicks", getAttackTicks());
        compound.putBoolean("IsAttacking", isAttacking());
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        setAnimationState(SpiritEaterAnimationState.fromId(compound.getInt("AnimationState")));
        setAttackTicks(compound.getInt("AttackTicks"));
        setIsAttacking(compound.getBoolean("IsAttacking"));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<>(this, "controller", 0, this::predicate));
    }

    private <T extends GeoAnimatable> PlayState predicate(AnimationState<T> animationState) {
        if (isAttacking()) {
            animationState.getController().setAnimationSpeed(1.5);
            animationState.getController().setAnimation(RawAnimation.begin().then("attack", Animation.LoopType.PLAY_ONCE));
            return PlayState.CONTINUE;
        }
        animationState.getController().setAnimation(RawAnimation.begin().then("float", Animation.LoopType.LOOP));
        return PlayState.CONTINUE;
    }

    public String getCurrentAnimation() {
        return switch (getCurrentAnimationState()) {
            case ATTACK -> "attack";
            default -> "float";
        };
    }

    @SuppressWarnings("deprecation")
    @Override
    protected void dropCustomDeathLoot(@NotNull DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        this.spawnAtLocation(ItemInit.SPIRIT_EATER_STOMACH_POUCH.get());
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
    public List<Item> getAbilities() {
        List<Item> abilityNames = new ArrayList<>();
        abilityNames.add(ItemInit.TRICKWIND.get());
        abilityNames.add(ItemInit.TRICKFOG.get());
        abilityNames.add(ItemInit.TRICKFLASH.get());
        abilityNames.add(ItemInit.TRICKLOUDNOISE.get());
        abilityNames.add(ItemInit.TRICKBLACKCURTAIN.get());
        abilityNames.add(ItemInit.TRICKBURNING.get());
        return abilityNames;
    }

    public static boolean checkSpiritEaterSpawnRules(EntityType<? extends SpiritEaterEntity> entityType, ServerLevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        if (level.getLevel().dimension() != Level.OVERWORLD) {
            return false;
        }
        BlockState blockBelow = level.getBlockState(pos.below());
        if (!blockBelow.isValidSpawn(level, pos.below(), entityType)) {
            return false;
        }

        return level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir();
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}