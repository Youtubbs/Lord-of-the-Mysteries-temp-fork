package net.swimmingtuna.lotm.entity.Mobs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.beyonder.api.BeyonderClass;
import net.swimmingtuna.lotm.entity.Movement.MMEntityMoveHelper;
import net.swimmingtuna.lotm.entity.Movement.MMPathNavigateGround;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.init.EntityInit;
import net.swimmingtuna.lotm.init.ItemInit;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Apprentice.TrickFreezing;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Apprentice.TrickWind;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Monster.PsycheStorm;
import net.swimmingtuna.lotm.item.BeyonderAbilities.SimpleAbilityItem;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Spectator.Awe;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Spectator.Frenzy;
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

public class AsmannEntity extends LOTMob implements GeoEntity {

    private AnimatableInstanceCache cache = new SingletonAnimatableInstanceCache(this);

    private static final EntityDataAccessor<Integer> ATTACK_COOLDOWN = SynchedEntityData.defineId(AsmannEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SHOULD_BE_TRANSLUSCENT = SynchedEntityData.defineId(AsmannEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> ANIMATION_STATE = SynchedEntityData.defineId(AsmannEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TRICK_FREEZE_TIMER = SynchedEntityData.defineId(AsmannEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TRICK_BURN_TIMER = SynchedEntityData.defineId(AsmannEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TRICK_WIND_TIMER = SynchedEntityData.defineId(AsmannEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TRICK_FOG_TIMER = SynchedEntityData.defineId(AsmannEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FRENZY_TIMER = SynchedEntityData.defineId(AsmannEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PSYCHE_STORM_TIMER = SynchedEntityData.defineId(AsmannEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> AWE_TIMER = SynchedEntityData.defineId(AsmannEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> USE_COPIED_ABILITY_TIMER = SynchedEntityData.defineId(AsmannEntity.class, EntityDataSerializers.INT);

    // Animation states enum
    public enum AsmannAnimationState {
        IDLE(0),
        JUMP(1);

        private final int id;

        AsmannAnimationState(int id) {
            this.id = id;
        }

        public int getId() {
            return id;
        }

        public static AsmannAnimationState fromId(int id) {
            for (AsmannAnimationState state : values()) {
                if (state.id == id) {
                    return state;
                }
            }
            return IDLE;
        }
    }

    public AsmannEntity(EntityType<AsmannEntity> pEntityType, Level pLevel) {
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
        this.entityData.define(SHOULD_BE_TRANSLUSCENT, false);
        this.entityData.define(ANIMATION_STATE, AsmannAnimationState.IDLE.getId());
        this.entityData.define(TRICK_FREEZE_TIMER, 0);
        this.entityData.define(TRICK_BURN_TIMER, 0);
        this.entityData.define(TRICK_WIND_TIMER, 0);
        this.entityData.define(TRICK_FOG_TIMER, 0);
        this.entityData.define(FRENZY_TIMER, 0);
        this.entityData.define(PSYCHE_STORM_TIMER, 0);
        this.entityData.define(AWE_TIMER, 0);
        this.entityData.define(USE_COPIED_ABILITY_TIMER, 0);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource damageSource) {
        return super.isInvulnerableTo(damageSource);
    }

    @Override
    public int getMentalStrength() {
        return 105;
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
            BeyonderUtil.applyMentalDamage(this, livingEntity, 2);
        }
        return result;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
    }

    @Override
    public int getCurrentSequence() {
        return 6;
    }

    @Override
    protected void actuallyHurt(DamageSource pDamageSource, float pDamageAmount) {
        if (pDamageSource.getEntity() instanceof LivingEntity living && this.getTarget() != null && living != this) {
            this.setTarget(living);
        }
        super.actuallyHurt(pDamageSource, pDamageAmount);
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        this.setShouldBeTransluscent(target == null);
        if (target != null && target.distanceTo(this) < 10) {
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
            if (BeyonderUtil.inCombat(this)) {
                LivingEntity attacker = this.getLastAttacker();
                if (attacker != null && attacker.distanceTo(this) < 40 && attacker != this) {
                    this.setTarget(attacker);
                }
            }
            int attackCooldown = this.getAttackCooldown();
            int trickFreezeTimer = this.getTrickFreezeTimer();
            int trickBurnTimer = this.getTrickBurnTimer();
            int trickWindTimer = this.getTrickWindTimer();
            int trickFogTimer = this.getTrickFogTimer();
            int frenzyTimer = this.getFrenzyTimer();
            int psycheStormTimer = this.getPsycheStormTimer();
            int aweTimer = this.getAweTimer();
            int useCopiedAbilityTimer = this.getUseCopiedAbilityTimer();
            if (attackCooldown >= 1) {
                this.setAttackCooldown(attackCooldown - 1);
            }
            if (trickFreezeTimer >= 1) {
                this.setTrickFreezeTimer(trickFreezeTimer - 1);
            }
            if (trickBurnTimer >= 1) {
                this.setTrickBurnTimer(trickBurnTimer - 1);
            }
            if (trickWindTimer >= 1) {
                this.setTrickWindTimer(trickWindTimer - 1);
            }
            if (trickFogTimer >= 1) {
                this.setTrickFogTimer(trickFogTimer - 1);
            }
            if (frenzyTimer >= 1) {
                this.setFrenzyTimer(frenzyTimer - 1);
            }
            if (psycheStormTimer >= 1) {
                this.setPsycheStormTimer(psycheStormTimer - 1);
            }
            if (aweTimer >= 1) {
                this.setAweTimer(aweTimer - 1);
            }
            if (useCopiedAbilityTimer >= 1) {
                this.setUseCopiedAbilityTimer(useCopiedAbilityTimer - 1);
            }
            if (attackCooldown == 0 && this.getTarget() != null) {
                this.setAttackCooldown(80);
                int random = (int) BeyonderUtil.getPositiveRandomInRange(100);
                if (random < 10 && trickFreezeTimer == 0) {
                    this.setTrickFreezeTimer(40);
                } else if (random < 20 && trickBurnTimer == 0) {
                    this.setTrickBurnTimer(40);
                } else if (random < 33 && trickWindTimer == 0) {
                    this.setTrickWindTimer(40);
                } else if (random < 45 && trickFogTimer == 0) {
                    this.setTrickFogTimer(40);
                } else if (random < 60 && frenzyTimer == 0) {
                    this.setFrenzyTimer(40);
                } else if (random < 75 && psycheStormTimer == 0) {
                    this.setPsycheStormTimer(40);
                } else if (random < 90 && aweTimer == 0) {
                    this.setAweTimer(40);
                } else if (random < 100 && useCopiedAbilityTimer == 0) {
                    this.setUseCopiedAbilityTimer(40);
                }
            }
            if (trickFreezeTimer == 1) {
                if (Math.random() > 0.5 && this.getTarget() != null) {
                    BeyonderUtil.useSpirituality(this, 70);
                    TrickFreezing.freezeEntity(this, this.getTarget());
                    SimpleAbilityItem.addCooldown(this, ItemInit.TRICKFREEZING.get(), 300);
                } else {
                    BeyonderUtil.useSpirituality(this, 70);
                    TrickFreezing.freezeAura(this);
                    SimpleAbilityItem.addCooldown(this, ItemInit.TRICKFREEZING.get(), 300);
                }
            }
            if (trickBurnTimer == 1) {
                for (LivingEntity living : BeyonderUtil.getNonAlliesNearby(this, BeyonderUtil.getDamage(this, ItemInit.TRICKBURNING.get()))) {
                    if (living == this) {
                        continue;
                    }
                    living.setSecondsOnFire(5);
                    living.hurt(BeyonderUtil.lavaSource(this, living), 10);
                }
            }
            if (trickWindTimer == 1) {
                BeyonderUtil.useSpirituality(this, 40);
                if (this.getTarget() != null) {
                    if (BeyonderUtil.getPercentHealthInt(this) >= BeyonderUtil.getPercentHealthInt(this.getTarget())) {
                        TrickWind.pull(this);
                    } else {
                        TrickWind.push(this);
                    }
                } else {
                    TrickWind.pull(this);
                }
                SimpleAbilityItem.addCooldown(this, ItemInit.TRICKWIND.get(), 300);
            }
            if (trickFogTimer == 1) {
                BeyonderUtil.useAbilityAsMob(this, ItemInit.TRICKFOG.get());
            }
            if (frenzyTimer == 1) {
                BlockPos pos = this.getOnPos();
                if (this.getTarget() != null) {
                    pos = this.getTarget().getOnPos();
                }
                Frenzy.frenzy(this, this.level(), pos);
                BeyonderUtil.useSpirituality(this, 125);
                SimpleAbilityItem.addCooldown(this, ItemInit.FRENZY.get(), 240);
            }
            if (aweTimer == 1) {
                Awe.awe(this);
                BeyonderUtil.useSpirituality(this, 75);
                SimpleAbilityItem.addCooldown(this, ItemInit.AWE.get(), 300);
            }
            if (psycheStormTimer == 1) {
                BlockPos pos = this.getOnPos();
                if (this.getTarget() != null) {
                    pos = this.getTarget().getOnPos();
                }
                PsycheStorm.psycheStorm(this, this.level(), pos);
                BeyonderUtil.useSpirituality(this, 100);
                SimpleAbilityItem.addCooldown(this, ItemInit.PSYCHESTORM.get(), 300);
            }
            if (useCopiedAbilityTimer == 1) {
                useCopiedAbility();
            }


            if (this.getTarget() != null) {
                double distance = this.getTarget().distanceTo(this);
                if (distance <= 16.0D) {
                    this.getNavigation().moveTo(this.getTarget(), 1.4D);
                }
                if (this.tickCount % 60 == 0) {
                    for (LivingEntity living : BeyonderUtil.getNonAlliesNearby(this, 25)) {
                        if (Math.random() > 0.5) {
                            BeyonderUtil.applyMobEffect(living, MobEffects.CONFUSION, 40, 1, false, false);
                        } else {
                            BeyonderUtil.applyMobEffect(living, MobEffects.DARKNESS, 40, 1, false, false);
                        }
                    }
                }
            }
            if (this.tickCount % 20 == 0) {
                this.setShouldBeTransluscent(this.getTarget() == null);
            }
            if (this.tickCount % 300 == 0) {
                BeyonderUtil.useAbilityAsMob(this, ItemInit.TRICKESCAPETRICK.get());
            }
            updateMovementAnimation();
            if (BeyonderUtil.getPercentHealthInt(this) <= 20) {
                BeyonderUtil.setInvisible(this, true, 60);
            }
        }
    }

    private void updateMovementAnimation() {
        if (this.getDeltaMovement().horizontalDistanceSqr() > 0.0001) {
            setAnimationState(AsmannAnimationState.JUMP);
        } else {
            setAnimationState(AsmannAnimationState.IDLE);
        }
    }

    public AsmannAnimationState getCurrentAnimationState() {
        return AsmannAnimationState.fromId(this.entityData.get(ANIMATION_STATE));
    }

    public void setAnimationState(AsmannAnimationState state) {
        this.entityData.set(ANIMATION_STATE, state.getId());
    }

    // Getter and Setter methods for all EntityDataAccessors
    public int getAttackCooldown() {
        return this.entityData.get(ATTACK_COOLDOWN);
    }

    public void setAttackCooldown(int cooldown) {
        this.entityData.set(ATTACK_COOLDOWN, cooldown);
    }

    public boolean shouldBeTransluscent() {
        return this.entityData.get(SHOULD_BE_TRANSLUSCENT);
    }

    public void setShouldBeTransluscent(boolean shouldBeTransluscent) {
        this.entityData.set(SHOULD_BE_TRANSLUSCENT, shouldBeTransluscent);
    }

    public int getTrickFreezeTimer() {
        return this.entityData.get(TRICK_FREEZE_TIMER);
    }

    public void setTrickFreezeTimer(int timer) {
        this.entityData.set(TRICK_FREEZE_TIMER, timer);
    }

    public int getTrickBurnTimer() {
        return this.entityData.get(TRICK_BURN_TIMER);
    }

    public void setTrickBurnTimer(int timer) {
        this.entityData.set(TRICK_BURN_TIMER, timer);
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

    public int getFrenzyTimer() {
        return this.entityData.get(FRENZY_TIMER);
    }

    public void setFrenzyTimer(int timer) {
        this.entityData.set(FRENZY_TIMER, timer);
    }

    public int getPsycheStormTimer() {
        return this.entityData.get(PSYCHE_STORM_TIMER);
    }

    public void setPsycheStormTimer(int timer) {
        this.entityData.set(PSYCHE_STORM_TIMER, timer);
    }

    public int getAweTimer() {
        return this.entityData.get(AWE_TIMER);
    }

    public void setAweTimer(int timer) {
        this.entityData.set(AWE_TIMER, timer);
    }

    public int getUseCopiedAbilityTimer() {
        return this.entityData.get(USE_COPIED_ABILITY_TIMER);
    }

    public void setUseCopiedAbilityTimer(int timer) {
        this.entityData.set(USE_COPIED_ABILITY_TIMER, timer);
    }

    @Override
    public double getMeleeAttackRangeSqr(LivingEntity pEntity) {
        return 9.0D;
    }

    @Override
    protected void dropCustomDeathLoot(@NotNull DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        this.spawnAtLocation(ItemInit.ASMANN_BRAIN.get());
    }

    @Override
    public SpawnGroupData finalizeSpawn(@NotNull ServerLevelAccessor level, @NotNull DifficultyInstance difficulty, @NotNull MobSpawnType spawnType, @Nullable SpawnGroupData spawnData, @Nullable CompoundTag dataTag) {
        super.finalizeSpawn(level, difficulty, spawnType, spawnData, dataTag);
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, spawnType, spawnData, dataTag);
        return result;
    }

    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel serverLevel, AgeableMob ageableMob) {
        return new AsmannEntity(EntityInit.ASMANN.get(), serverLevel);
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putInt("AnimationState", getCurrentAnimationState().getId());
        compound.putBoolean("ShouldBeTransluscent", this.shouldBeTransluscent());
        compound.putInt("AttackCooldown", this.getAttackCooldown());
        compound.putInt("TrickFreezeTimer", this.getTrickFreezeTimer());
        compound.putInt("TrickBurnTimer", this.getTrickBurnTimer());
        compound.putInt("TrickWindTimer", this.getTrickWindTimer());
        compound.putInt("TrickFogTimer", this.getTrickFogTimer());
        compound.putInt("FrenzyTimer", this.getFrenzyTimer());
        compound.putInt("PsycheStormTimer", this.getPsycheStormTimer());
        compound.putInt("AweTimer", this.getAweTimer());
        compound.putInt("UseCopiedAbilityTimer", this.getUseCopiedAbilityTimer());
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        this.setShouldBeTransluscent(compound.getBoolean("ShouldBeTransluscent"));
        setAnimationState(AsmannAnimationState.fromId(compound.getInt("AnimationState")));
        this.setAttackCooldown(compound.getInt("AttackCooldown"));
        this.setTrickFreezeTimer(compound.getInt("TrickFreezeTimer"));
        this.setTrickBurnTimer(compound.getInt("TrickBurnTimer"));
        this.setTrickWindTimer(compound.getInt("TrickWindTimer"));
        this.setTrickFogTimer(compound.getInt("TrickFogTimer"));
        this.setFrenzyTimer(compound.getInt("FrenzyTimer"));
        this.setPsycheStormTimer(compound.getInt("PsycheStormTimer"));
        this.setAweTimer(compound.getInt("AweTimer"));
        this.setUseCopiedAbilityTimer(compound.getInt("UseCopiedAbilityTimer"));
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
                .add(Attributes.MAX_HEALTH, 350)
                .add(Attributes.ATTACK_DAMAGE, 8.0f)
                .add(Attributes.FOLLOW_RANGE, 50.0f)
                .add(Attributes.ARMOR, 2.0f)
                .add(Attributes.ARMOR_TOUGHNESS, 1.0f)
                .add(Attributes.ATTACK_SPEED, 3.0f)
                .add(Attributes.MOVEMENT_SPEED, 0.1f).build();
    }

    private <T extends GeoAnimatable> PlayState predicate(AnimationState<T> animationState) {
        if (getCurrentAnimationState() == AsmannAnimationState.JUMP) {
            animationState.getController().setAnimation(RawAnimation.begin().then("animation.asmann.jump", Animation.LoopType.LOOP));
            return PlayState.CONTINUE;
        }

        animationState.getController().setAnimation(RawAnimation.begin().then("animation.asmann.idle", Animation.LoopType.LOOP));
        return PlayState.CONTINUE;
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
                BeyonderUtil.useAbilityAsMob(this, chosenAbility);
                int currentCount = copiedAbilities.getInt(chosenKey);
                copiedAbilities.putInt(chosenKey, currentCount - 1);
            }
        }
    }

    public static boolean checkAsmannSpawnRules(EntityType<? extends AsmannEntity> entityType, ServerLevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        if (level.getLevel().dimension() != Level.OVERWORLD) {
            return false;
        }
        int blockLight = level.getBrightness(LightLayer.BLOCK, pos);
        if (blockLight > 7) {
            return false;
        }

        BlockState blockBelow = level.getBlockState(pos.below());
        if (!blockBelow.isValidSpawn(level, pos.below(), entityType)) {
            return false;
        }

        return level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir();
    }
}