package net.swimmingtuna.lotm.entity.Mobs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.beyonder.api.BeyonderClass;
import net.swimmingtuna.lotm.entity.ApprenticeDoorEntity;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.init.EntityInit;
import net.swimmingtuna.lotm.init.ItemInit;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Apprentice.TrickWind;
import net.swimmingtuna.lotm.item.BeyonderAbilities.SimpleAbilityItem;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animatable.instance.SingletonAnimatableInstanceCache;
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.object.PlayState;

public class DeepSeaMarlinEntity extends LOTMob implements GeoEntity {

    private AnimatableInstanceCache cache = new SingletonAnimatableInstanceCache(this);

    private static final EntityDataAccessor<Integer> ATTACK_COOLDOWN = SynchedEntityData.defineId(DeepSeaMarlinEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ANIMATION_STATE = SynchedEntityData.defineId(DeepSeaMarlinEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TRICK_ELECTRIC_SHOCK_TIMER = SynchedEntityData.defineId(DeepSeaMarlinEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TRICK_WIND_TIMER = SynchedEntityData.defineId(DeepSeaMarlinEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TRICK_FOG_TIMER = SynchedEntityData.defineId(DeepSeaMarlinEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DOOR_DASH_COOLDOWN = SynchedEntityData.defineId(DeepSeaMarlinEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> IS_DASHING = SynchedEntityData.defineId(DeepSeaMarlinEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> TIME_OUT_OF_WATER = SynchedEntityData.defineId(DeepSeaMarlinEntity.class, EntityDataSerializers.INT);

    // Animation states enum
    public enum MarlinAnimationState {
        IDLE(0),
        SWIMMING(1),
        ATTACKING(2),
        DASHING(3);

        private final int id;

        MarlinAnimationState(int id) {
            this.id = id;
        }

        public int getId() {
            return id;
        }

        public static MarlinAnimationState fromId(int id) {
            for (MarlinAnimationState state : values()) {
                if (state.id == id) {
                    return state;
                }
            }
            return IDLE;
        }
    }

    @Override
    public void remove(RemovalReason pReason) {
        LOTM.sendMessageToAllPlayers("REMOVED MARLIN BECAUSE OF " + pReason);
        super.remove(pReason);
    }

    @Override
    public SpawnGroupData finalizeSpawn(@NotNull ServerLevelAccessor level, @NotNull DifficultyInstance difficulty, @NotNull MobSpawnType spawnType, @Nullable SpawnGroupData spawnData, @Nullable CompoundTag dataTag) {
        LOTM.sendMessageToAllPlayers("FINALIZED SPAWN");
        return super.finalizeSpawn(level, difficulty, spawnType, spawnData, dataTag);
    }

    public DeepSeaMarlinEntity(EntityType<? extends LOTMob> pEntityType, Level pLevel) {
        super(pEntityType, pLevel);
        LOTM.sendMessageToAllPlayers("CONSTRUCTOR CALLED!");
        this.moveControl = new SmoothSwimmingMoveControl(this, 85, 10, 0.02F, 0.1F, true);
        this.lookControl = new SmoothSwimmingLookControl(this, 10);
        this.setPathfindingMalus(BlockPathTypes.WATER, 0.0F);
    }

    @Override
    public boolean checkSpawnRules(LevelAccessor level, MobSpawnType spawnType) {
        boolean result = super.checkSpawnRules(level, spawnType);
        LOTM.sendMessageToAllPlayers("checkSpawnRules: " + result + " at " + this.blockPosition());
        return result;
    }

    @Override
    public boolean checkSpawnObstruction(LevelReader level) {
        BlockPos pos = this.blockPosition();
        if (!level.getFluidState(pos).is(FluidTags.WATER)) {
            return false;
        }
        AABB spawnBox = this.getBoundingBox();
        return level.noCollision(this, spawnBox);
    }

    @Override
    public @Nullable LOTMob getBreedOffspring(ServerLevel serverLevel, LOTMob mate) {
        return new DeepSeaMarlinEntity(EntityInit.DEEP_SEA_MARLIN.get(), serverLevel);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ATTACK_COOLDOWN, 0);
        this.entityData.define(ANIMATION_STATE, MarlinAnimationState.IDLE.getId());
        this.entityData.define(TRICK_ELECTRIC_SHOCK_TIMER, 0);
        this.entityData.define(TRICK_WIND_TIMER, 0);
        this.entityData.define(TRICK_FOG_TIMER, 0);
        this.entityData.define(DOOR_DASH_COOLDOWN, 0);
        this.entityData.define(IS_DASHING, false);
        this.entityData.define(TIME_OUT_OF_WATER, 0);
    }



    @Override
    protected PathNavigation createNavigation(Level pLevel) {
        return new WaterBoundPathNavigation(this, pLevel);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new TryFindWaterGoal(this));
        this.goalSelector.addGoal(1, new DoorDashGoal(this));
        this.goalSelector.addGoal(4, new MeleeAttackGoal(this, 2.0D, true));
        this.goalSelector.addGoal(5, new RandomSwimmingGoal(this, 1.0D, 40));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public int getMentalStrength() {
        return 60;
    }

    @Override
    public int getCurrentSequence() {
        return 8;
    }

    @Override
    public BeyonderClass getCurrentPathway() {
        return BeyonderClassInit.APPRENTICE.get();
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean result = super.doHurtTarget(target);
        if (result && target instanceof LivingEntity livingEntity) {
            // Apply electric shock effect on hit
            float bbHeight = livingEntity.getBbHeight();
            float bbWidth = livingEntity.getBbWidth();
            int particleCount = (int) Math.max(10, (bbWidth + bbHeight) * 2);
            double targetX = livingEntity.getX();
            double targetY = livingEntity.getY();
            double targetZ = livingEntity.getZ();

            for (int i = 0; i < particleCount; i++) {
                double offsetX = (random.nextDouble() * 2 - 1) * (bbWidth / 2);
                double offsetY = random.nextDouble() * bbHeight;
                double offsetZ = (random.nextDouble() * 2 - 1) * (bbWidth / 2);
                if (livingEntity.level() instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(ParticleTypes.BUBBLE, targetX + offsetX, targetY + offsetY, targetZ + offsetZ, 0, 0.0, 0.0, 0.0, 0.0);
                }
            }
        }
        return result;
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

            // Handle cooldown timers
            int attackCooldown = this.getAttackCooldown();
            int trickElectricShockTimer = this.getTrickElectricShockTimer();
            int trickWindTimer = this.getTrickWindTimer();
            int trickFogTimer = this.getTrickFogTimer();
            int doorDashCooldown = this.getDoorDashCooldown();

            if (attackCooldown >= 1) {
                this.setAttackCooldown(attackCooldown - 1);
            }
            if (trickElectricShockTimer >= 1) {
                this.setTrickElectricShockTimer(trickElectricShockTimer - 1);
            }
            if (trickWindTimer >= 1) {
                this.setTrickWindTimer(trickWindTimer - 1);
            }
            if (trickFogTimer >= 1) {
                this.setTrickFogTimer(trickFogTimer - 1);
            }
            if (doorDashCooldown >= 1) {
                this.setDoorDashCooldown(doorDashCooldown - 1);
            }

            if (attackCooldown == 0 && this.getTarget() != null) {
                this.setAttackCooldown(100);
                int random = (int) BeyonderUtil.getPositiveRandomInRange(100);

                if (random < 25 && trickElectricShockTimer == 0) {
                    this.setTrickElectricShockTimer(40);
                } else if (random < 50 && trickWindTimer == 0) {
                    this.setTrickWindTimer(40);
                } else if (random < 75 && trickFogTimer == 0) {
                    this.setTrickFogTimer(40);
                }
            }

            // Execute abilities
            if (trickElectricShockTimer == 1) {
                BeyonderUtil.useSpirituality(this, 50);
                for (LivingEntity living : BeyonderUtil.getNonAlliesNearby(this, 10)) {
                    if (living == this) {
                        continue;
                    }
                    // Spawn electric particles
                    if (this.level() instanceof ServerLevel serverLevel) {
                        float bbHeight = living.getBbHeight();
                        float bbWidth = living.getBbWidth();
                        int particleCount = (int) Math.max(15, (bbWidth + bbHeight) * 3);
                        double targetX = living.getX();
                        double targetY = living.getY();
                        double targetZ = living.getZ();
                        for (int i = 0; i < particleCount; i++) {
                            double offsetX = (random.nextDouble() * 2 - 1) * (bbWidth / 2);
                            double offsetY = random.nextDouble() * bbHeight;
                            double offsetZ = (random.nextDouble() * 2 - 1) * (bbWidth / 2);
                            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, targetX + offsetX, targetY + offsetY, targetZ + offsetZ, 0, 0.0, 0.0, 0.0, 0.0);
                        }
                    }
                    BeyonderUtil.applyStun(living, 30);
                    living.hurt(this.damageSources().mobAttack(this), 2.0F);
                }
                SimpleAbilityItem.addCooldown(this, ItemInit.TRICKELECTRICSHOCK.get(), 300);
            }

            if (trickWindTimer == 1) {
                BeyonderUtil.useSpirituality(this, 40);
                if (this.getTarget() != null) {
                    if (BeyonderUtil.getPercentHealthInt(this) >= BeyonderUtil.getPercentHealthInt(this.getTarget())) {
                        TrickWind.pull(this);
                    } else {
                        TrickWind.push(this);
                    }
                }
                SimpleAbilityItem.addCooldown(this, ItemInit.TRICKWIND.get(), 300);
            }

            if (trickFogTimer == 1) {
                BeyonderUtil.useAbilityAsMob(this, ItemInit.TRICKFOG.get());
            }

            // Update movement animation
            updateMovementAnimation();

            // Track time out of water
            if (!this.isInWater() && !this.isInWaterOrBubble()) {
                this.setTimeOutOfWater(this.getTimeOutOfWater() + 1);

                // After 5 seconds (100 ticks), start taking damage
                if (this.getTimeOutOfWater() > 100 && this.tickCount % 20 == 0) {
                    this.hurt(this.damageSources().dryOut(), 2.0F);
                }
            } else {
                // Reset timer when back in water
                this.setTimeOutOfWater(0);
            }
        }
    }

    private void updateMovementAnimation() {
        if (this.getIsDashing()) {
            setAnimationState(MarlinAnimationState.DASHING);
        } else if (this.getDeltaMovement().horizontalDistanceSqr() > 0.0001 || !this.isInWater()) {
            setAnimationState(MarlinAnimationState.SWIMMING);
        } else {
            setAnimationState(MarlinAnimationState.IDLE);
        }
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public MobType getMobType() {
        return MobType.WATER;
    }

    @Override
    public boolean canBeLeashed(net.minecraft.world.entity.player.Player player) {
        return false;
    }

    @Override
    public void setYRot(float yRot) {
        if (!this.isInWater() && !this.isInWaterOrBubble()) {
            return;
        }
        super.setYRot(yRot);
    }

    @Override
    public void setXRot(float xRot) {
        if (!this.isInWater() && !this.isInWaterOrBubble()) {
            return;
        }
        super.setXRot(xRot);
    }

    @Override
    public void travel(@NotNull Vec3 travelVector) {
        if (this.isEffectiveAi() && this.isInWater()) {
            this.moveRelative(this.getSpeed(), travelVector);
            this.move(MoverType.SELF, this.getDeltaMovement());
            this.setDeltaMovement(this.getDeltaMovement().scale(0.9D));
            if (this.getTarget() == null) {
                this.setDeltaMovement(this.getDeltaMovement().add(0.0D, -0.005D, 0.0D));
            }
        } else {
            super.travel(travelVector);
        }
    }

    public MarlinAnimationState getCurrentAnimationState() {
        return MarlinAnimationState.fromId(this.entityData.get(ANIMATION_STATE));
    }

    public void setAnimationState(MarlinAnimationState state) {
        this.entityData.set(ANIMATION_STATE, state.getId());
    }

    // Getter and Setter methods
    public int getAttackCooldown() {
        return this.entityData.get(ATTACK_COOLDOWN);
    }

    public void setAttackCooldown(int cooldown) {
        this.entityData.set(ATTACK_COOLDOWN, cooldown);
    }

    public int getTrickElectricShockTimer() {
        return this.entityData.get(TRICK_ELECTRIC_SHOCK_TIMER);
    }

    public void setTrickElectricShockTimer(int timer) {
        this.entityData.set(TRICK_ELECTRIC_SHOCK_TIMER, timer);
    }

    public int getTrickWindTimer() {
        return this.entityData.get(TRICK_WIND_TIMER);
    }

    public void setTrickWindTimer(int timer) {
        this.entityData.set(TRICK_WIND_TIMER, timer);
    }

    public int getTrickFogTimer() {
        return this.entityData.get(TRICK_FOG_TIMER);
    }

    public void setTrickFogTimer(int timer) {
        this.entityData.set(TRICK_FOG_TIMER, timer);
    }

    public int getDoorDashCooldown() {
        return this.entityData.get(DOOR_DASH_COOLDOWN);
    }

    public void setDoorDashCooldown(int cooldown) {
        this.entityData.set(DOOR_DASH_COOLDOWN, cooldown);
    }

    public boolean getIsDashing() {
        return this.entityData.get(IS_DASHING);
    }

    public void setIsDashing(boolean dashing) {
        this.entityData.set(IS_DASHING, dashing);
    }

    public int getTimeOutOfWater() {
        return this.entityData.get(TIME_OUT_OF_WATER);
    }

    public void setTimeOutOfWater(int time) {
        this.entityData.set(TIME_OUT_OF_WATER, time);
    }

    @Override
    public double getMeleeAttackRangeSqr(LivingEntity pEntity) {
        return 16.0D;
    }

    @Override
    protected void dropCustomDeathLoot(@NotNull DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        this.spawnAtLocation(ItemInit.DEEP_SEA_MARLINS_BLOOD.get(), 1 + random.nextInt(2 + looting));
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putInt("AnimationState", getCurrentAnimationState().getId());
        compound.putInt("AttackCooldown", this.getAttackCooldown());
        compound.putInt("TrickElectricShockTimer", this.getTrickElectricShockTimer());
        compound.putInt("TrickWindTimer", this.getTrickWindTimer());
        compound.putInt("TrickFogTimer", this.getTrickFogTimer());
        compound.putInt("DoorDashCooldown", this.getDoorDashCooldown());
        compound.putBoolean("IsDashing", this.getIsDashing());
        compound.putInt("TimeOutOfWater", this.getTimeOutOfWater());
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        setAnimationState(MarlinAnimationState.fromId(compound.getInt("AnimationState")));
        this.setAttackCooldown(compound.getInt("AttackCooldown"));
        this.setTrickElectricShockTimer(compound.getInt("TrickElectricShockTimer"));
        this.setTrickWindTimer(compound.getInt("TrickWindTimer"));
        this.setTrickFogTimer(compound.getInt("TrickFogTimer"));
        this.setDoorDashCooldown(compound.getInt("DoorDashCooldown"));
        this.setIsDashing(compound.getBoolean("IsDashing"));
        this.setTimeOutOfWater(compound.getInt("TimeOutOfWater"));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<>(this, "controller", 0, this::predicate));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    public static AttributeSupplier setAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 95.0D)
                .add(Attributes.ATTACK_DAMAGE, 8.0D)
                .add(Attributes.FOLLOW_RANGE, 45.0D)
                .add(Attributes.MOVEMENT_SPEED, 1.2D)
                .add(Attributes.ATTACK_SPEED, 2.3D)
                .add(ForgeMod.SWIM_SPEED.get(), 1.8D)
                .build();
    }

    private <T extends GeoAnimatable> PlayState predicate(AnimationState<T> animationState) {
        MarlinAnimationState currentState = getCurrentAnimationState();

        switch (currentState) {
            case DASHING:
                animationState.getController().setAnimation(RawAnimation.begin().then("animation.marlin.dash", Animation.LoopType.PLAY_ONCE));
                return PlayState.CONTINUE;
            case SWIMMING:
                animationState.getController().setAnimation(RawAnimation.begin().then("animation.marlin.idle", Animation.LoopType.LOOP));
                return PlayState.CONTINUE;
            case ATTACKING:
                animationState.getController().setAnimation(RawAnimation.begin().then("animation.marlin.bite", Animation.LoopType.PLAY_ONCE));
                return PlayState.CONTINUE;
            default:
                animationState.getController().setAnimation(RawAnimation.begin().then("animation.marlin.idle", Animation.LoopType.LOOP));
                return PlayState.CONTINUE;
        }
    }


    public static boolean checkDeepSeaMarlinSpawnRules(EntityType<? extends DeepSeaMarlinEntity> entityType, ServerLevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        if (level.getLevel().dimension() != Level.OVERWORLD) {
            LOTM.LOGGER.info("FAILED TO SPAWN CUZ NOT IN OVERWORLD");
            return false;
        }
        /*int seaLevel = level.getSeaLevel();
        if (pos.getY() > seaLevel) {
            return false;
        }*/
        LOTM.LOGGER.info("RETURNED " + level.getFluidState(pos).is(FluidTags.WATER));
        return level.getFluidState(pos).is(FluidTags.WATER);
    }

    /**
     * Custom AI Goal for door-dashing through blocks to chase target
     */
    static class DoorDashGoal extends Goal {
        private final DeepSeaMarlinEntity marlin;
        private LivingEntity target;
        private int dashProgress;
        private BlockPos dashStartPos;
        private BlockPos dashTargetPos;
        private static final int DASH_DURATION = 20;

        public DoorDashGoal(DeepSeaMarlinEntity marlin) {
            this.marlin = marlin;
        }

        @Override
        public boolean canUse() {
            if (this.marlin.getDoorDashCooldown() > 0) {
                return false;
            }

            LivingEntity target = this.marlin.getTarget();
            if (target == null || !target.isAlive()) {
                return false;
            }

            double distance = this.marlin.distanceTo(target);
            if (distance < 5 || distance > 25) {
                return false;
            }

            if (this.marlin.getSensing().hasLineOfSight(target)) {
                return false;
            }

            return this.marlin.getRandom().nextFloat() < 0.3F;
        }

        @Override
        public void start() {
            this.target = this.marlin.getTarget();
            this.dashProgress = 0;
            this.dashStartPos = this.marlin.blockPosition();
            this.dashTargetPos = this.target.blockPosition();
            this.marlin.setIsDashing(true);
            this.marlin.setDoorDashCooldown(200);

            if (!this.marlin.level().isClientSide()) {
                createDoorAtPosition(this.dashStartPos);
            }

            this.marlin.playSound(SoundEvents.ENDERMAN_TELEPORT, 1.0F, 1.0F);
        }

        @Override
        public boolean canContinueToUse() {
            return this.dashProgress < DASH_DURATION && this.target != null && this.target.isAlive();
        }

        @Override
        public void tick() {
            this.dashProgress++;
            double progress = (double) this.dashProgress / DASH_DURATION;
            double x = Mth.lerp(progress, this.dashStartPos.getX() + 0.5, this.dashTargetPos.getX() + 0.5);
            double y = Mth.lerp(progress, this.dashStartPos.getY(), this.dashTargetPos.getY());
            double z = Mth.lerp(progress, this.dashStartPos.getZ() + 0.5, this.dashTargetPos.getZ() + 0.5);

            this.marlin.setPos(x, y, z);
            this.marlin.setNoGravity(true);
            if (this.marlin.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.PORTAL,
                        this.marlin.getX(),
                        this.marlin.getY() + this.marlin.getBbHeight() / 2,
                        this.marlin.getZ(),
                        5, 0.3, 0.3, 0.3, 0.0);
            }
        }

        @Override
        public void stop() {
            this.marlin.setIsDashing(false);
            this.marlin.setNoGravity(false);

            if (!this.marlin.level().isClientSide()) {
                createDoorAtPosition(this.marlin.blockPosition());
            }
            this.marlin.playSound(SoundEvents.ENDERMAN_TELEPORT, 1.0F, 1.0F);

            this.target = null;
            this.dashStartPos = null;
            this.dashTargetPos = null;
        }

        private void createDoorAtPosition(BlockPos pos) {
            Level level = this.marlin.level();
            BlockPos doorPos = pos;
            for (int i = -1; i <= 1; i++) {
                BlockPos checkPos = pos.offset(0, i, 0);
                if (level.isEmptyBlock(checkPos) && level.isEmptyBlock(checkPos.above())) {
                    doorPos = checkPos;
                    break;
                }
            }

            Direction facing = Direction.NORTH;
            if (this.target != null) {
                Vec3 lookVec = this.target.position().subtract(this.marlin.position()).normalize();
                facing = Direction.getNearest(lookVec.x, 0, lookVec.z);
            }

            float yaw = switch (facing) {
                case NORTH -> 0F;
                case WEST -> 90F;
                case SOUTH -> 180F;
                default -> 270F;
            };

            ApprenticeDoorEntity door = new ApprenticeDoorEntity(
                    level,
                    this.marlin,
                    this.marlin.getCurrentSequence(),
                    60,
                    yaw,
                    (float) doorPos.getX() + 0.5F,
                    (float) doorPos.getY(),
                    (float) doorPos.getZ() + 0.5F,
                    level,
                    ApprenticeDoorEntity.DoorAnimationKind.FADE_IN
            );

            double x = doorPos.getX() + 0.5;
            double y = doorPos.getY();
            double z = doorPos.getZ() + 0.5;

            switch (facing) {
                case NORTH -> z += 0.25;
                case WEST -> x += 0.25;
                case SOUTH -> z += 0.75;
                case EAST -> x += 0.75;
            }

            door.setPos(x, y, z);
            level.addFreshEntity(door);
        }
    }
}