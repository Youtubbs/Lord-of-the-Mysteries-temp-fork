package net.swimmingtuna.lotm.entity;


import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.swimmingtuna.lotm.init.EntityInit;
import net.swimmingtuna.lotm.init.ParticleInit;
import org.jetbrains.annotations.NotNull;

public class BlackEntity extends AbstractHurtingProjectile {

    private static final EntityDataAccessor<Float> MIN_X = SynchedEntityData.defineId(BlackEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> MIN_Y = SynchedEntityData.defineId(BlackEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> MIN_Z = SynchedEntityData.defineId(BlackEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> MAX_X = SynchedEntityData.defineId(BlackEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> MAX_Y = SynchedEntityData.defineId(BlackEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> MAX_Z = SynchedEntityData.defineId(BlackEntity.class, EntityDataSerializers.FLOAT);


    public BlackEntity(EntityType<? extends BlackEntity> entityType, Level level) {
        super(entityType, level);
        this.noCulling = true;
        this.blocksBuilding = true;
    }

    public BlackEntity(Level level, LivingEntity shooter, double offsetX, double offsetY, double offsetZ) {
        super(EntityInit.BLACK_ENTITY.get(), shooter, offsetX, offsetY, offsetZ, level);
        this.noCulling = true;
        this.blocksBuilding = true;
        setCustomAABB(new AABB(-1, -1, -1, 1, 1, 1));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(MIN_X, -1.0f);
        this.entityData.define(MIN_Y, -1.0f);
        this.entityData.define(MIN_Z, -1.0f);
        this.entityData.define(MAX_X, 1.0f);
        this.entityData.define(MAX_Y, 1.0f);
        this.entityData.define(MAX_Z, 1.0f);
    }

    public void setCustomAABB(AABB aabb) {
        this.entityData.set(MIN_X, (float) aabb.minX);
        this.entityData.set(MIN_Y, (float) aabb.minY);
        this.entityData.set(MIN_Z, (float) aabb.minZ);
        this.entityData.set(MAX_X, (float) aabb.maxX);
        this.entityData.set(MAX_Y, (float) aabb.maxY);
        this.entityData.set(MAX_Z, (float) aabb.maxZ);
    }

    public AABB getCustomAABB() {
        return new AABB(
                this.entityData.get(MIN_X),
                this.entityData.get(MIN_Y),
                this.entityData.get(MIN_Z),
                this.entityData.get(MAX_X),
                this.entityData.get(MAX_Y),
                this.entityData.get(MAX_Z)
        );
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
    public boolean shouldRenderAtSqrDistance(double pDistance) {
        return pDistance < 1000000; // 1000 blocks squared (much larger than before)
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        AABB aabb = getCustomAABB();
        tag.putFloat("AABBMinX", (float) aabb.minX);
        tag.putFloat("AABBMinY", (float) aabb.minY);
        tag.putFloat("AABBMinZ", (float) aabb.minZ);
        tag.putFloat("AABBMaxX", (float) aabb.maxX);
        tag.putFloat("AABBMaxY", (float) aabb.maxY);
        tag.putFloat("AABBMaxZ", (float) aabb.maxZ);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("AABBMinX")) {
            setCustomAABB(new AABB(
                    tag.getFloat("AABBMinX"),
                    tag.getFloat("AABBMinY"),
                    tag.getFloat("AABBMinZ"),
                    tag.getFloat("AABBMaxX"),
                    tag.getFloat("AABBMaxY"),
                    tag.getFloat("AABBMaxZ")
            ));
        }
    }

    @Override
    public boolean isOnFire() {
        return false;
    }

    @Override
    public @NotNull ParticleOptions getTrailParticle() {
        return ParticleInit.NULL_PARTICLE.get();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (!this.level().isClientSide()) {
            if (result.getEntity() instanceof Player player) {

            }
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {

    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    protected boolean shouldBurn() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();

    }
}