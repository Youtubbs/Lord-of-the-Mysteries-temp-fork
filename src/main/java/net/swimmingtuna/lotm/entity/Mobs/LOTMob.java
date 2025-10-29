package net.swimmingtuna.lotm.entity.Mobs;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.swimmingtuna.lotm.beyonder.*;
import net.swimmingtuna.lotm.beyonder.api.BeyonderClass;
import net.swimmingtuna.lotm.caps.BeyonderHolder;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import org.jetbrains.annotations.NotNull;

/**
 * Base class for LOTM mobs with Beyonder pathway and sequence support
 */
public abstract class LOTMob extends PathfinderMob {

    protected static final EntityDataAccessor<Integer> SEQUENCE = SynchedEntityData.defineId(LOTMob.class, EntityDataSerializers.INT);
    protected static final EntityDataAccessor<String> PATHWAY = SynchedEntityData.defineId(LOTMob.class, EntityDataSerializers.STRING);
    protected static final EntityDataAccessor<Integer> MENTAL_STRENGTH = SynchedEntityData.defineId(LOTMob.class, EntityDataSerializers.INT);
    protected static final EntityDataAccessor<Boolean> FLYING = SynchedEntityData.defineId(LOTMob.class, EntityDataSerializers.BOOLEAN);
    protected static final EntityDataAccessor<Boolean> REGEN_SPIRITUALITY = SynchedEntityData.defineId(LOTMob.class, EntityDataSerializers.BOOLEAN);
    protected static final EntityDataAccessor<Integer> SPIRITUALITY = SynchedEntityData.defineId(LOTMob.class, EntityDataSerializers.INT);
    protected static final EntityDataAccessor<Integer> SPIRITUALITY_REGEN = SynchedEntityData.defineId(LOTMob.class, EntityDataSerializers.INT);
    protected static final EntityDataAccessor<Integer> MAXSPIRITUALITY = SynchedEntityData.defineId(LOTMob.class, EntityDataSerializers.INT);
    protected static final EntityDataAccessor<Boolean> GO_TO_TARGET = SynchedEntityData.defineId(LOTMob.class, EntityDataSerializers.BOOLEAN);
    protected static final EntityDataAccessor<Float> FLY_SPEED = SynchedEntityData.defineId(LOTMob.class, EntityDataSerializers.FLOAT);
    protected static final EntityDataAccessor<Integer> DISTANCE_FROM_TARGET = SynchedEntityData.defineId(LOTMob.class, EntityDataSerializers.INT);

    protected LOTMob(EntityType<? extends PathfinderMob> pEntityType, Level pLevel) {
        super(pEntityType, pLevel);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(SEQUENCE, 9);
        this.entityData.define(PATHWAY, "");
        this.entityData.define(MENTAL_STRENGTH, 10);
        this.entityData.define(FLYING, false);
        this.entityData.define(REGEN_SPIRITUALITY, true);
        this.entityData.define(SPIRITUALITY, 0);
        this.entityData.define(SPIRITUALITY_REGEN, 0);
        this.entityData.define(MAXSPIRITUALITY, 100);
        this.entityData.define(GO_TO_TARGET, true);
        this.entityData.define(FLY_SPEED, 0.1F);
        this.entityData.define(DISTANCE_FROM_TARGET, 10);
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putInt("Sequence", this.getCurrentSequence());
        compound.putString("Pathway", this.entityData.get(PATHWAY));
        compound.putInt("MentalStrength", this.getMentalStrength());
        compound.putBoolean("Flying", this.getIsFlying());
        compound.putBoolean("GoToTarget", this.goToTarget());
        compound.putBoolean("RegenSpirituality", this.shouldRegenSpirituality());
        compound.putInt("Spirituality", this.getSpirituality());
        compound.putInt("SpiritualityRegen", this.getSpiritualityRegen());
        compound.putInt("MaxSpirituality", this.getMaxSpirituality());
        compound.putFloat("FlySpeed", this.getFlySpeed());
        compound.putInt("DistanceFromTarget", this.getIdealDistanceFromTarget());
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide()) {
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

            if (this.tickCount % 20 == 0) {
                BeyonderClass pathway = BeyonderUtil.getPathway(this);
                if (pathway != null) {
                    if (BeyonderUtil.getSpirituality(this) < BeyonderUtil.getMaxSpirituality(this)) {
                        int sequence = BeyonderUtil.getSequence(this);
                        RandomSource random = this.getRandom();
                        double increase = ((Mth.nextDouble(random, 0.1, 1.0) * (pathway.spiritualityRegen().get(sequence) * 1.5f)) / 5) * 20.0;
                        BeyonderUtil.addSpirituality(this, (int) increase);
                    }
                }
            }

            if (this.goToTarget()) {
                if (this.getTarget() != null) {
                }
            }
        }
    }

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
            double targetY = target.getY() + deltaY * idealDistance + 3.0;
            double targetZ = target.getZ() + deltaZ * idealDistance;
            double moveStrength = this.getFlySpeed();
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

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        this.setSequence(compound.getInt("Sequence"));
        this.setGoToTarget(compound.getBoolean("goToTarget"));
        this.entityData.set(PATHWAY, compound.getString("Pathway"));
        this.setMentalStrength(compound.getInt("MentalStrength"));
        this.setIsFlying(compound.getBoolean("Flying"));
        this.setShouldRegenSpirituality(compound.getBoolean("RegenSpirituality"));
        this.setSpirituality(compound.getInt("Spirituality"));
        this.setSpiritualityRegen(compound.getInt("SpiritualityRegen"));
        this.setMaxSpirituality(compound.getInt("MaxSpirituality"));
        this.setFlySpeed(compound.getFloat("FlySpeed"));
        this.setIdealDistanceFromTarget(compound.getInt("DistanceFromTarget"));
    }

    /**
     * Gets the current sequence of this mob
     *
     * @return The sequence number (9 = lowest, 0 = highest)
     */
    public int getCurrentSequence() {
        return this.entityData.get(SEQUENCE);
    }

    /**
     * Sets the sequence of this mob
     *
     * @param sequence The sequence number to set (9 = lowest, 0 = highest)
     */
    public void setSequence(int sequence) {
        this.entityData.set(SEQUENCE, sequence);
    }

    /**
     * Gets the current Beyonder pathway of this mob
     *
     * @return The BeyonderClass, or null if no pathway is set
     */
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

    // Spirituality Regeneration methods
    public boolean shouldRegenSpirituality() {
        return this.entityData.get(REGEN_SPIRITUALITY);
    }

    public void setShouldRegenSpirituality(boolean regen) {
        this.entityData.set(REGEN_SPIRITUALITY, regen);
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
        if (this.entityData.get(MAXSPIRITUALITY) != 0) {
            return this.entityData.get(MAXSPIRITUALITY);
        } else if (this.getCurrentPathway() != null) {
            return this.getCurrentPathway().spiritualityLevels().get(this.getCurrentSequence());
        } else {
            return 0;
        }
    }

    public void setMaxSpirituality(int maxSpirituality) {
        this.entityData.set(MAXSPIRITUALITY, maxSpirituality);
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
}