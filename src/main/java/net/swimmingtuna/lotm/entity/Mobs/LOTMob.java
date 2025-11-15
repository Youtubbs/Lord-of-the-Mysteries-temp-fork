package net.swimmingtuna.lotm.entity.Mobs;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.beyonder.*;
import net.swimmingtuna.lotm.beyonder.api.BeyonderClass;
import net.swimmingtuna.lotm.caps.BeyonderHolder;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.item.BeyonderAbilities.SimpleAbilityItem;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import static net.swimmingtuna.lotm.util.BeyonderUtil.useAvailableAbilityAsMob;

public abstract class LOTMob extends PathfinderMob {

    protected static final EntityDataAccessor<Integer> SEQUENCE = SynchedEntityData.defineId(LOTMob.class, EntityDataSerializers.INT);
    protected static final EntityDataAccessor<String> PATHWAY = SynchedEntityData.defineId(LOTMob.class, EntityDataSerializers.STRING);
    protected static final EntityDataAccessor<Integer> MENTAL_STRENGTH = SynchedEntityData.defineId(LOTMob.class, EntityDataSerializers.INT);
    protected static final EntityDataAccessor<Boolean> FLYING = SynchedEntityData.defineId(LOTMob.class, EntityDataSerializers.BOOLEAN);
    protected static final EntityDataAccessor<Boolean> USE_ABILITIES = SynchedEntityData.defineId(LOTMob.class, EntityDataSerializers.BOOLEAN);
    protected static final EntityDataAccessor<Integer> SPIRITUALITY = SynchedEntityData.defineId(LOTMob.class, EntityDataSerializers.INT);
    protected static final EntityDataAccessor<Integer> SPIRITUALITY_REGEN = SynchedEntityData.defineId(LOTMob.class, EntityDataSerializers.INT);
    protected static final EntityDataAccessor<Integer> MAXSPIRITUALITY = SynchedEntityData.defineId(LOTMob.class, EntityDataSerializers.INT);
    protected static final EntityDataAccessor<Boolean> GO_TO_TARGET = SynchedEntityData.defineId(LOTMob.class, EntityDataSerializers.BOOLEAN);
    protected static final EntityDataAccessor<Float> FLY_SPEED = SynchedEntityData.defineId(LOTMob.class, EntityDataSerializers.FLOAT);
    protected static final EntityDataAccessor<Integer> DISTANCE_FROM_TARGET = SynchedEntityData.defineId(LOTMob.class, EntityDataSerializers.INT);
    protected static final EntityDataAccessor<Boolean> USE_CUSTOM_ABILITIES = SynchedEntityData.defineId(LOTMob.class, EntityDataSerializers.BOOLEAN);
    protected static final EntityDataAccessor<Integer> IN_LOVE = SynchedEntityData.defineId(LOTMob.class, EntityDataSerializers.INT);
    protected static final EntityDataAccessor<Boolean> DESTROY_BLOCKS = SynchedEntityData.defineId(LOTMob.class, EntityDataSerializers.BOOLEAN);



    private List<Item> customAbilities = new ArrayList<>();
    @Nullable
    private UUID loveCause;

    protected LOTMob(EntityType<? extends LOTMob> pEntityType, Level pLevel) {
        super(pEntityType, pLevel);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(SEQUENCE, 9);
        this.entityData.define(PATHWAY, "");
        this.entityData.define(MENTAL_STRENGTH, 10);
        this.entityData.define(FLYING, false);
        this.entityData.define(USE_ABILITIES, false);
        this.entityData.define(SPIRITUALITY, 0);
        this.entityData.define(SPIRITUALITY_REGEN, 0);
        this.entityData.define(MAXSPIRITUALITY, 0);
        this.entityData.define(GO_TO_TARGET, true);
        this.entityData.define(FLY_SPEED, 0.1F);
        this.entityData.define(DISTANCE_FROM_TARGET, 10);
        this.entityData.define(USE_CUSTOM_ABILITIES, false);
        this.entityData.define(IN_LOVE, 0);
        this.entityData.define(DESTROY_BLOCKS, false);

    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putInt("Sequence", this.getCurrentSequence());
        compound.putString("Pathway", this.entityData.get(PATHWAY));
        compound.putInt("MentalStrength", this.getMentalStrength());
        compound.putBoolean("Flying", this.getIsFlying());
        compound.putBoolean("GoToTarget", this.goToTarget());
        compound.putBoolean("UseAbilties", this.shouldUseAbilities());
        compound.putInt("Spirituality", this.getSpirituality());
        compound.putInt("SpiritualityRegen", this.getSpiritualityRegen());
        compound.putInt("MaxSpirituality", this.getMaxSpirituality());
        compound.putFloat("FlySpeed", this.getFlySpeed());
        compound.putInt("DistanceFromTarget", this.getIdealDistanceFromTarget());
        compound.putBoolean("UseCustomAbilities", this.hasCustomAbilities());
        compound.putInt("InLove", this.getInLove());
        compound.putBoolean("DestroyBlocks", this.getDestroyBlocks());
        if (this.loveCause != null) {
            compound.putUUID("LoveCause", this.loveCause);
        }
        if (!customAbilities.isEmpty()) {
            ListTag abilitiesList = new ListTag();
            for (Item item : customAbilities) {
                ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(item);
                if (itemId != null) {
                    abilitiesList.add(StringTag.valueOf(itemId.toString()));
                }
            }
            compound.put("CustomAbilities", abilitiesList);
        }
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        this.setSequence(compound.getInt("Sequence"));
        this.setDestroyBlocks(compound.getBoolean("DestroyBlocks"));
        this.setGoToTarget(compound.getBoolean("goToTarget"));
        this.entityData.set(PATHWAY, compound.getString("Pathway"));
        this.setMentalStrength(compound.getInt("MentalStrength"));
        this.setIsFlying(compound.getBoolean("Flying"));
        this.setShouldUseAbilities(compound.getBoolean("UseAbilities"));
        this.setSpirituality(compound.getInt("Spirituality"));
        this.setSpiritualityRegen(compound.getInt("SpiritualityRegen"));
        this.setMaxSpirituality(compound.getInt("MaxSpirituality"));
        this.setFlySpeed(compound.getFloat("FlySpeed"));
        this.setIdealDistanceFromTarget(compound.getInt("DistanceFromTarget"));
        this.setUseCustomAbilities(compound.getBoolean("UseCustomAbilities"));
        this.setInLove(compound.getInt("InLove"));

        this.loveCause = compound.hasUUID("LoveCause") ? compound.getUUID("LoveCause") : null;
        // Load custom abilities
        if (compound.contains("CustomAbilities")) {
            customAbilities.clear();
            ListTag abilitiesList = compound.getList("CustomAbilities", Tag.TAG_STRING);
            for (int i = 0; i < abilitiesList.size(); i++) {
                String itemId = abilitiesList.getString(i);
                ResourceLocation resourceLocation = new ResourceLocation(itemId);
                Item item = ForgeRegistries.ITEMS.getValue(resourceLocation);
                if (item != null) {
                    customAbilities.add(item);
                }
            }
        }
    }

    public boolean shouldStopNavigation() {
        return this.getIsFlying() && this.getTarget() != null;
    }

    public boolean getDestroyBlocks() {
        return this.entityData.get(DESTROY_BLOCKS);
    }

    public void setDestroyBlocks(boolean destroyBlocks) {
        this.entityData.set(DESTROY_BLOCKS, destroyBlocks);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide()) {
            int inLove = this.getInLove();
            if (inLove > 0) {
                this.setInLove(inLove - 1);
            }
            if (this.getIsFlying()) {
                this.fallDistance = 0.0F;
                LivingEntity target = this.getTarget();
                if (target != null) {
                    handleFlyingWithTarget(target);
                } else {
                    if (this.getDeltaMovement().y < 0) {
                        this.setDeltaMovement(this.getDeltaMovement().multiply(1.0, 0.5, 1.0));
                        this.hurtMarked = true;
                    }
                }
            }
            if (this.shouldStopNavigation()) {
                this.getNavigation().stop();
            }

            if (this.tickCount % 70 == 0) {
                BeyonderClass pathway = this.getCurrentPathway();
                if (pathway != null) {
                    if (BeyonderUtil.getSpirituality(this) < BeyonderUtil.getMaxSpirituality(this)) {
                        int sequence = BeyonderUtil.getSequence(this);
                        RandomSource random = this.getRandom();
                        double increase = ((Mth.nextDouble(random, 0.1, 1.0) * (pathway.spiritualityRegen().get(sequence) * 1.5f)) / 5) * 20.0;
                        BeyonderUtil.addSpirituality(this, (int) increase);
                    }
                    if (this.shouldUseAbilities()) {
                        this.selectAndUseAbility();
                    }
                    CompoundTag persistentData = this.getPersistentData();
                    List<String> keysToDecrement = new ArrayList<>();
                    for (String key : persistentData.getAllKeys()) {
                        if (key.startsWith("abilityCooldownFor")) {
                            keysToDecrement.add(key);
                        }
                    }
                    for (String key : keysToDecrement) {
                        int currentCooldown = persistentData.getInt(key);
                        if (currentCooldown > 0) {
                            persistentData.putInt(key, Math.max(0, currentCooldown - 20));
                        }
                    }
                }
            }
        }
    }

    @Nullable
    public abstract LOTMob getBreedOffspring(ServerLevel serverLevel, LOTMob mate);


    public boolean isInLove() {
        return this.entityData.get(IN_LOVE) > 0;
    }

    public void setInLove(@Nullable Player player) {
        this.entityData.set(IN_LOVE, 600);
        if (player != null) {
            this.loveCause = player.getUUID();
        }
    }

    public void resetLove() {
        this.entityData.set(IN_LOVE, 0);
    }

    public boolean canMate(LOTMob otherMob) {
        if (otherMob == this) {
            return false;
        } else if (otherMob.getClass() != this.getClass()) {
            return false;
        } else {
            return this.isInLove() && otherMob.isInLove();
        }
    }



    public List<Item> getAbilities() {
        if (hasCustomAbilities() && !customAbilities.isEmpty()) {
            return new ArrayList<>(customAbilities);
        }
        return BeyonderUtil.getAbilities(this);
    }

    public void setCustomAbilities(List<Item> abilities) {
        this.customAbilities = new ArrayList<>(abilities);
        this.setUseCustomAbilities(!abilities.isEmpty());
    }

    public void addCustomAbility(Item ability) {
        if (!this.customAbilities.contains(ability)) {
            this.customAbilities.add(ability);
            this.setUseCustomAbilities(true);
        }
    }

    public void removeCustomAbility(Item ability) {
        this.customAbilities.remove(ability);
        if (this.customAbilities.isEmpty()) {
            this.setUseCustomAbilities(false);
        }
    }

    public void clearCustomAbilities() {
        this.customAbilities.clear();
        this.setUseCustomAbilities(false);
    }

    public boolean hasCustomAbilities() {
        return this.entityData.get(USE_CUSTOM_ABILITIES);
    }

    public void setUseCustomAbilities(boolean useCustom) {
        this.entityData.set(USE_CUSTOM_ABILITIES, useCustom);
    }

    public void setInLove(int inLove) {
        this.entityData.set(IN_LOVE, inLove);
    }

    public int getInLove() {
        return this.entityData.get(IN_LOVE);
    }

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
            double targetY = target.getY() + deltaY * idealDistance + 3.0;
            double targetZ = target.getZ() + deltaZ * idealDistance;

            // If target can fly, cap the height at 30 blocks above surface
            if (targetCanFly) {
                double surfaceY = BeyonderUtil.findSurfaceY(this, target.getX(), target.getZ(), this.level().dimension());
                double maxY = surfaceY + 30.0;
                if (targetY > maxY) {
                    targetY = maxY;
                }
            }

            double moveStrength = this.getFlySpeed();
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
    protected void checkFallDamage(double y, boolean onGround, @NotNull net.minecraft.world.level.block.state.BlockState state, @NotNull net.minecraft.core.BlockPos pos) {
        if (!this.getIsFlying()) {
            super.checkFallDamage(y, onGround, state, pos);
        }
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, @NotNull net.minecraft.world.damagesource.DamageSource source) {
        if (this.getIsFlying()) {
            return false;
        }
        return super.causeFallDamage(fallDistance, multiplier, source);
    }

    public int getCurrentSequence() {
        return this.entityData.get(SEQUENCE);
    }

    public void setSequence(int sequence) {
        this.entityData.set(SEQUENCE, sequence);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    public BeyonderClass getCurrentPathway() {
        if (BeyonderUtil.getPathwayByName(entityData.get(PATHWAY)) instanceof SpectatorClass) {
            return BeyonderClassInit.SPECTATOR.get();
        } else if (BeyonderUtil.getPathwayByName(entityData.get(PATHWAY)) instanceof SailorClass) {
            return BeyonderClassInit.SAILOR.get();
        } else if (BeyonderUtil.getPathwayByName(entityData.get(PATHWAY)) instanceof SeerClass) {
            return BeyonderClassInit.SEER.get();
        } else if (BeyonderUtil.getPathwayByName(entityData.get(PATHWAY)) instanceof ApprenticeClass) {
            return BeyonderClassInit.APPRENTICE.get();
        } else if (BeyonderUtil.getPathwayByName(entityData.get(PATHWAY)) instanceof MarauderClass) {
            return BeyonderClassInit.MARAUDER.get();
        } else if (BeyonderUtil.getPathwayByName(entityData.get(PATHWAY)) instanceof SecretsSupplicantClass) {
            return BeyonderClassInit.SECRETSSUPPLICANT.get();
        } else if (BeyonderUtil.getPathwayByName(entityData.get(PATHWAY)) instanceof BardClass) {
            return BeyonderClassInit.BARD.get();
        } else if (BeyonderUtil.getPathwayByName(entityData.get(PATHWAY)) instanceof ReaderClass) {
            return BeyonderClassInit.READER.get();
        } else if (BeyonderUtil.getPathwayByName(entityData.get(PATHWAY)) instanceof SleeplessClass) {
            return BeyonderClassInit.SLEEPLESS.get();
        } else if (BeyonderUtil.getPathwayByName(entityData.get(PATHWAY)) instanceof WarriorClass) {
            return BeyonderClassInit.WARRIOR.get();
        } else if (BeyonderUtil.getPathwayByName(entityData.get(PATHWAY)) instanceof HunterClass) {
            return BeyonderClassInit.HUNTER.get();
        } else if (BeyonderUtil.getPathwayByName(entityData.get(PATHWAY)) instanceof AssassinClass) {
            return BeyonderClassInit.ASSASSIN.get();
        } else if (BeyonderUtil.getPathwayByName(entityData.get(PATHWAY)) instanceof SavantClass) {
            return BeyonderClassInit.SAVANT.get();
        } else if (BeyonderUtil.getPathwayByName(entityData.get(PATHWAY)) instanceof MysteryPryerClass) {
            return BeyonderClassInit.MYSTERYPRYER.get();
        } else if (BeyonderUtil.getPathwayByName(entityData.get(PATHWAY)) instanceof CorpseCollectorClass) {
            return BeyonderClassInit.CORPSECOLLECTOR.get();
        } else if (BeyonderUtil.getPathwayByName(entityData.get(PATHWAY)) instanceof LawyerClass) {
            return BeyonderClassInit.LAWYER.get();
        } else if (BeyonderUtil.getPathwayByName(entityData.get(PATHWAY)) instanceof MonsterClass) {
            return BeyonderClassInit.MONSTER.get();
        } else if (BeyonderUtil.getPathwayByName(entityData.get(PATHWAY)) instanceof ApothecaryClass) {
            return BeyonderClassInit.APOTHECARY.get();
        } else if (BeyonderUtil.getPathwayByName(entityData.get(PATHWAY)) instanceof PlanterClass) {
            return BeyonderClassInit.PLANTER.get();
        } else if (BeyonderUtil.getPathwayByName(entityData.get(PATHWAY)) instanceof ArbiterClass) {
            return BeyonderClassInit.ARBITER.get();
        } else if (BeyonderUtil.getPathwayByName(entityData.get(PATHWAY)) instanceof PrisonerClass) {
            return BeyonderClassInit.PRISONER.get();
        } else if (BeyonderUtil.getPathwayByName(entityData.get(PATHWAY)) instanceof CriminalClass) {
            return BeyonderClassInit.CRIMINAL.get();
        }
        return null;
    }

    /**
     * Sets the Beyonder pathway of this mob
     *
     * @param pathway The BeyonderClass to set, or null to clear the pathway
     */
    public void setPathway(BeyonderClass pathway) {
        if (pathway == null) {
            this.entityData.set(PATHWAY, "");
            BeyonderHolder.resetMaxHealthModifier(this);
        } else {
            this.entityData.set(PATHWAY, BeyonderUtil.getPathwayName(pathway));
        }
    }

    // Mental Strength methods
    public int getMentalStrength() {
        if (this.entityData.get(MENTAL_STRENGTH) != 0) {
            return this.entityData.get(MENTAL_STRENGTH);
        } else if (this.getCurrentPathway() != null) {
            return this.getCurrentPathway().mentalStrength().get(this.getCurrentSequence());
        } else {
            return 0;
        }
    }

    public void setMentalStrength(int mentalStrength) {
        this.entityData.set(MENTAL_STRENGTH, mentalStrength);
    }

    // Flying methods
    public boolean getIsFlying() {
        return this.entityData.get(FLYING);
    }

    public void setIsFlying(boolean flying) {
        this.entityData.set(FLYING, flying);
    }

    public float getFlySpeed() {
        return this.entityData.get(FLY_SPEED);
    }

    public void setFlySpeed(float speed) {
        this.entityData.set(FLY_SPEED, speed);
    }

    public int getIdealDistanceFromTarget() {
        return this.entityData.get(DISTANCE_FROM_TARGET);
    }

    public void setIdealDistanceFromTarget(int distance) {
        this.entityData.set(DISTANCE_FROM_TARGET, distance);
    }

    public boolean goToTarget() {
        return this.entityData.get(GO_TO_TARGET);
    }

    public void setGoToTarget(boolean goToTarget) {
        this.entityData.set(GO_TO_TARGET, goToTarget);
    }

    public boolean shouldUseAbilities() {
        return this.entityData.get(USE_ABILITIES);
    }

    public void setShouldUseAbilities(boolean regen) {
        this.entityData.set(USE_ABILITIES, regen);
    }

    // Spirituality methods
    public int getSpirituality() {
        return this.entityData.get(SPIRITUALITY);
    }

    public void setSpirituality(int spirituality) {
        this.entityData.set(SPIRITUALITY, Math.max(0, Math.min(spirituality, this.getMaxSpirituality())));
    }

    public void addSpirituality(int amount) {
        this.setSpirituality(this.getSpirituality() + amount);
    }

    public void useSpirituality(int amount) {
        this.setSpirituality(this.getSpirituality() - amount);
    }

    public boolean hasSpirituality(int amount) {
        return this.getSpirituality() >= amount;
    }

    // Spirituality Regeneration methods
    public int getSpiritualityRegen() {
        return this.entityData.get(SPIRITUALITY_REGEN);
    }

    public void setSpiritualityRegen(int regen) {
        this.entityData.set(SPIRITUALITY_REGEN, regen);
    }

    // Max Spirituality methods
    public int getMaxSpirituality() {
        if (this.getCurrentPathway() != null) {
            return this.getCurrentPathway().spiritualityLevels().get(this.getCurrentSequence());
        } else {
            return 100;
        }
    }

    public void setMaxSpirituality(int maxSpirituality) {
        this.entityData.set(MAXSPIRITUALITY, maxSpirituality);
    }

    public void forceLookAtEntity(LivingEntity target) {
        if (target == null || !target.isAlive()) {
            return;
        }
        Vec3 fromPos = this.position().add(0, this.getEyeHeight(), 0);
        Vec3 toPos = target.position().add(0, target.getEyeHeight() * 0.5, 0);
        Vec3 lookDirection = toPos.subtract(fromPos).normalize();
        double distance = fromPos.distanceTo(toPos);
        if (distance < 0.01) {
            return;
        }
        float desiredYaw = (float) (Math.atan2(-lookDirection.x, lookDirection.z) * (180.0 / Math.PI));
        float desiredPitch = (float) (Math.asin(-lookDirection.y) * (180.0 / Math.PI));
        desiredPitch = Mth.clamp(desiredPitch, -90.0f, 90.0f);

        this.setYRot(desiredYaw);
        this.setXRot(desiredPitch);
        this.yBodyRot = desiredYaw;
        this.yHeadRot = desiredYaw;
        this.yRotO = desiredYaw;
        this.xRotO = desiredPitch;
        this.yHeadRotO = desiredYaw;
    }

    @Override
    public SpawnGroupData finalizeSpawn(@NotNull ServerLevelAccessor level, @NotNull DifficultyInstance difficulty, @NotNull MobSpawnType spawnType, @Nullable SpawnGroupData spawnData, @Nullable CompoundTag dataTag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, spawnType, spawnData, dataTag);
        this.setPersistenceRequired();
        this.setSpirituality(this.getMaxSpirituality());
        return result;
    }

    public void selectAndUseAbility() {
        List<Item> availableAbilities = this.getAbilities();
        if (availableAbilities.isEmpty()) {
            return;
        }
        List<WeightedAbility> weightedAbilities = new ArrayList<>();
        int currentSpirituality = this.getSpirituality();
        for (Item item : availableAbilities) {
            if (item instanceof SimpleAbilityItem abilityItem) {
                String cooldownKey = "abilityCooldownFor" + abilityItem.getDescription().getString();
                int currentCooldown = this.getPersistentData().getInt(cooldownKey);
                if (currentCooldown == 0 && currentSpirituality >= abilityItem.getRequiredSpirituality()) {
                    int priority = abilityItem.getPriority(this, this.getTarget());
                    if (priority > 0) {
                        weightedAbilities.add(new WeightedAbility(abilityItem, priority));
                    }
                }
            }
        }

        if (weightedAbilities.isEmpty()) {
            return;
        }
        SimpleAbilityItem selectedAbility = this.selectWeightedAbility(weightedAbilities);
        if (selectedAbility != null) {
            int totalPriority = 0;
            for (WeightedAbility ability : weightedAbilities) {
                totalPriority += ability.weight;
            }

            Level level = this.level();
            if (level instanceof ServerLevel) {
                String entityName = this.getName().getString();
                String abilityName = selectedAbility.getDescription().getString();
                int abilityPriority = 0;
                for (WeightedAbility ability : weightedAbilities) {
                    if (ability.abilityItem == selectedAbility) {
                        abilityPriority = ability.weight;
                        break;
                    }
                }
                LOTM.LOGGER.info("{} chose ability {} with a {}/{} probability. Current spirituality is {}/{}. Used Spirituality of ability is {}", entityName, abilityName, abilityPriority, totalPriority, this.getSpirituality(), this.getMaxSpirituality(), selectedAbility.getSpirituality());
            }
            ItemStack originalMainHand = this.getMainHandItem().copy();
            if (!originalMainHand.isEmpty()) {
                CompoundTag originalItemTag = new CompoundTag();
                originalMainHand.save(originalItemTag);
                this.getPersistentData().put("originalMainHandItem", originalItemTag);
            }
            this.setItemInHand(InteractionHand.MAIN_HAND, selectedAbility.getDefaultInstance());
            useAvailableAbilityAsMob(this);
            useSpirituality(selectedAbility.getSpirituality());
            ItemStack originalItem = this.getPersistentData().contains("originalMainHandItem") ? ItemStack.of(this.getPersistentData().getCompound("originalMainHandItem")) : ItemStack.EMPTY;
            if (!originalItem.isEmpty()) {
                this.setItemInHand(InteractionHand.MAIN_HAND, originalItem);
                this.getPersistentData().remove("originalMainHandItem");
            } else {
                this.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            }
        }
    }

    public static class WeightedAbility {
        final SimpleAbilityItem abilityItem;
        final int weight;

        WeightedAbility(SimpleAbilityItem abilityItem, int weight) {
            this.abilityItem = abilityItem;
            this.weight = weight;
        }
    }

    public SimpleAbilityItem selectWeightedAbility(List<WeightedAbility> weightedAbilities) {
        int totalWeight = 0;
        for (WeightedAbility ability : weightedAbilities) {
            totalWeight += ability.weight;
        }
        if (totalWeight <= 0) {
            return null;
        }

        Random random = new Random();
        int randomValue = random.nextInt(totalWeight);
        int currentWeight = 0;

        for (WeightedAbility ability : weightedAbilities) {
            currentWeight += ability.weight;
            if (randomValue < currentWeight) {
                return ability.abilityItem;
            }
        }
        return weightedAbilities.get(0).abilityItem;
    }
}