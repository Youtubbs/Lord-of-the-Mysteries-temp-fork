package net.swimmingtuna.lotm.entity;


import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.swimmingtuna.lotm.init.EntityInit;
import net.swimmingtuna.lotm.init.ParticleInit;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class LightningPillarEntity extends AbstractHurtingProjectile {
    private static final EntityDataAccessor<Integer> WIDTH = SynchedEntityData.defineId(LightningPillarEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HEIGHT = SynchedEntityData.defineId(LightningPillarEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DAMAGE = SynchedEntityData.defineId(LightningPillarEntity.class, EntityDataSerializers.INT);

    public LightningPillarEntity(EntityType<? extends LightningPillarEntity> entityType, Level level) {
        super(entityType, level);
    }

    public LightningPillarEntity(Level level, LivingEntity shooter, double offsetX, double offsetY, double offsetZ) {
        super(EntityInit.LIGHTNING_PILLAR.get(), shooter, offsetX, offsetY, offsetZ, level);
    }

    @Override
    protected float getInertia() {
        return 0.0f;
    }

    @Override
    public boolean isOnFire() {
        return false;
    }

    @Override
    protected void onHit(@NotNull HitResult pResult) {
        return;
    }

    @Override
    public @NotNull ParticleOptions getTrailParticle() {
        return ParticleInit.NULL_PARTICLE.get();
    }

    @Override
    protected void onHitBlock(@NotNull BlockHitResult result) {

    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(WIDTH, 1);
        this.entityData.define(HEIGHT, 1);
        this.entityData.define(DAMAGE, 1);
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Width", this.entityData.get(WIDTH));
        tag.putInt("Height", this.entityData.get(HEIGHT));
        tag.putInt("Damage", this.entityData.get(DAMAGE));
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(WIDTH, tag.getInt("Width"));
        this.entityData.set(HEIGHT, tag.getInt("Height"));
        this.entityData.set(DAMAGE, tag.getInt("Damage"));
    }

    @Override
    protected boolean shouldBurn() {
        return false;
    }

    public int getWidth() {
        return this.entityData.get(WIDTH);
    }

    public void setWidth(int width) {
        this.entityData.set(WIDTH, width);
    }

    public int getHeight() {
        return this.entityData.get(HEIGHT);
    }

    public void setHeight(int height) {
        this.entityData.set(HEIGHT, height);
    }

    public int getDamage() {
        return this.entityData.get(DAMAGE);
    }

    public void setDamage(int damage) {
        this.entityData.set(DAMAGE, damage);
    }

    @Override
    public void setDeltaMovement(Vec3 pDeltaMovement) {
        return;
    }

    @Override
    public void setDeltaMovement(double pX, double pY, double pZ) {
        return;
    }

    @Override
    public void tick() {
        super.tick();

        if (!this.level().isClientSide()) {
            if (this.tickCount >= 300) {
                this.discard();
            }
            ServerLevel serverLevel = (ServerLevel) this.level();
            double width = this.entityData.get(WIDTH);
            double height = this.entityData.get(HEIGHT);
            double halfHeight = height / 2;

            AABB boundingBox = new AABB(
                    this.getX() - width / 2,
                    this.getY() - halfHeight,
                    this.getZ() - width / 2,
                    this.getX() + width / 2,
                    this.getY() + halfHeight,
                    this.getZ() + width / 2
            );

            // Spawn particles for the first 40 ticks
            if (this.tickCount <= 40) {
                // Spawn particles around the perimeter and throughout the pillar
                for (int i = 0; i < 10; i++) {
                    double randomX = this.getX() + (this.random.nextDouble() - 0.5) * width;
                    double randomY = this.getY() + (this.random.nextDouble() - 0.5) * height;
                    double randomZ = this.getZ() + (this.random.nextDouble() - 0.5) * width;

                    serverLevel.sendParticles(
                            ParticleTypes.ELECTRIC_SPARK,
                            randomX,
                            randomY,
                            randomZ,
                            1,
                            0.0,
                            0.0,
                            0.0,
                            0.1
                    );
                }
            }

            if (this.tickCount > 40) {
                int branchCount = this.random.nextInt(6);
                for (int i = 0; i < branchCount; i++) {
                    double angle = this.random.nextDouble() * 2 * Math.PI;
                    double yPos = this.getY() + (this.random.nextDouble() - 0.5) * height;
                    double radius = width / 2;

                    Vec3 start = new Vec3(
                            this.getX() + Math.cos(angle) * radius,
                            yPos,
                            this.getZ() + Math.sin(angle) * radius
                    );

                    Vec3 end = new Vec3(this.getX() + (this.random.nextDouble() - 0.5) * 100, this.getY() + this.random.nextDouble() * 100 - 25, this.getZ() + (this.random.nextDouble() - 0.5) * 100);
                    generateLightningSparkPath(start, end);
                    if (this.tickCount % 20 == 0 && this.getOwner() != null && this.getOwner() instanceof LivingEntity owner) {
                        for (LivingEntity livingEntity : BeyonderUtil.getNonAlliesNearby(owner, 100)) {
                            livingEntity.hurt(BeyonderUtil.lightningSource(owner, livingEntity), (float) this.getDamage() / 2);
                            livingEntity.invulnerableTime = 1;
                            livingEntity.hurtTime = 1;
                            livingEntity.hurtDuration = 1;
                            generateLightningSparkPath(start, livingEntity.getOnPos().getCenter());
                        }
                    }
                }
            }

            List<Entity> entities = this.level().getEntities(this, boundingBox);

            for (Entity entity : entities) {
                if (entity instanceof LivingEntity livingEntity) {
                    DamageSource damageSource = this.damageSources().lightningBolt();
                    livingEntity.invulnerableTime = 1;
                    livingEntity.hurtTime = 1;
                    livingEntity.hurtDuration = 1;
                    if (this.getOwner() == null) {
                        livingEntity.hurt(damageSource, this.getDamage() * 2.5f);
                    } else {
                        livingEntity.hurt(BeyonderUtil.lightningSource(this.getOwner(), livingEntity), this.getDamage() * 2.5f);
                    }
                }
            }
        }
    }

    private void generateLightningSparkPath(Vec3 start, Vec3 end) {
        Vec3 current = start;
        Vec3 direction = end.subtract(start);
        double totalDistance = direction.length();
        direction = direction.normalize();
        double segmentLength = 0.3;
        int segments = (int) (totalDistance / segmentLength);
        RandomSource random = this.level().getRandom();
        for (int i = 0; i < segments; i++) {
            double offsetX = (random.nextDouble() - 0.5) * 0.4;
            double offsetY = (random.nextDouble() - 0.5) * 0.4;
            double offsetZ = (random.nextDouble() - 0.5) * 0.4;
            Vec3 next = current.add(direction.x * segmentLength + offsetX, direction.y * segmentLength + offsetY, direction.z * segmentLength + offsetZ);
            if (this.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, current.x, current.y, current.z, 2, 0.05, 0.05, 0.05, 0.01);
                serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, current.x, current.y, current.z, 1, 0.02, 0.02, 0.02, 0.0);
            }
            current = next;
            if (random.nextFloat() < 0.2 && i < segments - 3) {
                generateBranch(current, direction, random, 2);
            }
        }
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, end.x, end.y, end.z, 5, 0.1, 0.1, 0.1, 0.05);
        }
    }

    private void generateBranch(Vec3 start, Vec3 mainDirection, RandomSource random, int length) {
        Vec3 current = start;
        Vec3 branchDir = new Vec3(mainDirection.x + (random.nextDouble() - 0.5) * 2, mainDirection.y + (random.nextDouble() - 0.5) * 2, mainDirection.z + (random.nextDouble() - 0.5) * 2).normalize();
        for (int i = 0; i < length; i++) {
            current = current.add(branchDir.scale(0.2));
            if (this.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, current.x, current.y, current.z, 1, 0.03, 0.03, 0.03, 0.01);
            }
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double pDistance) {
        return pDistance < 1000000;
    }


    @Override
    public boolean isAlwaysTicking() {
        return true;
    }

    @Override
    public void checkDespawn() {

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
}