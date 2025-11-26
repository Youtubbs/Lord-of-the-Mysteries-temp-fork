package net.swimmingtuna.lotm.entity.Mobs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.swimmingtuna.lotm.LOTM;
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
        return 0.1f;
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

    private double getDistanceToGround() {
        BlockPos.MutableBlockPos searchPos = new BlockPos.MutableBlockPos(this.getBlockX(), this.getBlockY(), this.getBlockZ());
        int minHeight = this.level().getMinBuildHeight();

        while (searchPos.getY() > minHeight) {
            searchPos.move(0, -1, 0);
            if (!this.level().getBlockState(searchPos).isAir()) {
                return this.getY() - searchPos.getY();
            }
        }

        return 100.0;
    }

    @Override
    public void handleFlyingWithTarget(LivingEntity target) {
        boolean targetCanFly = BeyonderUtil.canFly(target);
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
            double targetY = target.getY() + deltaY * idealDistance + 6.0;
            double targetZ = target.getZ() + deltaZ * idealDistance;

            // If target can fly, cap the height at 30 blocks above surface
            if (targetCanFly) {
                double surfaceY = BeyonderUtil.findSurfaceY(this, target.getX(), target.getZ(), this.level().dimension());
                double maxY = surfaceY + 30.0;
                if (targetY > maxY) {
                    targetY = maxY;
                }
            }

            BlockPos targetPos = new BlockPos((int) targetX, (int) targetY, (int) targetZ);
            BlockPos surfacePos = findSuitableAirPosition(targetPos, target);
            if (surfacePos != null) {
                targetY = surfacePos.getY();
            }

            double moveStrength = this.getFlySpeed() / 25;
            if (Math.abs(currentDistance - idealDistance) > 1.0) {
                double moveX = (targetX - this.getX()) * moveStrength;
                double moveY = (targetY - this.getY()) * moveStrength;
                double moveZ = (targetZ - this.getZ()) * moveStrength;

                double distanceToGround = getDistanceToGround();

                // Check if blocked by a wall ahead
                boolean isBlockedAhead = isPathBlocked(moveX, moveY, moveZ);

                if (isBlockedAhead) {
                    // If blocked and target is above us, prioritize moving up
                    if (target.getY() > this.getY()) {
                        moveY = Math.max(moveY, 0.15); // Force upward movement
                        // Reduce horizontal movement when blocked
                        moveX *= 0.3;
                        moveZ *= 0.3;
                    } else {
                        // If blocked and target is not above, try to move up to get around obstacle
                        moveY = Math.max(moveY, 0.1);
                        moveX *= 0.5;
                        moveZ *= 0.5;
                    }
                }

                // Prevent getting stuck on ground
                if (distanceToGround < 3.0) {
                    if (moveY < 0) {
                        moveY = Math.max(moveY, 0);
                    }
                    if (distanceToGround < 1.5) {
                        moveY = Math.max(moveY, 0.1);
                    }
                }

                this.setDeltaMovement(this.getDeltaMovement().add(moveX, moveY, moveZ));
                this.hurtMarked = true;
            }
        }
        if (distance >= 3) {
            forceLookAtEntity(target);
        }
    }

    /**
     * Checks if the path ahead is blocked by solid blocks
     */
    private boolean isPathBlocked(double moveX, double moveY, double moveZ) {
        // Check multiple points ahead in the movement direction
        BlockPos currentPos = this.blockPosition();

        // Normalize the movement vector and check 2-3 blocks ahead
        double checkDistance = 2.0;
        double length = Math.sqrt(moveX * moveX + moveY * moveY + moveZ * moveZ);
        if (length < 0.001) return false;

        double normX = (moveX / length) * checkDistance;
        double normY = (moveY / length) * checkDistance;
        double normZ = (moveZ / length) * checkDistance;

        // Check the position we're moving towards
        BlockPos checkPos = new BlockPos(
                (int)(this.getX() + normX),
                (int)(this.getY() + normY),
                (int)(this.getZ() + normZ)
        );

        // Check if the block or the block above (for entity height) is solid
        return !this.level().getBlockState(checkPos).isAir() ||
                !this.level().getBlockState(checkPos.above()).isAir() ||
                !this.level().getBlockState(checkPos.above(2)).isAir();
    }


    private boolean isStuckInGround() {
        BlockPos currentPos = this.blockPosition();
        return !this.level().getBlockState(currentPos.above(2)).isAir();
    }

    /**
     * Teleports the entity out of the ground and spawns smoke particles
     */
    private void teleportOutOfGround() {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (this.getTarget() != null) {
            this.teleportTo(this.getTarget().getX(), this.getTarget().getY() + 2, this.getTarget().getZ());
            for (int p = 0; p < 10 * BeyonderUtil.getScale(this); p++) {
                float randomOffset = BeyonderUtil.getRandomInRange(BeyonderUtil.getScale(this));
                serverLevel.sendParticles(
                        ParticleTypes.LARGE_SMOKE,
                        this.getX() + randomOffset,
                        this.getY() + randomOffset,
                        this.getZ() + randomOffset,
                        0, 0, 0, 0, 0f
                );
            }
        } else {
            BlockPos.MutableBlockPos searchPos = new BlockPos.MutableBlockPos(this.getBlockX(), this.getBlockY(), this.getBlockZ());
            int worldHeight = serverLevel.getMaxBuildHeight();
            while (searchPos.getY() < worldHeight) {
                searchPos.move(0, 1, 0);
                BlockState blockState = serverLevel.getBlockState(searchPos);
                BlockState blockAbove = serverLevel.getBlockState(searchPos.above());
                if (blockState.isAir() && blockAbove.isAir()) {
                    this.teleportTo(searchPos.getX() + 0.5, searchPos.getY(), searchPos.getZ() + 0.5);
                    for (int p = 0; p < 10 * BeyonderUtil.getScale(this); p++) {
                        float randomOffset = BeyonderUtil.getRandomInRange(BeyonderUtil.getScale(this));
                        serverLevel.sendParticles(
                                ParticleTypes.LARGE_SMOKE,
                                this.getX() + randomOffset,
                                this.getY() + randomOffset,
                                this.getZ() + randomOffset,
                                0, 0, 0, 0, 0f
                        );
                    }
                    return;
                }
            }
            this.teleportTo(this.getX(), worldHeight - 10, this.getZ());
        }
    }


    @Override
    public boolean isInvulnerableTo(DamageSource damageSource) {
        if (damageSource.is(DamageTypes.IN_WALL)) {
            return true;
        }
        return super.isInvulnerableTo(damageSource);
    }

    private BlockPos findSuitableAirPosition(BlockPos pos, LivingEntity target) {
        if (this.level().getBlockState(pos).isAir()) {
            return null;
        }

        BlockPos searchPos = pos;
        int maxSearchHeight = 20;
        for (int i = 0; i < maxSearchHeight; i++) {
            searchPos = searchPos.above();
            if (this.level().getBlockState(searchPos).isAir() && this.level().getBlockState(searchPos.above()).isAir()) {
                return searchPos;
            }
        }

        return new BlockPos(pos.getX(), (int) target.getY() + 5, pos.getZ());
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
            if (this.getTarget() == null) {
                this.getPersistentData().putInt("matterAccelerationEntitiesIgnoreCollision", 3);
            } else if ((this.getTarget() != null && !this.getSensing().hasLineOfSight(this.getTarget()) && this.tickCount % 60 == 0)) {
                teleportOutOfGround();
            }
            if (this.getPersistentData().getInt("matterAccelerationEntitiesIgnoreCollision") >= 1) {
                this.getPersistentData().putInt("matterAccelerationEntitiesIgnoreCollision", this.getPersistentData().getInt("matterAccelerationEntitiesIgnoreCollision") - 1);
            }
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
        animationState.getController().setAnimationSpeed(1.0);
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
        int blockLight = level.getBrightness(LightLayer.BLOCK, pos);
        if (blockLight > 7) {
            return false;
        }
        
        if (Math.random() < 0.7) {
            return false;
        }
        return level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir();
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}