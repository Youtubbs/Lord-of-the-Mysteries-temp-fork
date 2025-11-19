package net.swimmingtuna.lotm.entity.Mobs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.beyonder.api.BeyonderClass;
import net.swimmingtuna.lotm.entity.SpaceRiftEntity;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.init.EntityInit;
import net.swimmingtuna.lotm.init.ItemInit;
import net.swimmingtuna.lotm.init.ParticleInit;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Apprentice.Sealing;
import net.swimmingtuna.lotm.item.BeyonderAbilities.SimpleAbilityItem;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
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

import static net.swimmingtuna.lotm.util.BeyonderUtil.useAbilityAsMob;

public class InterdimensionalHunterEntity extends LOTMob implements GeoEntity {

    private AnimatableInstanceCache cache = new SingletonAnimatableInstanceCache(this);

    // Entity Data Accessors
    private static final EntityDataAccessor<Integer> CURRENT_ANIMATION = SynchedEntityData.defineId(InterdimensionalHunterEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ANIMATION_TICK = SynchedEntityData.defineId(InterdimensionalHunterEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ATTACK_COOLDOWN = SynchedEntityData.defineId(InterdimensionalHunterEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> USE_COPIED_ABILITY_TIMER = SynchedEntityData.defineId(InterdimensionalHunterEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> IS_PLAYING_ANIMATION = SynchedEntityData.defineId(InterdimensionalHunterEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> MAX_LIFE = SynchedEntityData.defineId(InterdimensionalHunterEntity.class, EntityDataSerializers.INT);

    public enum HunterAnimation {
        IDLE("animation.interdimensional.idle", 2.0f, true),
        WALK("animation.interdimensional.walk", 2.0f, true),
        CAGE("animation.interdimensional.cage", 1.5f, false),
        STAFF_SLAM("animation.interdimensional.staffslam", 1.5f, false),
        SPEAR_STAB("animation.interdimensional.spearstab", 2.0f, false),
        SCRIBE("animation.interdimensional.scribe", 2.0f, false),
        EXTEND_HAND("animation.interdimensional.extendhand", 6.75f, false),
        AXE("animation.interdimensional.axe", 3.0f, false),
        CROSSBOW("animation.interdimensional.crossbow", 2.25f, false),
        SLASH("animation.interdimensional.slash", 2.125f, false),
        CHARGE("animation.interdimensional.charge", 2.0833f, false);

        private final String animationName;
        private final int durationTicks;
        private final boolean isLooping;

        HunterAnimation(String animationName, float durationSeconds, boolean isLooping) {
            this.animationName = animationName;
            this.durationTicks = (int) (durationSeconds * 20);
            this.isLooping = isLooping;
        }

        public String getAnimationName() {
            return animationName;
        }

        public int getDurationTicks() {
            return durationTicks;
        }

        public boolean isLooping() {
            return isLooping;
        }

        public static HunterAnimation fromId(int id) {
            HunterAnimation[] animations = values();
            if (id >= 0 && id < animations.length) {
                return animations[id];
            }
            return IDLE;
        }
    }

    @Override
    public float getFlySpeed() {
        return 0.03f;
    }

    public InterdimensionalHunterEntity(EntityType<InterdimensionalHunterEntity> pEntityType, Level pLevel) {
        super(pEntityType, pLevel);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(CURRENT_ANIMATION, HunterAnimation.IDLE.ordinal());
        this.entityData.define(ANIMATION_TICK, 0);
        this.entityData.define(MAX_LIFE, 0);
        this.entityData.define(ATTACK_COOLDOWN, 0);
        this.entityData.define(USE_COPIED_ABILITY_TIMER, 0);
        this.entityData.define(IS_PLAYING_ANIMATION, false);
    }


    public void playAnimation(HunterAnimation animation) {
        if (!isPlayingAnimation() || getCurrentAnimation() != animation) {
            this.entityData.set(CURRENT_ANIMATION, animation.ordinal());
            this.entityData.set(ANIMATION_TICK, 0);
            this.entityData.set(IS_PLAYING_ANIMATION, !animation.isLooping());
        }
    }

    public void forcePlayAnimation(HunterAnimation animation) {
        this.entityData.set(CURRENT_ANIMATION, animation.ordinal());
        this.entityData.set(ANIMATION_TICK, 0);
        this.entityData.set(IS_PLAYING_ANIMATION, !animation.isLooping());
    }

    public void triggerAnimation(HunterAnimation animation) {
        if (!isPlayingAnimation()) {
            forcePlayAnimation(animation);
        }
    }

    public HunterAnimation getCurrentAnimation() {
        return HunterAnimation.fromId(this.entityData.get(CURRENT_ANIMATION));
    }

    public int getMaxLife() {
        return this.entityData.get(MAX_LIFE);
    }

    public void setMaxLife(int maxLife) {
        this.entityData.set(MAX_LIFE, maxLife);
    }


    public int getAnimationTick() {
        return this.entityData.get(ANIMATION_TICK);
    }

    /**
     * Returns true if a non-looping animation is currently playing
     */
    public boolean isPlayingAnimation() {
        return this.entityData.get(IS_PLAYING_ANIMATION);
    }

    /**
     * Returns true if a specific animation is currently playing
     */
    public boolean isPlayingAnimation(HunterAnimation animation) {
        return getCurrentAnimation() == animation && isPlayingAnimation();
    }

    public float getAnimationProgress() {
        HunterAnimation current = getCurrentAnimation();
        if (current.getDurationTicks() == 0) return 1.0f;
        return Math.min(1.0f, (float) getAnimationTick() / current.getDurationTicks());
    }

    public boolean isAnimationFinished() {
        HunterAnimation current = getCurrentAnimation();
        return !current.isLooping() && getAnimationTick() >= current.getDurationTicks();
    }

    /**
     * Gets the remaining ticks until the animation finishes
     */
    public int getAnimationTicksRemaining() {
        HunterAnimation current = getCurrentAnimation();
        return Math.max(0, current.getDurationTicks() - getAnimationTick());
    }

    /**
     * Stops the current animation and returns to idle
     */
    public void stopAnimation() {
        this.entityData.set(CURRENT_ANIMATION, HunterAnimation.IDLE.ordinal());
        this.entityData.set(ANIMATION_TICK, 0);
        this.entityData.set(IS_PLAYING_ANIMATION, false);
    }


    @Override
    public boolean isInvulnerableTo(DamageSource damageSource) {
        return super.isInvulnerableTo(damageSource);
    }

    @Override
    public int getMentalStrength() {
        return 230;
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
            BeyonderUtil.applyStun(livingEntity, 5);
            BeyonderUtil.applyMentalDamage(this, livingEntity, 3);
        }
        return result;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        this.targetSelector.addGoal(2, new TargetStrongestEntityGoal(this));

    }

    @Override
    public int getCurrentSequence() {
        return 2;
    }

    @Override
    protected void actuallyHurt(DamageSource pDamageSource, float pDamageAmount) {
        if (pDamageSource.getEntity() instanceof LivingEntity living && this.getTarget() != null && !(living instanceof InterdimensionalHunterEntity)) {
            this.setTarget(living);
        }
        super.actuallyHurt(pDamageSource, pDamageAmount);
    }

    @Override
    public BeyonderClass getCurrentPathway() {
        return BeyonderClassInit.APPRENTICE.get();
    }

    @Override
    public boolean shouldUseAbilities() {
        return true;
    }

    @Override
    public List<Item> getAbilities() {
        List<Item> abilityNames = new ArrayList<>();
        abilityNames.add(ItemInit.TRICKWIND.get());
        abilityNames.add(ItemInit.TRICKBURNING.get());
        abilityNames.add(ItemInit.TRICKBLACKCURTAIN.get());
        abilityNames.add(ItemInit.TRICKFOG.get());
        abilityNames.add(ItemInit.TRICKFLASH.get());
        abilityNames.add(ItemInit.TRICKTELEKENISIS.get());
        abilityNames.add(ItemInit.TRICKFREEZING.get());
        abilityNames.add(ItemInit.TRICKTUMBLE.get());
        abilityNames.add(ItemInit.SEPARATE_WORM_OF_STAR.get());
        abilityNames.add(ItemInit.DOOR_MIRAGE.get());
        abilityNames.add(ItemInit.BLINK.get());
        return abilityNames;
    }

    @Override
    public void tick() {
        super.tick();

        if (!this.level().isClientSide()) {
            if (this.getMaxLife() != 0 && this.tickCount >= this.getMaxLife()) {
                this.discard();
            }
            if (this.getTarget() != null) {
                this.forceLookAtEntity(this.getTarget());
            }
            /*
            if (this.tickCount % 200 == 0 && this.getTarget() == null) {
                for (LivingEntity living : BeyonderUtil.getNonAlliesNearby(this, 50)) {
                    if (BeyonderUtil.isLookingAt(living, this, 40)) {
                        this.setTarget(living);
                        break;
                    }
                }
            }

             */
            if (this.getPersistentData().contains("interdimensionalHunterCreator")) {
                UUID uuid = this.getPersistentData().getUUID("interdimensionalHunterCreator");
                LivingEntity creator = BeyonderUtil.getLivingEntityFromUUID(this.level(), uuid);
                if (creator != null) {
                    for (EquipmentSlot slot : EquipmentSlot.values()) {
                        this.setItemSlot(slot, creator.getItemBySlot(slot).copy());
                    }
                    CompoundTag playerData = creator.getPersistentData();
                    CompoundTag filteredData = new CompoundTag();

                    for (String key : playerData.getAllKeys()) {
                        if (!key.equals("MaxLife")) {
                            if (playerData.get(key) != null) {
                                filteredData.put(key, playerData.get(key).copy());
                            }
                        }
                    }

                    CompoundTag cloneData = this.getPersistentData();
                    cloneData.merge(filteredData);
                    for (Attribute attribute : ForgeRegistries.ATTRIBUTES.getValues()) {
                        AttributeInstance playerAttribute = creator.getAttribute(attribute);
                        AttributeInstance cloneAttribute = this.getAttribute(attribute);
                        if (playerAttribute != null && cloneAttribute != null) {
                            cloneAttribute.setBaseValue(playerAttribute.getBaseValue());
                            for (AttributeModifier modifier : playerAttribute.getModifiers()) {
                                if (!cloneAttribute.hasModifier(modifier)) {
                                    cloneAttribute.addPermanentModifier(modifier);
                                }
                            }
                        }
                    }
                    BeyonderUtil.setScale(this, BeyonderUtil.getScale(creator));
                    this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(creator.getMaxHealth());
                    this.setHealth(creator.getHealth());
                    for (MobEffectInstance effect : creator.getActiveEffects()) {
                        this.addEffect(new MobEffectInstance(effect));
                    }

                    Set<String> playerTags = creator.getTags();
                    for (String tag : playerTags) {
                        this.addTag(tag);
                    }
                    if (BeyonderUtil.canFly(creator)) {
                        BeyonderUtil.startFlying(this, 0.12f * BeyonderUtil.getDamage(this, ItemInit.TELEPORTATION.get()), 5000);
                    } else {
                        this.setIsFlying(false);
                    }
                }
            }
            HunterAnimation currentAnimation = this.getCurrentAnimation();
            int animTick = getAnimationTick();
            if (currentAnimation.isLooping()) {
                this.entityData.set(ANIMATION_TICK, (animTick + 1) % currentAnimation.getDurationTicks());
            } else {
                if (animTick < currentAnimation.getDurationTicks()) {
                    this.entityData.set(ANIMATION_TICK, animTick + 1);
                } else if (isPlayingAnimation()) {
                    stopAnimation();
                }
            }

            if (BeyonderUtil.inCombat(this)) {
                LivingEntity attacker = this.getLastAttacker();
                if (attacker != null && attacker.distanceTo(this) < 40 && attacker != this) {
                    this.setTarget(attacker);
                }
            }
            this.handleAnimationLogic();
            if (this.getTarget() != null) {
                if (!this.isPlayingAnimation()) {
                    CompoundTag copiedAbilities = this.getPersistentData().getCompound("copiedAbilities");
                    int amountOfCopiedAbilities = 0;
                    for (String key : copiedAbilities.getAllKeys()) {
                        amountOfCopiedAbilities++;
                    }
                    LivingEntity target = this.getTarget();
                    int random = (int) BeyonderUtil.getPositiveRandomInRange(100);
                    int health = BeyonderUtil.getPercentHealthInt(this);
                    int targetHealth = BeyonderUtil.getPercentHealthInt(target);
                    if (random <= 8 && health < targetHealth && !SimpleAbilityItem.isOnCooldown(this, ItemInit.SPATIAL_CAGE.get())) {
                        this.playAnimation(HunterAnimation.CAGE);
                    } else if (random <= 18 && target.distanceTo(this) < 30) {
                        this.playAnimation(HunterAnimation.SPEAR_STAB);
                    } else if (random <= 28 && target.distanceTo(this) < 22 && !SimpleAbilityItem.isOnCooldown(this, ItemInit.INVISIBLEHAND.get())) {
                        this.playAnimation(HunterAnimation.EXTEND_HAND);
                    } else if (random <= 40 && target.distanceTo(this) > 15) {
                        this.playAnimation(HunterAnimation.CROSSBOW);
                    } else if (random <= 55) {
                        this.playAnimation(HunterAnimation.SLASH);
                    } else if (random <= 62) {
                        this.playAnimation(HunterAnimation.STAFF_SLAM);
                    } else if (random <= 70) {
                        this.playAnimation(HunterAnimation.AXE);
                    } else if (random <= 88 && amountOfCopiedAbilities > 0) {
                        this.playAnimation(HunterAnimation.SCRIBE);
                    } else {
                        this.playAnimation(HunterAnimation.CHARGE);
                    }
                }
                double distance = this.getTarget().distanceTo(this);
                if (distance <= 16.0D && !isPlayingAnimation()) {
                    this.getNavigation().moveTo(this.getTarget(), 1.4D);
                }
            }

            if (this.tickCount % 300 == 0) {
                useAbilityAsMob(this, ItemInit.TRICKESCAPETRICK.get());
            }
            if (this.tickCount % 60 == 0) {
                if (BeyonderUtil.getSpirituality(this) < BeyonderUtil.getMaxSpirituality(this) / 3) {
                    boolean blinkState = this.getPersistentData().getBoolean("doorBlinkState");
                    boolean blinkAfterimage = this.getPersistentData().getBoolean("travelerAfterimage");
                    boolean symblolization = this.getPersistentData().getBoolean("planeswalkerSymbolization");
                    if (blinkState) {
                        BeyonderUtil.useAbilityAsMob(this, ItemInit.BLINK_STATE.get());
                    }
                    if (blinkAfterimage) {
                        BeyonderUtil.useAbilityAsMob(this, ItemInit.BLINKAFTERIMAGE.get());
                    }
                    if (symblolization) {
                        BeyonderUtil.useAbilityAsMob(this, ItemInit.SYMBOLIZATION.get());
                    }
                }
            }
            if (!isPlayingAnimation()) {
                updateMovementAnimation();
            }
        }
    }

    @Override
    public @Nullable LOTMob getBreedOffspring(ServerLevel serverLevel, LOTMob mate) {
        return null;
    }

    private void updateMovementAnimation() {
        if (this.getDeltaMovement().horizontalDistanceSqr() > 0.0001) {
            playAnimation(HunterAnimation.WALK);
        } else {
            playAnimation(HunterAnimation.IDLE);
        }
    }

    @Override
    public int getIdealDistanceFromTarget() {
        if (this.getCurrentAnimation() == HunterAnimation.SLASH) {
            return 5;
        }
        if (this.getMaxLife() != 0) {
            return 5;
        }
        return 30;
    }

    public int getAttackCooldown() {
        return this.entityData.get(ATTACK_COOLDOWN);
    }

    public void setAttackCooldown(int cooldown) {
        this.entityData.set(ATTACK_COOLDOWN, cooldown);
    }

    public int getUseCopiedAbilityTimer() {
        return this.entityData.get(USE_COPIED_ABILITY_TIMER);
    }

    public void setUseCopiedAbilityTimer(int timer) {
        this.entityData.set(USE_COPIED_ABILITY_TIMER, timer);
    }

    public enum FacingDirection {
        NORTH,
        NORTHEAST,
        EAST,
        SOUTHEAST,
        SOUTH,
        SOUTHWEST,
        WEST,
        NORTHWEST
    }

    public FacingDirection getFacingDirection() {
        float yaw = this.getYRot() % 360;
        if (yaw < 0) {
            yaw += 360;
        }

        if (yaw >= 337.5 || yaw < 22.5) {
            return FacingDirection.SOUTH;
        } else if (yaw >= 22.5 && yaw < 67.5) {
            return FacingDirection.SOUTHWEST;
        } else if (yaw >= 67.5 && yaw < 112.5) {
            return FacingDirection.WEST;
        } else if (yaw >= 112.5 && yaw < 157.5) {
            return FacingDirection.NORTHWEST;
        } else if (yaw >= 157.5 && yaw < 202.5) {
            return FacingDirection.NORTH;
        } else if (yaw >= 202.5 && yaw < 247.5) {
            return FacingDirection.NORTHEAST;
        } else if (yaw >= 247.5 && yaw < 292.5) {
            return FacingDirection.EAST;
        } else { // yaw >= 292.5 && yaw < 337.5
            return FacingDirection.SOUTHEAST;
        }
    }

    public boolean isFacing(FacingDirection direction) {
        return getFacingDirection() == direction;
    }

    @Override
    public double getMeleeAttackRangeSqr(LivingEntity pEntity) {
        return 9.0D;
    }

    @Override
    protected void dropCustomDeathLoot(@NotNull DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        //this.spawnAtLocation(ItemInit.ASMANN_BRAIN.get());
    }

    @Override
    public SpawnGroupData finalizeSpawn(@NotNull ServerLevelAccessor level, @NotNull DifficultyInstance difficulty, @NotNull MobSpawnType spawnType, @Nullable SpawnGroupData spawnData, @Nullable CompoundTag dataTag) {
        super.finalizeSpawn(level, difficulty, spawnType, spawnData, dataTag);
        return super.finalizeSpawn(level, difficulty, spawnType, spawnData, dataTag);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putInt("AttackCooldown", this.getAttackCooldown());
        compound.putInt("UseCopiedAbilityTimer", this.getUseCopiedAbilityTimer());
        compound.putInt("CurrentAnimation", getCurrentAnimation().ordinal());
        compound.putInt("AnimationTick", getAnimationTick());
        compound.putBoolean("IsPlayingAnimation", isPlayingAnimation());
        compound.putInt("MaxLife", this.getMaxLife());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        this.setAttackCooldown(compound.getInt("AttackCooldown"));
        this.setUseCopiedAbilityTimer(compound.getInt("UseCopiedAbilityTimer"));
        this.entityData.set(CURRENT_ANIMATION, compound.getInt("CurrentAnimation"));
        this.entityData.set(ANIMATION_TICK, compound.getInt("AnimationTick"));
        this.entityData.set(IS_PLAYING_ANIMATION, compound.getBoolean("IsPlayingAnimation"));
        this.setMaxLife(compound.getInt("MaxLife"));
    }

    private <T extends GeoAnimatable> PlayState predicate(AnimationState<T> animationState) {
        HunterAnimation current = getCurrentAnimation();
        return switch (current) {
            case WALK -> {
                animationState.getController().setAnimationSpeed(1.0f);
                animationState.getController().setAnimation(
                        RawAnimation.begin().then("animation.interdimensional.walk", Animation.LoopType.LOOP)
                );
                yield PlayState.CONTINUE;
            }
            case CAGE -> {
                animationState.getController().setAnimationSpeed(1.0f);
                animationState.getController().setAnimation(
                        RawAnimation.begin().then("animation.interdimensional.cage", Animation.LoopType.PLAY_ONCE)
                );
                yield PlayState.CONTINUE;
            }
            case STAFF_SLAM -> {
                animationState.getController().setAnimationSpeed(1.0f);
                animationState.getController().setAnimation(
                        RawAnimation.begin().then("animation.interdimensional.staffslam", Animation.LoopType.PLAY_ONCE)
                );
                yield PlayState.CONTINUE;
            }
            case SPEAR_STAB -> {
                animationState.getController().setAnimationSpeed(1.0f);
                animationState.getController().setAnimation(
                        RawAnimation.begin().then("animation.interdimensional.spearstab", Animation.LoopType.PLAY_ONCE)
                );
                yield PlayState.CONTINUE;
            }
            case SCRIBE -> {
                animationState.getController().setAnimationSpeed(1.0f);
                animationState.getController().setAnimation(
                        RawAnimation.begin().then("animation.interdimensional.scribe", Animation.LoopType.PLAY_ONCE)
                );
                yield PlayState.CONTINUE;
            }
            case EXTEND_HAND -> {
                animationState.getController().setAnimationSpeed(0.33f);
                animationState.getController().setAnimation(
                        RawAnimation.begin().then("animation.interdimensional.extendhand", Animation.LoopType.PLAY_ONCE)
                );
                yield PlayState.CONTINUE;
            }
            case AXE -> {
                animationState.getController().setAnimationSpeed(1.0f);
                animationState.getController().setAnimation(
                        RawAnimation.begin().then("animation.interdimensional.axe", Animation.LoopType.PLAY_ONCE)
                );
                yield PlayState.CONTINUE;
            }
            case CROSSBOW -> {
                animationState.getController().setAnimationSpeed(1.0f);
                animationState.getController().setAnimation(
                        RawAnimation.begin().then("animation.interdimensional.crossbow", Animation.LoopType.PLAY_ONCE)
                );
                yield PlayState.CONTINUE;
            }
            case SLASH -> {
                animationState.getController().setAnimationSpeed(1.0f);
                animationState.getController().setAnimation(
                        RawAnimation.begin().then("animation.interdimensional.slash", Animation.LoopType.PLAY_ONCE)
                );
                yield PlayState.CONTINUE;
            }
            case CHARGE -> {
                animationState.getController().setAnimationSpeed(1.0f);
                animationState.getController().setAnimation(
                        RawAnimation.begin().then("animation.interdimensional.charge", Animation.LoopType.PLAY_ONCE)
                );
                yield PlayState.CONTINUE;
            }
            default -> {
                animationState.getController().setAnimationSpeed(1.0f);
                animationState.getController().setAnimation(
                        RawAnimation.begin().then("animation.interdimensional.idle", Animation.LoopType.LOOP)
                );
                yield PlayState.CONTINUE;
            }
        };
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
        return Animal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 1200)
                .add(Attributes.ATTACK_DAMAGE, 40.0f)
                .add(Attributes.FOLLOW_RANGE, 500.0f)
                .add(Attributes.ARMOR, 15.0f)
                .add(Attributes.ARMOR_TOUGHNESS, 10.0f)
                .add(Attributes.ATTACK_SPEED, 5.0f)
                .add(Attributes.MOVEMENT_SPEED, 0.12f).build();
    }

    private void useCopiedAbility() {
        CompoundTag copiedAbilities = this.getPersistentData().getCompound("copiedAbilities");
        List<String> validKeys = new ArrayList<>();

        for (String key : copiedAbilities.getAllKeys()) {
            int count = copiedAbilities.getInt(key);
            if (count <= 0) continue;

            ResourceLocation rl = new ResourceLocation(LOTM.MOD_ID, key);
            Item item = ForgeRegistries.ITEMS.getValue(rl);
            if (item instanceof SimpleAbilityItem && !SimpleAbilityItem.isOnCooldown(this, item)) {
                validKeys.add(key);
            }
        }

        if (!validKeys.isEmpty()) {
            String chosenKey = validKeys.get((int) BeyonderUtil.getPositiveRandomInRange(validKeys.size()));
            ResourceLocation rl = new ResourceLocation(LOTM.MOD_ID, chosenKey);
            Item item = ForgeRegistries.ITEMS.getValue(rl);

            if (item instanceof SimpleAbilityItem chosenAbility) {
                useAbilityAsMob(this, chosenAbility);
                int currentCount = copiedAbilities.getInt(chosenKey);
                copiedAbilities.putInt(chosenKey, currentCount - 1);
            }
        }
    }

    public void handleAnimationLogic() {
        HunterAnimation currentAnimation = this.getCurrentAnimation();
        int ticksLeft = this.getAnimationTicksRemaining();
        boolean isClone = this.getMaxLife() != 0;
        if (currentAnimation == HunterAnimation.CAGE && ticksLeft == 14) {
            BeyonderUtil.useAbilityAsMob(this, ItemInit.SPATIAL_CAGE.get());
        }
        if (currentAnimation == HunterAnimation.CHARGE && ticksLeft == 1 && !isClone) {
            boolean cooldownBlinkState = SimpleAbilityItem.isOnCooldown(this, ItemInit.BLINK_STATE.get());
            boolean cooldownBlinkAfterimage = SimpleAbilityItem.isOnCooldown(this, ItemInit.BLINKAFTERIMAGE.get());
            boolean cooldownSymbolization = SimpleAbilityItem.isOnCooldown(this, ItemInit.SYMBOLIZATION.get());
            boolean blinkState = this.getPersistentData().getBoolean("doorBlinkState");
            boolean blinkAfterimage = this.getPersistentData().getBoolean("travelerAfterimage");
            boolean symbolization = this.getPersistentData().getBoolean("planeswalkerSymbolization");

            int random = (int) BeyonderUtil.getPositiveRandomInRange(100);
            if (random <= 40 && !symbolization && !cooldownSymbolization) {
                BeyonderUtil.useAbilityAsMob(this, ItemInit.SYMBOLIZATION.get());
            } else if (random <= 75 && !blinkState && !cooldownBlinkState) {
                BeyonderUtil.useAbilityAsMob(this, ItemInit.BLINK_STATE.get());
            } else if (random <= 100 && !blinkAfterimage && !cooldownBlinkAfterimage) {
                BeyonderUtil.useAbilityAsMob(this, ItemInit.BLINKAFTERIMAGE.get());
            } else {
                this.setHealth(this.getHealth() + 150);
            }
        }
        if (currentAnimation == HunterAnimation.SPEAR_STAB) {
            if (ticksLeft >= 20) {
                BeyonderUtil.sendAlwaysVisibleParticle(ParticleTypes.EXPLOSION, this.getX() + BeyonderUtil.getRandomInRange(5), this.getY() + BeyonderUtil.getRandomInRange(5), this.getZ() + BeyonderUtil.getRandomInRange(5));
                this.level().playSound(this, this.getOnPos(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 4, BeyonderUtil.getRandomInRange(2));
            }
            if (ticksLeft == 15) {
                BeyonderUtil.sendAlwaysVisibleParticle(ParticleTypes.EXPLOSION, this.getX(), this.getY(), this.getZ());
                this.level().playSound(this, this.getOnPos(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 4, -3);
            }
            if (ticksLeft <= 15 && ticksLeft >= 10) {
                Vec3 looKVec = this.getLookAngle().scale(48);
                BlockPos pos = new BlockPos((int) (this.getX() + looKVec.x()), (int) (this.getY() + looKVec.y()), (int) (this.getZ() + looKVec.z()));
                for (int i = 0; i <= 25; i++) {
                    int randomX = (int) BeyonderUtil.getRandomInRange(25);
                    int randomY = (int) BeyonderUtil.getRandomInRange(25);
                    int randomZ = (int) BeyonderUtil.getRandomInRange(25);
                    BlockPos newPos = new BlockPos(pos.getX() + randomX, pos.getY() + randomY, pos.getZ() + randomZ);
                    BeyonderUtil.sendAlwaysVisibleParticle(ParticleTypes.EXPLOSION, newPos.getX(), newPos.getY(), newPos.getZ());
                }
                BeyonderUtil.destroyBlocksInSphereNotHittingOwner(this, pos, 40, 150);
            }
        }
        if (currentAnimation == HunterAnimation.SCRIBE) {
            if (ticksLeft == 5) {
                this.useCopiedAbility();
            }
        }
        if (currentAnimation == HunterAnimation.EXTEND_HAND) {
            if (ticksLeft == 120) {
                BeyonderUtil.useAbilityAsMob(this, ItemInit.INVISIBLEHAND.get());
            }
            if (ticksLeft == 1) {
                if (Math.random() > 0.5) {
                    this.forcePlayAnimation(HunterAnimation.SPEAR_STAB);
                } else {
                    this.forcePlayAnimation(HunterAnimation.AXE);
                }
            }
        }
        if (currentAnimation == HunterAnimation.STAFF_SLAM && !isClone) {
            double random = Math.random();
            if (ticksLeft == 10) {
                if (this.getTarget() != null && this.distanceTo(this.getTarget()) <= 40 && random <= 0.25) {
                    BeyonderUtil.useAbilityAsMob(this, ItemInit.EXILE.get());
                } else {
                    InterdimensionalHunterEntity interdimensionalHunterEntity = new InterdimensionalHunterEntity(EntityInit.INTERDIMENSIONAL_HUNTER.get(), this.level());
                    if (this.getTarget() != null) {
                        interdimensionalHunterEntity.setTarget(this.getTarget());
                    }
                    interdimensionalHunterEntity.teleportTo(this.getX(), this.getY() + 20, this.getZ());
                    for (EquipmentSlot slot : EquipmentSlot.values()) {
                        interdimensionalHunterEntity.setItemSlot(slot, this.getItemBySlot(slot).copy());
                    }
                    CompoundTag playerData = this.getPersistentData();
                    CompoundTag filteredData = new CompoundTag();

                    for (String key : playerData.getAllKeys()) {
                        if (!key.equals("MaxLife")) {
                            if (playerData.get(key) != null) {
                                filteredData.put(key, playerData.get(key).copy());
                            }
                        }
                    }

                    CompoundTag cloneData = interdimensionalHunterEntity.getPersistentData();
                    cloneData.merge(filteredData);
                    for (Attribute attribute : ForgeRegistries.ATTRIBUTES.getValues()) {
                        AttributeInstance playerAttribute = this.getAttribute(attribute);
                        AttributeInstance cloneAttribute = interdimensionalHunterEntity.getAttribute(attribute);
                        if (playerAttribute != null && cloneAttribute != null) {
                            cloneAttribute.setBaseValue(playerAttribute.getBaseValue());
                            for (AttributeModifier modifier : playerAttribute.getModifiers()) {
                                if (!cloneAttribute.hasModifier(modifier)) {
                                    cloneAttribute.addPermanentModifier(modifier);
                                }
                            }
                        }
                    }
                    BeyonderUtil.setScale(interdimensionalHunterEntity, BeyonderUtil.getScale(this));
                    interdimensionalHunterEntity.getAttribute(Attributes.MAX_HEALTH).setBaseValue(this.getMaxHealth());
                    interdimensionalHunterEntity.setHealth(this.getHealth());
                    for (MobEffectInstance effect : this.getActiveEffects()) {
                        interdimensionalHunterEntity.addEffect(new MobEffectInstance(effect));
                    }

                    Set<String> playerTags = this.getTags();
                    for (String tag : playerTags) {
                        interdimensionalHunterEntity.addTag(tag);
                    }
                    if (BeyonderUtil.canFly(this)) {
                        BeyonderUtil.startFlying(interdimensionalHunterEntity, 0.12f * BeyonderUtil.getDamage(this, ItemInit.TELEPORTATION.get()), 5000);
                    }
                    interdimensionalHunterEntity.setMaxLife(400);
                    this.level().addFreshEntity(interdimensionalHunterEntity);
                }
            }
        }
        if (currentAnimation == HunterAnimation.CROSSBOW) {
            if (ticksLeft == 9) {
                SpaceRiftEntity rift = new SpaceRiftEntity(EntityInit.SPACE_RIFT_ENTITY.get(), this.level());
                rift.setOwner(this);
                Vec3 lookVec = this.getLookAngle().scale(4);
                rift.teleportTo(this.getX() + lookVec.x(), this.getY() + 5 + lookVec.y(), this.getZ() + lookVec.z());
                if (this.getMaxLife() == 0) {
                    BeyonderUtil.setScale(rift, 3.5f);
                } else {
                    BeyonderUtil.setScale(rift, 2.5f);
                }
                rift.setDeltaMovement(lookVec.scale(0.5));
                rift.hurtMarked = true;
                rift.setMaxLife((int) BeyonderUtil.getDamage(this, ItemInit.SPATIAL_TEARING.get()) / 4);
                this.level().addFreshEntity(rift);
            }
        }
        if (currentAnimation == HunterAnimation.AXE) {
            if (ticksLeft == 13) {
                executeAxeAttack();
            }
        }
        if (currentAnimation == HunterAnimation.SLASH) {
            if (getAnimationTick() == 1) {
                if (this.getTarget() != null) {
                    this.teleportTo(this.getTarget().getX(), this.getTarget().getY(), this.getTarget().getZ());
                }
            }
            if (ticksLeft == 12) {
                FacingDirection direction = getFacingDirection();
                double xDir = 0, zDir = 0;
                switch (direction) {
                    case NORTH -> {
                        xDir = 0.0;
                        zDir = -1.0;
                    }
                    case NORTHEAST -> {
                        xDir = 0.707;
                        zDir = -0.707;
                    }
                    case EAST -> {
                        xDir = 1.0;
                        zDir = 0.0;
                    }
                    case SOUTHEAST -> {
                        xDir = 0.707;
                        zDir = 0.707;
                    }
                    case SOUTH -> {
                        xDir = 0.0;
                        zDir = 1.0;
                    }
                    case SOUTHWEST -> {
                        xDir = -0.707;
                        zDir = 0.707;
                    }
                    case WEST -> {
                        xDir = -1.0;
                        zDir = 0.0;
                    }
                    case NORTHWEST -> {
                        xDir = -0.707;
                        zDir = -0.707;
                    }
                }
                double perpX = -zDir;
                double perpZ = xDir;
                if (this.level() instanceof ServerLevel serverLevel) {
                    int startOffset = 5;
                    for (int length = startOffset; length < 300 + startOffset; length++) {
                        for (int width = -50; width < 50; width++) {
                            double x = this.getX() + (xDir * length) + (perpX * width);
                            double z = this.getZ() + (zDir * length) + (perpZ * width);
                            for (int height = 0; height <= 1; height++) {
                                double y = this.getY() + height;
                                serverLevel.sendParticles(ParticleInit.BIG_BLACK_CURTAIN.get(), x, y, z, 4, 0.0, 0.0, 0.0, 0.0);
                            }
                            if (length % 5 == 0 && width % 5 == 0) {
                                AABB aabb = new AABB(this.getX() + 80, this.getY() + 8, this.getZ() + 80, this.getX() - 80, this.getY() - 8, this.getZ() - 80);

                                List<LivingEntity> nearbyEntities = this.level().getEntitiesOfClass(LivingEntity.class, aabb);
                                for (LivingEntity entity : nearbyEntities) {
                                    if (!(entity instanceof InterdimensionalHunterEntity) && BeyonderUtil.isLookingAt(this, entity, 120)) {
                                        entity.hurt(BeyonderUtil.genericSource(this, entity), 100.0f);
                                        serverLevel.sendParticles(ParticleTypes.SWEEP_ATTACK, entity.getX(), entity.getY() + entity.getBbHeight() / 2, entity.getZ(), 5, 0.3, 0.3, 0.3, 0.0);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private void executeAxeAttack() {
        FacingDirection direction = getFacingDirection();
        double slashLength = 120.0;
        int particleCount = 300;
        double slashWidth = 20.0;
        float damage = 70.0f;

        switch (direction) {
            case NORTH -> createAxeSlash(0.0, 1.0, -1.0, 0.3, slashLength, particleCount, slashWidth, damage);
            case NORTHEAST -> createAxeSlash(0.5, 1.0, -0.5, 0.3, slashLength, particleCount, slashWidth, damage);
            case EAST -> createAxeSlash(1.0, 1.0, 0.0, 0.3, slashLength, particleCount, slashWidth, damage);
            case SOUTHEAST -> createAxeSlash(0.5, 1.0, 0.5, 0.3, slashLength, particleCount, slashWidth, damage);
            case SOUTH -> createAxeSlash(0.0, 1.0, 1.0, 0.3, slashLength, particleCount, slashWidth, damage);
            case SOUTHWEST -> createAxeSlash(-0.5, 1.0, 0.5, 0.3, slashLength, particleCount, slashWidth, damage);
            case WEST -> createAxeSlash(-1.0, 1.0, 0.0, 0.3, slashLength, particleCount, slashWidth, damage);
            case NORTHWEST -> createAxeSlash(-0.5, 1.0, -0.5, 0.3, slashLength, particleCount, slashWidth, damage);
        }
    }

    private void createAxeSlash(double xDir, double yDir, double zDir, double diagonalOffset, double length, int particleCount, double width, float damage) {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        double magnitude = Math.sqrt(xDir * xDir + zDir * zDir);
        if (magnitude > 0) {
            xDir /= magnitude;
            zDir /= magnitude;
        }
        double startX = this.getX() + xDir * 5.0;
        double startY = this.getY();
        double startZ = this.getZ() + zDir * 5.0;
        List<LivingEntity> hitEntities = new ArrayList<>();
        for (int i = 0; i < particleCount; i++) {
            double progress = (double) i / particleCount;
            double y = startY + (length * progress);
            double x = startX + (xDir * diagonalOffset * length * progress);
            double z = startZ + (zDir * diagonalOffset * length * progress);
            for (int w = 0; w < 5; w++) {
                double widthProgress = (w - 2) * (width / 5.0);
                double perpX = -zDir * widthProgress;
                double perpZ = xDir * widthProgress;
                double finalX = x + perpX;
                double finalZ = z + perpZ;
                serverLevel.sendParticles(ParticleInit.BIG_BLACK_CURTAIN.get(), finalX, y, finalZ, 1, 0.0, 0.0, 0.0, 0.0);
                serverLevel.sendParticles(ParticleInit.BIG_BLACK_CURTAIN.get(), finalX, y, finalZ, 2, 0.1, 0.1, 0.1, 0.0);
            }

            if (i % 10 == 0) {
                Vec3 center = new Vec3(x, y, z);
                List<LivingEntity> nearbyEntities = this.level().getEntitiesOfClass(LivingEntity.class, new AABB(x - width, y - 1.0, z - width, x + width, y + 1.0, z + width), entity -> entity != this && entity.isAlive() && !hitEntities.contains(entity));
                hitEntities.addAll(nearbyEntities);
            }
        }
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 2.0f, 0.5f);
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WITHER_SHOOT, SoundSource.HOSTILE, 1.5f, 0.8f);
        for (LivingEntity target : hitEntities) {
            target.hurt(BeyonderUtil.genericSource(this, target), damage);
            Sealing.sealAbilities(this, target);
            if (this.level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.SMOKE, target.getX(), target.getY() + target.getBbHeight() / 2, target.getZ(), 20, 0.3, 0.5, 0.3, 0.05);
            }
        }
    }

    public static boolean checkHunterSpawnRules(EntityType<? extends InterdimensionalHunterEntity> entityType, ServerLevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        if (Math.random() > 0.05) {
            return false;
        }
        return level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir();
    }

    @Override
    public void setTarget(@Nullable LivingEntity pTarget) {
        if (pTarget instanceof InterdimensionalHunterEntity interdimensionalHunterEntity && (interdimensionalHunterEntity.getMaxLife() != 0 || this.getMaxLife() != 0)) {
            return;
        }
        super.setTarget(pTarget);
    }

    private static class TargetStrongestEntityGoal extends net.minecraft.world.entity.ai.goal.Goal {
        private final InterdimensionalHunterEntity hunter;
        private static final int SCAN_INTERVAL = 2400; // 2 minutes in ticks (120 seconds * 20 ticks)
        private int nextScanTick = SCAN_INTERVAL;

        public TargetStrongestEntityGoal(InterdimensionalHunterEntity hunter) {
            this.hunter = hunter;
        }

        @Override
        public boolean canUse() {
            return hunter.tickCount >= nextScanTick;
        }

        @Override
        public void start() {
            nextScanTick = hunter.tickCount + SCAN_INTERVAL;
            scanForStrongestEntity();
        }

        private void scanForStrongestEntity() {
            AABB searchBox = new AABB(
                    hunter.getX() - 50, hunter.getY() - 50, hunter.getZ() - 50,
                    hunter.getX() + 50, hunter.getY() + 50, hunter.getZ() + 50
            );

            List<LivingEntity> nearbyEntities = hunter.level().getEntitiesOfClass(
                    LivingEntity.class,
                    searchBox,
                    entity -> entity != hunter && entity.isAlive()
            );

            LivingEntity strongestEntity = null;
            int lowestSequence = 9;

            for (LivingEntity entity : nearbyEntities) {
                int sequence = BeyonderUtil.getSequence(entity);

                // Default 10 and -1 to 9
                if (sequence == 10 || sequence == -1) {
                    sequence = 9;
                }

                if (sequence < lowestSequence) {
                    lowestSequence = sequence;
                    strongestEntity = entity;
                }
            }

            if (strongestEntity != null) {
                hunter.setTarget(strongestEntity);
                drawParticleLineToTarget(strongestEntity);
            }
        }

        private void drawParticleLineToTarget(LivingEntity target) {
            if (!(hunter.level() instanceof ServerLevel serverLevel)) {
                return;
            }

            Vec3 start = new Vec3(hunter.getX(), hunter.getY() + hunter.getBbHeight() / 2, hunter.getZ());
            Vec3 end = new Vec3(target.getX(), target.getY() + target.getBbHeight() / 2, target.getZ());
            Vec3 direction = end.subtract(start);
            double distance = direction.length();
            Vec3 step = direction.normalize().scale(0.5);

            int particleCount = (int) (distance / 0.5);
            Vector3f redColor = new Vector3f(1.0f, 0.0f, 0.0f);

            for (int i = 0; i < particleCount; i++) {
                Vec3 particlePos = start.add(step.scale(i));
                serverLevel.sendParticles(
                        new DustParticleOptions(redColor, 1.0f),
                        particlePos.x, particlePos.y, particlePos.z,
                        1, 0.0, 0.0, 0.0, 0.0
                );
            }
        }
    }
}