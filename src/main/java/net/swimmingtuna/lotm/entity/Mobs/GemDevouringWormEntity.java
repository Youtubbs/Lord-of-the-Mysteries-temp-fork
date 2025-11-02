package net.swimmingtuna.lotm.entity.Mobs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.beyonder.api.BeyonderClass;
import net.swimmingtuna.lotm.entity.EntityGoals.DevourOreGoal;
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
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.core.object.PlayState;

import java.util.HashMap;
import java.util.Map;

public class GemDevouringWormEntity extends LOTMob implements GeoEntity {

    private AnimatableInstanceCache cache = new SingletonAnimatableInstanceCache(this);

    private Map<String, Integer> eatenOres = new HashMap<>();
    private int totalOresEaten = 0;

    public GemDevouringWormEntity(EntityType<? extends LOTMob> pEntityType, Level pLevel) {
        super(pEntityType, pLevel);
    }

    @Override
    public BeyonderClass getCurrentPathway() {
        return BeyonderClassInit.APPRENTICE.get();
    }

    @Override
    public int getCurrentSequence() {
        return 9;
    }

    @Override
    public boolean shouldUseAbilities() {
        return false;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource damageSource) {
        if (damageSource.is(DamageTypes.IN_WALL)) {
            return true;
        }
        if (this.getPersistentData().getInt("wormCancelFallDistance") >= 1 && damageSource.is(DamageTypes.FALL)) {
            return true;
        }
        return super.isInvulnerableTo(damageSource);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new DevourOreGoal(this));
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0D, true));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(2, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Silverfish.class, false));
    }

    @SuppressWarnings("deprecation")
    public void addEatenOre(Block oreBlock) {
        ResourceLocation oreId = BuiltInRegistries.BLOCK.getKey(oreBlock);
        String oreName = oreId.toString();
        eatenOres.put(oreName, eatenOres.getOrDefault(oreName, 0) + 1);
        totalOresEaten++;
    }

    @SuppressWarnings("deprecation")
    public int getEatenOreCount(Block oreBlock) {
        ResourceLocation oreId = BuiltInRegistries.BLOCK.getKey(oreBlock);
        return eatenOres.getOrDefault(oreId.toString(), 0);
    }

    public int getTotalOresEaten() {
        return totalOresEaten;
    }

    public Map<String, Integer> getEatenOres() {
        return new HashMap<>(eatenOres);
    }
    @SuppressWarnings("deprecation")
    public boolean hasEatenOre(Block oreBlock) {
        ResourceLocation oreId = BuiltInRegistries.BLOCK.getKey(oreBlock);
        return eatenOres.containsKey(oreId.toString()) && eatenOres.get(oreId.toString()) > 0;
    }

    public void onOreDevoured() {
        BeyonderUtil.setScale(this, BeyonderUtil.getScale(this) + 0.1f);
        this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(this.getAttribute(Attributes.MAX_HEALTH).getBaseValue() + 3.0);
        this.heal(5.0f);
        this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(this.getAttribute(Attributes.ATTACK_DAMAGE).getBaseValue() + 0.6);
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide()) {
            if (this.getPersistentData().getInt("wormCancelFallDistance") >= 1) {
                this.getPersistentData().putInt("wormCancelFallDistance", this.getPersistentData().getInt("wormCancelFallDistance") - 1);
                this.fallDistance = 0;
            }
        }
        super.tick();
    }

    @SuppressWarnings("deprecation")
    @Override
    protected void dropCustomDeathLoot(@NotNull DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        this.spawnAtLocation(ItemInit.GEM_DEVOURING_WORM.get());

        if (!this.level().isClientSide() && !this.eatenOres.isEmpty()) {
            for (Map.Entry<String, Integer> entry : this.eatenOres.entrySet()) {
                String oreName = entry.getKey();
                int count = entry.getValue();
                try {
                    ResourceLocation oreId = new ResourceLocation(oreName);
                    Block oreBlock = BuiltInRegistries.BLOCK.get(oreId);
                    if (oreBlock != Blocks.AIR) {
                        int maxStackSize = oreBlock.asItem().getMaxStackSize();
                        int remainingCount = count;

                        while (remainingCount > 0) {
                            int dropAmount = Math.min(remainingCount, maxStackSize);
                            // Create ItemStack with the proper count and spawn it
                            ItemStack itemStack = new ItemStack(oreBlock.asItem(), dropAmount);
                            this.spawnAtLocation(itemStack);
                            remainingCount -= dropAmount;
                        }

                    }
                } catch (Exception e) {
                }
            }
        }
    }


    @Override
    public SpawnGroupData finalizeSpawn(@NotNull ServerLevelAccessor level, @NotNull DifficultyInstance difficulty, @NotNull MobSpawnType spawnType, @Nullable SpawnGroupData spawnData, @Nullable CompoundTag dataTag) {
        super.finalizeSpawn(level, difficulty, spawnType, spawnData, dataTag);
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, spawnType, spawnData, dataTag);
        if (spawnType == MobSpawnType.COMMAND) {
            this.getPersistentData().putBoolean("SpawnedByCommand", true);
        }
        if (spawnType == MobSpawnType.SPAWN_EGG) {
            this.getPersistentData().putBoolean("SpawnedByCommand", true);
        }
        return result;
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putInt("totalOresEaten", this.totalOresEaten);
        if (!this.eatenOres.isEmpty()) {
            ListTag oresList = new ListTag();
            for (Map.Entry<String, Integer> entry : this.eatenOres.entrySet()) {
                CompoundTag oreData = new CompoundTag();
                oreData.putString("ore", entry.getKey());
                oreData.putInt("count", entry.getValue());
                oresList.add(oreData);
            }
            compound.put("eatenOres", oresList);
        }
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        this.totalOresEaten = compound.getInt("totalOresEaten");
        this.eatenOres.clear();
        if (compound.contains("eatenOres", Tag.TAG_LIST)) {
            ListTag oresList = compound.getList("eatenOres", Tag.TAG_COMPOUND);
            for (int i = 0; i < oresList.size(); i++) {
                CompoundTag oreData = oresList.getCompound(i);
                String oreName = oreData.getString("ore");
                int count = oreData.getInt("count");
                this.eatenOres.put(oreName, count);
            }
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<>(this, "controller", 0, this::predicate));
    }

    private <T extends GeoAnimatable> PlayState predicate(AnimationState<T> animationState) {
        if(animationState.isMoving()) {
            animationState.getController().setAnimation(RawAnimation.begin().then("animation.gem_devouring_worm.walk", Animation.LoopType.LOOP));
            return PlayState.CONTINUE;
        }

        animationState.getController().setAnimation(RawAnimation.begin().then("animation.gem_devouring_worm.idle", Animation.LoopType.LOOP));
        return PlayState.CONTINUE;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public @Nullable LOTMob getBreedOffspring(ServerLevel serverLevel, LOTMob ageableMob) {
        return EntityInit.GEM_DEVOURING_WORM.get().create(serverLevel);
    }

    public static AttributeSupplier setAttributes() {
        return Animal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20)
                .add(Attributes.ATTACK_DAMAGE, 4.0f)
                .add(Attributes.ATTACK_SPEED, 3.0f)
                .add(Attributes.MOVEMENT_SPEED, 0.25f).build();
    }

    public static boolean canSpawnInCaves(EntityType<GemDevouringWormEntity> entityType, ServerLevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return pos.getY() < 0 && level.getRawBrightness(pos, 0) == 0 && checkMobSpawnRules(entityType, level, spawnType, pos, random);
    }

    public static boolean checkUndergroundSpawnRules(EntityType<? extends LOTMob> entityType, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        //if (pos.getY() >= 30) {
        //    LOTM.LOGGER.info("CANT SPAWN");
        //    return false;
        //}
        return true;
    }

    public static boolean checkOtherSpawnRules(EntityType<? extends Animal> pAnimal, LevelAccessor pLevel, MobSpawnType pSpawnType, BlockPos pPos, RandomSource pRandom) {
        return !pLevel.getBlockState(pPos.below()).isAir();
    }
}