package net.swimmingtuna.lotm.entity;


import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.swimmingtuna.lotm.init.EntityInit;
import net.swimmingtuna.lotm.init.ParticleInit;
import org.jetbrains.annotations.NotNull;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.util.GeckoLibUtil;

public class BlackEntity extends AbstractHurtingProjectile implements GeoEntity {

    private static final EntityDataAccessor<Float> LENGTH = SynchedEntityData.defineId(BlackEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> WIDTH = SynchedEntityData.defineId(BlackEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> HEIGHT = SynchedEntityData.defineId(BlackEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> MAX_LIFE = SynchedEntityData.defineId(BlackEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SPACE = SynchedEntityData.defineId(BlackEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<String> SHAPE = SynchedEntityData.defineId(BlackEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> CUSTOM_YAW = SynchedEntityData.defineId(BlackEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> CUSTOM_PITCH = SynchedEntityData.defineId(BlackEntity.class, EntityDataSerializers.FLOAT);


    public BlackEntity(EntityType<? extends BlackEntity> entityType, Level level) {
        super(entityType, level);
        this.noCulling = true;
        this.blocksBuilding = true;
    }

    public BlackEntity(Level level, LivingEntity shooter, double offsetX, double offsetY, double offsetZ) {
        super(EntityInit.BLACK_ENTITY.get(), shooter, offsetX, offsetY, offsetZ, level);
        this.noCulling = true;
        this.blocksBuilding = true;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(LENGTH, 1.0f);
        this.entityData.define(WIDTH, 1.0f);
        this.entityData.define(HEIGHT, 1.0f);
        this.entityData.define(MAX_LIFE, 100);
        this.entityData.define(SPACE, false);
        this.entityData.define(SHAPE, "CUBE");
        this.entityData.define(CUSTOM_YAW, 0.0f);
        this.entityData.define(CUSTOM_PITCH, 0.0f);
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
        tag.putFloat("Length", this.getLength());
        tag.putFloat("Width", this.getWidth());
        tag.putFloat("Height", this.getHeight());
        tag.putString("Shape", this.getShape());
        tag.putInt("MaxLife", this.getMaxLife());
        tag.putBoolean("Space", this.getSpace());
        tag.putFloat("CustomYaw", this.getCustomYaw());
        tag.putFloat("CustomPitch", this.getCustomPitch());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Length")) {
            this.setLength(tag.getFloat("Length"));
        }
        if (tag.contains("Width")) {
            this.setWidth(tag.getFloat("Width"));
        }
        if (tag.contains("Height")) {
            this.setHeight(tag.getFloat("Height"));
        }
        if (tag.contains("Shape")) {
            this.setShape(tag.getString("Shape"));
        }
        if (tag.contains("MaxLife")) {
            this.setMaxLife(tag.getInt("MaxLife"));
        }
        if (tag.contains("Space")) {
            this.setSpace(tag.getBoolean("Space"));
        }
        if (tag.contains("CustomYaw")) {
            this.setCustomYaw(tag.getFloat("CustomYaw"));
        }
        if (tag.contains("CustomPitch")) {
            this.setCustomPitch(tag.getFloat("CustomPitch"));
        }
    }

    // Getters and Setters for EntityDataAccessors
    public float getLength() {
        return this.entityData.get(LENGTH);
    }

    public void setLength(float length) {
        this.entityData.set(LENGTH, length);
    }

    public float getWidth() {
        return this.entityData.get(WIDTH);
    }

    public void setWidth(float width) {
        this.entityData.set(WIDTH, width);
    }

    public float getHeight() {
        return this.entityData.get(HEIGHT);
    }

    public void setHeight(float height) {
        this.entityData.set(HEIGHT, height);
    }

    public String getShape() {
        return this.entityData.get(SHAPE);
    }

    public void setShape(String shape) {
        this.entityData.set(SHAPE, shape);
    }

    public boolean isCube() {
        return "CUBE".equals(this.getShape());
    }

    public boolean isCone() {
        return "CONE".equals(this.getShape());
    }

    public int getMaxLife() {
        return this.entityData.get(MAX_LIFE);
    }

    public void setMaxLife(int maxLife) {
        this.entityData.set(MAX_LIFE, maxLife);
    }

    public boolean getSpace() {
        return this.entityData.get(SPACE);
    }

    public void setSpace(boolean space) {
        this.entityData.set(SPACE, space);
    }

    public void setCube() {
        this.setShape("CUBE");
    }

    public void setCone() {
        this.setShape("CONE");
    }

    public float getCustomYaw() {
        return this.entityData.get(CUSTOM_YAW);
    }

    public void setCustomYaw(float yaw) {
        this.entityData.set(CUSTOM_YAW, yaw);
    }

    public float getCustomPitch() {
        return this.entityData.get(CUSTOM_PITCH);
    }

    public void setCustomPitch(float pitch) {
        this.entityData.set(CUSTOM_PITCH, pitch);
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
        if (!this.level().isClientSide()) {
            if (this.tickCount >= this.getMaxLife()) {
                this.discard();
            }
        }
    }

    @Override
    public void setDeltaMovement(double pX, double pY, double pZ) {
        return;
    }

    @Override
    public void setDeltaMovement(Vec3 pDeltaMovement) {
        return;
    }

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "controller", 0, this::predicate));
    }

    private PlayState predicate(AnimationState<BlackEntity> animationState) {
        return PlayState.STOP;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}