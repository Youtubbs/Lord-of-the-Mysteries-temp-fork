package net.swimmingtuna.lotm.entity.Mobs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.swimmingtuna.lotm.beyonder.api.BeyonderClass;
import net.swimmingtuna.lotm.entity.EntityGoals.DemonicWolfAttackGoal;
import net.swimmingtuna.lotm.entity.EntityGoals.DemonicWolfTrackTargetGoal;
import net.swimmingtuna.lotm.entity.Movement.MMEntityMoveHelper;
import net.swimmingtuna.lotm.entity.Movement.MMPathNavigateGround;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.init.EntityInit;
import net.swimmingtuna.lotm.init.ItemInit;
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

public class ShadowlessDemonicWolfEntity extends LOTMob implements GeoEntity {

    private AnimatableInstanceCache cache = new SingletonAnimatableInstanceCache(this);

    // Entity Data Accessors for client-server sync
    private static final EntityDataAccessor<Integer> LUNGE_TICKS = SynchedEntityData.defineId(ShadowlessDemonicWolfEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ATTACK_COOLDOWN = SynchedEntityData.defineId(ShadowlessDemonicWolfEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HOWL_TICKS = SynchedEntityData.defineId(ShadowlessDemonicWolfEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SPRINT_TICKS = SynchedEntityData.defineId(ShadowlessDemonicWolfEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> IS_LUNGING = SynchedEntityData.defineId(ShadowlessDemonicWolfEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> IS_HOWLING = SynchedEntityData.defineId(ShadowlessDemonicWolfEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> WAS_SPRINTING = SynchedEntityData.defineId(ShadowlessDemonicWolfEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> ANIMATION_STATE = SynchedEntityData.defineId(ShadowlessDemonicWolfEntity.class, EntityDataSerializers.INT);

    // Animation durations (in ticks at 20 TPS)
    private static final int LUNGE_DURATION = 31; // 1.5417 seconds * 20
    private static final int HOWL_DURATION = 28; // 1.375 seconds * 20
    private static final int SPRINT_TRANSITION_DELAY = 5; // Ticks to maintain sprint state after stopping

    // Animation states enum
    public enum WolfAnimationState {
        IDLE(0),
        WALK(1),
        SPRINT(2),
        LUNGE(3),
        HOWL(4);

        private final int id;

        WolfAnimationState(int id) {
            this.id = id;
        }

        public int getId() {
            return id;
        }

        public static WolfAnimationState fromId(int id) {
            for (WolfAnimationState state : values()) {
                if (state.id == id) {
                    return state;
                }
            }
            return IDLE;
        }
    }

    public ShadowlessDemonicWolfEntity(EntityType<ShadowlessDemonicWolfEntity> pEntityType, Level pLevel) {
        super(pEntityType, pLevel);
        moveControl = new MMEntityMoveHelper(this, 7);
    }

    @Override
    protected PathNavigation createNavigation(Level world) {
        return new MMPathNavigateGround(this, world);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ATTACK_COOLDOWN, 0);
        this.entityData.define(LUNGE_TICKS, 0);
        this.entityData.define(HOWL_TICKS, 0);
        this.entityData.define(SPRINT_TICKS, 0);
        this.entityData.define(IS_LUNGING, false);
        this.entityData.define(IS_HOWLING, false);
        this.entityData.define(WAS_SPRINTING, false);
        this.entityData.define(ANIMATION_STATE, WolfAnimationState.IDLE.getId());
    }

    @Override
    public boolean isInvulnerableTo(DamageSource damageSource) {
        return super.isInvulnerableTo(damageSource);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean result = super.doHurtTarget(target);
        if (result && target instanceof LivingEntity livingEntity) {
            BeyonderUtil.applyParalysis(livingEntity, 20);
            float bbHeight = livingEntity.getBbHeight();
            float bbWidth = livingEntity.getBbWidth();
            int particleCount = (int) Math.max(15, (bbWidth + bbHeight) * 3);
            double targetX = livingEntity.getX();
            double targetY = livingEntity.getY();
            double targetZ = livingEntity.getZ();
            for (int i = 0; i < particleCount; i++) {
                double offsetX = (random.nextDouble() * 2 - 1) * (bbWidth / 2);
                double offsetY = random.nextDouble() * bbHeight;
                double offsetZ = (random.nextDouble() * 2 - 1) * (bbWidth / 2);
                if (livingEntity.level() instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, targetX + offsetX, targetY + offsetY, targetZ + offsetZ, 0, 0.0, 0.0, 0.0, 0.0);
                }
            }
        }
        return result;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new DemonicWolfAttackGoal(this));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0D));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        this.targetSelector.addGoal(2, new DemonicWolfTrackTargetGoal(this));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, true));
        //this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, this::canAttack));
    }

    @Override
    public int getCurrentSequence() {
        return 5;
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target == null && (this.isLunging() || this.isHowling())) {
            return;
        }
        super.setTarget(target);
    }

    @Override
    public BeyonderClass getCurrentPathway() {
        return BeyonderClassInit.APPRENTICE.get();
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide()) {
            if (this.getAttackCooldown() >= 1) {
                this.setAttackCooldown(this.getAttackCooldown() - 1);
            }
            LivingEntity target = this.getTarget();
            if (this.tickCount % 10 == 0) {
                CompoundTag tag = this.getPersistentData();
                boolean blinkAfterimage = tag.getBoolean("travelerAfterimage");
                if (blinkAfterimage && target == null) {
                    BeyonderUtil.useAbilityAsMob(this, ItemInit.BLINKAFTERIMAGE.get());
                } else if (blinkAfterimage && BeyonderUtil.getSpiritualityPercentInt(this) < 15) {
                    BeyonderUtil.useAbilityAsMob(this, ItemInit.BLINKAFTERIMAGE.get());
                } else if (!blinkAfterimage && target != null && BeyonderUtil.getSpiritualityPercentInt(this) >= 40) {
                    BeyonderUtil.useAbilityAsMob(this, ItemInit.BLINKAFTERIMAGE.get());
                }
                if (this.tickCount % 200 == 0) {
                    for (ShadowlessDemonicWolfEntity shadowlessDemonicWolfEntity : this.level().getEntitiesOfClass(ShadowlessDemonicWolfEntity.class, this.getBoundingBox().inflate(20))) {
                        BeyonderUtil.forceAlly(this, shadowlessDemonicWolfEntity);
                    }
                }
            }
            if (this.tickCount % 300 == 0) {
                BeyonderUtil.useAbilityAsMob(this, ItemInit.TRICKESCAPETRICK.get());
            }
            if (target != null) {
                for (Projectile pEntity : this.level().getEntitiesOfClass(Projectile.class, this.getBoundingBox().inflate(10))) {
                    if (!BeyonderUtil.isEntityAlly(this, pEntity)) {
                        float projectileHeight = pEntity.getBbHeight();
                        float projectileWidth = pEntity.getBbWidth();
                        float projectileSize = Math.min(50, Math.max(10, projectileHeight * projectileWidth * 100));
                        double distance = pEntity.distanceTo(this);
                        double pushThreshold = Math.max(8.0, projectileSize * 0.25);
                        if (distance <= pushThreshold) {
                            Vec3 playerPos = this.position();
                            Vec3 projectilePos = pEntity.position();
                            Vec3 pushDirection = projectilePos.subtract(playerPos).normalize();
                            double pushForce = (projectileSize / 15.0) * (pushThreshold / Math.max(0.3, distance)) * 1.5;
                            pushForce /= 5.0f;
                            pushForce = Math.min(pushForce, 5.0);
                            Vec3 pushVelocity = pushDirection.scale(pushForce);
                            pEntity.setDeltaMovement(pEntity.getDeltaMovement().add(pushVelocity));
                            pEntity.hurtMarked = true;
                        }
                    }
                }
                if (!this.isLunging() && !this.isHowling()) {
                    double distance = this.distanceTo(target);
                    if (distance <= 7 && this.tickCount % 30 == 0 && !this.isLunging()) {
                        target.hurt(this.level().damageSources().mobAttack(this), 35.0F);
                    }
                    if (distance <= 16.0D) {
                        this.getNavigation().moveTo(target, 1.4D);
                    } else if (distance <= 100.0D) {
                        this.getNavigation().moveTo(target, 1.5D);
                    }
                }
            }
            int lungeTicks = getLungeTicks();
            if (lungeTicks > 0) {
                if (lungeTicks == 18 && target != null) {
                    Vec3 targetLookVec = target.getLookAngle().scale(1);
                    Level level = this.level();
                    double targetX = target.getX() + targetLookVec.x();
                    double targetY = target.getY() + targetLookVec.y();
                    double targetZ = target.getZ() + targetLookVec.z();
                    BlockPos pos = new BlockPos((int) targetX, (int) targetY, (int) targetZ);
                    boolean teleported = false;
                    for (int i = 0; i < 5; i++) {
                        BlockState state = level.getBlockState(pos);
                        if (state.isAir() || state.getCollisionShape(level, pos).isEmpty()) {
                            this.teleportTo(targetX, Math.max(-62, targetY + i), targetZ);
                            teleported = true;
                            break;
                        } else {
                            pos = pos.above();
                        }
                    }
                    if (!teleported) {
                        Vec3 fallback = target.position().add(target.getLookAngle().normalize().scale(1.0));
                        this.teleportTo(fallback.x, fallback.y, fallback.z);
                    }
                }


                lungeTicks--;
                setLungeTicks(lungeTicks);
                if (lungeTicks == 0) {
                    setIsLunging(false);
                    setAnimationState(WolfAnimationState.IDLE);
                }
                if (lungeTicks == 14 && target != null) {
                    for (LivingEntity entity : this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(6.0))) {
                        if (entity instanceof ShadowlessDemonicWolfEntity) continue;
                        if (BeyonderUtil.isLookingAt(this, entity, 90)) {
                            entity.hurt(this.level().damageSources().mobAttack(this), 70.0F);
                        }
                    }
                }
            }
            int howlTicks = getHowlTicks();
            if (howlTicks > 0) {
                howlTicks--;
                setHowlTicks(howlTicks);
                if (howlTicks == 0) {
                    setIsHowling(false);
                    setAnimationState(WolfAnimationState.IDLE);
                }
            }
            boolean isSprintingNow = this.isSprinting();
            int sprintTicks = getSprintTicks();
            if (isSprintingNow) {
                sprintTicks = SPRINT_TRANSITION_DELAY;
                setWasSprinting(true);
                setSprintTicks(sprintTicks);
            } else if (sprintTicks > 0) {
                sprintTicks--;
                setSprintTicks(sprintTicks);
                if (sprintTicks == 0) {
                    setWasSprinting(false);
                }
            }

            if (!isLunging() && !isHowling()) {
                updateMovementAnimation();
            }
        }
    }

    @Override
    public double getMeleeAttackRangeSqr(LivingEntity pEntity) {
        return 16.0D;
    }

    public void triggerLunge() {
        setLungeTicks(LUNGE_DURATION);
        setIsLunging(true);
        setAnimationState(WolfAnimationState.LUNGE);
    }

    public boolean isLunging() {
        return this.entityData.get(IS_LUNGING);
    }

    public int getLungeTicks() {
        return this.entityData.get(LUNGE_TICKS);
    }

    private void setLungeTicks(int ticks) {
        this.entityData.set(LUNGE_TICKS, ticks);
    }

    private void setIsLunging(boolean lunging) {
        this.entityData.set(IS_LUNGING, lunging);
    }

    public float getLungeProgress() {
        return isLunging() ? 1.0f - ((float) getLungeTicks() / LUNGE_DURATION) : 0.0f;
    }

    public void triggerHowl() {
        setHowlTicks(HOWL_DURATION);
        setIsHowling(true);
        setAnimationState(WolfAnimationState.HOWL);
    }

    public boolean isHowling() {
        return this.entityData.get(IS_HOWLING);
    }

    public int getHowlTicks() {
        return this.entityData.get(HOWL_TICKS);
    }

    private void setHowlTicks(int ticks) {
        this.entityData.set(HOWL_TICKS, ticks);
    }

    private void setIsHowling(boolean howling) {
        this.entityData.set(IS_HOWLING, howling);
    }

    public float getHowlProgress() {
        return isHowling() ? 1.0f - ((float) getHowlTicks() / HOWL_DURATION) : 0.0f;
    }

    private int getSprintTicks() {
        return this.entityData.get(SPRINT_TICKS);
    }

    private void setSprintTicks(int ticks) {
        this.entityData.set(SPRINT_TICKS, ticks);
    }

    public int getAttackCooldown() {
        return this.entityData.get(ATTACK_COOLDOWN);
    }

    public void setAttackCooldown(int attackCooldown) {
        this.entityData.set(ATTACK_COOLDOWN, attackCooldown);
    }

    private boolean getWasSprinting() {
        return this.entityData.get(WAS_SPRINTING);
    }

    private void setWasSprinting(boolean wasSprinting) {
        this.entityData.set(WAS_SPRINTING, wasSprinting);
    }

    public boolean shouldUseSprintAnimation() {
        return getWasSprinting() || getSprintTicks() > 0;
    }

    private void updateMovementAnimation() {
        if (this.getDeltaMovement().horizontalDistanceSqr() > 0.0001) {
            if (shouldUseSprintAnimation() || this.getDeltaMovement().horizontalDistance() > 0.2) {
                setAnimationState(WolfAnimationState.SPRINT);
            } else {
                setAnimationState(WolfAnimationState.WALK);
            }
        } else {
            setAnimationState(WolfAnimationState.IDLE);
        }
    }

    public WolfAnimationState getCurrentAnimationState() {
        return WolfAnimationState.fromId(this.entityData.get(ANIMATION_STATE));
    }

    public void setAnimationState(WolfAnimationState state) {
        this.entityData.set(ANIMATION_STATE, state.getId());
    }

    public boolean isPlayingAnimation(WolfAnimationState state) {
        return getCurrentAnimationState() == state;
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
    public @Nullable AgeableMob getBreedOffspring(ServerLevel serverLevel, AgeableMob ageableMob) {
        return new ShadowlessDemonicWolfEntity(EntityInit.SHADOWLESS_DEMONIC_WOLF.get(), serverLevel);
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putInt("LungeTicks", getLungeTicks());
        compound.putInt("HowlTicks", getHowlTicks());
        compound.putInt("SprintTicks", getSprintTicks());
        compound.putInt("AttackCooldown", this.getAttackCooldown());
        compound.putBoolean("WasSprinting", getWasSprinting());
        compound.putInt("AnimationState", getCurrentAnimationState().getId());
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        setLungeTicks(compound.getInt("LungeTicks"));
        setHowlTicks(compound.getInt("HowlTicks"));
        setSprintTicks(compound.getInt("SprintTicks"));
        setWasSprinting(compound.getBoolean("WasSprinting"));
        setAttackCooldown(compound.getInt("AttackCooldown"));
        setAnimationState(WolfAnimationState.fromId(compound.getInt("AnimationState")));
        setIsLunging(getLungeTicks() > 0);
        setIsHowling(getHowlTicks() > 0);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<>(this, "controller", 0, this::predicate));
    }

    private <T extends GeoAnimatable> PlayState predicate(AnimationState<T> animationState) {
        if (isLunging()) {
            animationState.getController().setAnimation(RawAnimation.begin().then("animation.demonwolf.lunge", Animation.LoopType.PLAY_ONCE));
            return PlayState.CONTINUE;
        }
        if (isHowling()) {
            animationState.getController().setAnimation(RawAnimation.begin().then("animation.demonwolf.howl", Animation.LoopType.PLAY_ONCE));
            return PlayState.CONTINUE;
        }
        if (getCurrentAnimationState() == WolfAnimationState.SPRINT) {
            animationState.getController().setAnimation(RawAnimation.begin().then("animation.demonwolf.sprint", Animation.LoopType.LOOP));
            return PlayState.CONTINUE;
        }
        if (getCurrentAnimationState() == WolfAnimationState.WALK) {
            animationState.getController().setAnimation(RawAnimation.begin().then("animation.demonwolf.walk", Animation.LoopType.LOOP));
            return PlayState.CONTINUE;
        }
        animationState.getController().setAnimation(RawAnimation.begin().then("animation.demonwolf.idle", Animation.LoopType.LOOP));
        return PlayState.CONTINUE;
    }

    public String getCurrentAnimation() {
        return switch (getCurrentAnimationState()) {
            case LUNGE -> "lunge";
            case HOWL -> "howl";
            case SPRINT -> "sprint";
            case WALK -> "walk";
            default -> "idle";
        };
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    public static AttributeSupplier setAttributes() {
        return Animal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 240)
                .add(Attributes.ATTACK_DAMAGE, 12.0f)
                .add(Attributes.FOLLOW_RANGE, 50.0f)
                .add(Attributes.ARMOR, 12.0f)
                .add(Attributes.ARMOR_TOUGHNESS, 4.0f)
                .add(Attributes.ATTACK_SPEED, 5.0f)
                .add(Attributes.MOVEMENT_SPEED, 0.35f).build();
    }

    public void forceLookAtEntity(LivingEntity target) {
        if (target == null || !target.isAlive()) {
            return;
        }
        double dx = target.getX() - this.getX();
        double dz = target.getZ() - this.getZ();
        float desiredYaw = (float) (Mth.atan2(dz, dx) * (180F / Math.PI)) - 90F;
        this.setYRot(desiredYaw);
        this.yBodyRot = desiredYaw;
        this.yHeadRot = desiredYaw;
    }

    public static boolean checkEndIslandSpawnRules(EntityType<? extends ShadowlessDemonicWolfEntity> entityType, ServerLevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        if (level.getLevel().dimension() != Level.END) {
            return false;
        }

        BlockPos centerPos = new BlockPos(0, pos.getY(), 0);
        double distanceFromCenter = Math.sqrt(pos.distSqr(centerPos));
        if (distanceFromCenter < 1000.0) {
            return false;
        }

        if (level.getRawBrightness(pos, 0) > 8) {
            return false;
        }

        BlockState blockBelow = level.getBlockState(pos.below());
        if (!blockBelow.isValidSpawn(level, pos.below(), entityType)) {
            return false;
        }
        return level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir();
    }
}