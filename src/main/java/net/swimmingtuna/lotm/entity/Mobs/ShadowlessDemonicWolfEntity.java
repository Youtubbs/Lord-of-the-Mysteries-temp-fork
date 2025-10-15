package net.swimmingtuna.lotm.entity.Mobs;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.swimmingtuna.lotm.entity.EntityGoals.DemonicWolfHowlGoal;
import net.swimmingtuna.lotm.init.EntityInit;
import net.swimmingtuna.lotm.init.ItemInit;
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

public class ShadowlessDemonicWolfEntity extends LOTMob implements GeoEntity {

    private AnimatableInstanceCache cache = new SingletonAnimatableInstanceCache(this);
    private boolean isHowling = false;
    private boolean isLunging = false;

    public ShadowlessDemonicWolfEntity(EntityType<ShadowlessDemonicWolfEntity> pEntityType, Level pLevel) {
        super(pEntityType, pLevel);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource damageSource) {
        return super.isInvulnerableTo(damageSource);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean result = super.doHurtTarget(target);
        if (result && target instanceof LivingEntity livingEntity) {
            BeyonderUtil.applyParalysis(livingEntity, 10);
            playLungeAnimation();
        }
        return result;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0D, true));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(2, new RandomLookAroundGoal(this));
        this.goalSelector.addGoal(1, new DemonicWolfHowlGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Silverfish.class, false));
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide()) {

        }
        super.tick();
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
    public void addAdditionalSaveData(@NotNull CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putBoolean("IsHowling", this.isHowling);
        compound.putBoolean("IsLunging", this.isLunging);
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        this.isHowling = compound.getBoolean("IsHowling");
        this.isLunging = compound.getBoolean("IsLunging");
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<>(this, "controller", 0, this::predicate));
    }

    private <T extends GeoAnimatable> PlayState predicate(AnimationState<T> animationState) {
        // Check for special animations first
        if (isHowling) {
            animationState.getController().setAnimation(RawAnimation.begin().then("animation.demonwolf.howl", Animation.LoopType.PLAY_ONCE));
            return PlayState.CONTINUE;
        }

        if (isLunging) {
            animationState.getController().setAnimation(RawAnimation.begin().then("animation.demonwolf.lunge", Animation.LoopType.PLAY_ONCE));
            return PlayState.CONTINUE;
        }

        // Movement-based animations
        if (animationState.isMoving()) {
            if (this.isSprinting()) {
                animationState.getController().setAnimation(RawAnimation.begin().then("animation.demonwolf.sprint", Animation.LoopType.LOOP));
            } else {
                animationState.getController().setAnimation(RawAnimation.begin().then("animation.demonwolf.walk", Animation.LoopType.LOOP));
            }
            return PlayState.CONTINUE;
        }

        // Default idle animation
        animationState.getController().setAnimation(RawAnimation.begin().then("animation.demonwolf.idle", Animation.LoopType.LOOP));
        return PlayState.CONTINUE;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    public static AttributeSupplier setAttributes() {
        return Animal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 240)
                .add(Attributes.ATTACK_DAMAGE, 12.0f)
                .add(Attributes.ATTACK_SPEED, 5.0f)
                .add(Attributes.MOVEMENT_SPEED, 2.0f).build();
    }

    public void triggerAnimation(String animationName, Animation.LoopType loopType) {
        if (this.level().isClientSide()) {
            AnimationController<?> controller = this.getAnimatableInstanceCache().getManagerForId(this.getId()).getAnimationControllers().get("controller");
            if (controller != null) {
                controller.forceAnimationReset();
                controller.setAnimation(RawAnimation.begin().then(animationName, loopType));
            }
        }
    }

    public void playHowlAnimation() {
        this.isHowling = true;
        triggerAnimation("animation.demonwolf.howl", Animation.LoopType.PLAY_ONCE);
        this.level().getServer().tell(new net.minecraft.server.TickTask(this.level().getServer().getTickCount() + 60, () -> {
            this.isHowling = false;
        }));
    }

    public void playIdleAnimation() {
        this.isHowling = false;
        this.isLunging = false;
        triggerAnimation("animation.demonwolf.idle", Animation.LoopType.LOOP);
    }

    public void playLungeAnimation() {
        this.isLunging = true;
        triggerAnimation("animation.demonwolf.lunge", Animation.LoopType.PLAY_ONCE);
        // Reset flag after animation duration
        this.level().getServer().tell(new net.minecraft.server.TickTask(this.level().getServer().getTickCount() + 20, () -> {
            this.isLunging = false;
        }));
    }

    public void playSprintAnimation() {
        triggerAnimation("animation.demonwolf.sprint", Animation.LoopType.LOOP);
    }

    public void playWalkAnimation() {
        triggerAnimation("animation.demonwolf.walk", Animation.LoopType.LOOP);
    }

    public boolean isHowling() {
        return isHowling;
    }

    public boolean isLunging() {
        return isLunging;
    }
}