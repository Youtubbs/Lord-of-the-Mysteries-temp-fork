package net.swimmingtuna.lotm.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.swimmingtuna.lotm.caps.BeyonderHolder;
import net.swimmingtuna.lotm.caps.BeyonderHolderAttacher;
import net.swimmingtuna.lotm.init.EntityInit;
import net.swimmingtuna.lotm.init.ItemInit;
import net.swimmingtuna.lotm.init.ParticleInit;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import net.swimmingtuna.lotm.util.SMath;
import org.jetbrains.annotations.NotNull;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;
import virtuoel.pehkui.api.ScaleData;
import virtuoel.pehkui.api.ScaleTypes;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class WindBladeEntity extends AbstractHurtingProjectile implements GeoEntity {
    private static final EntityDataAccessor<Boolean> DATA_DANGEROUS = SynchedEntityData.defineId(WindBladeEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_LIFE_COUNT = SynchedEntityData.defineId(WindBladeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MAX_LIFE = SynchedEntityData.defineId(WindBladeEntity.class, EntityDataSerializers.INT);
    private static final List<Block> EXCLUDED_BLOCKS = List.of(Blocks.BEDROCK, Blocks.OBSIDIAN);
    private static final EntityDataAccessor<Float> DATA_ROLL = SynchedEntityData.defineId(WindBladeEntity.class, EntityDataSerializers.FLOAT);

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    // Track entities that have already been hit to avoid multiple hits
    private final Set<Integer> hitEntities = new HashSet<>();

    public WindBladeEntity(EntityType<? extends WindBladeEntity> entityType, Level level) {
        super(entityType, level);
    }

    public WindBladeEntity(Level level, LivingEntity shooter, double offsetX, double offsetY, double offsetZ) {
        super(EntityInit.WIND_BLADE_ENTITY.get(), shooter, offsetX, offsetY, offsetZ, level);
    }


    public static void testShoot(LivingEntity player) {
        if (player.level().isClientSide()) {
            return;
        }
        Vec3 direction = player.getViewVector(1.0f);
        Vec3 velocity = direction.scale(3.0);
        Vec3 lookVec = player.getLookAngle();
        WindBladeEntity windBladeEntity = new WindBladeEntity(player.level(), player, velocity.x(), velocity.y(), velocity.z());
        windBladeEntity.shoot(lookVec.x, lookVec.y, lookVec.z, 2.0f, 0.1f);
        windBladeEntity.hurtMarked = true;
        int x = (int) (float) BeyonderUtil.getDamage(player).get(ItemInit.WIND_MANIPULATION_BLADE.get());
        if (!windBladeEntity.level().isClientSide()) {
            ScaleData scaleData = ScaleTypes.BASE.getScaleData(windBladeEntity);
            scaleData.setScale(x);
            scaleData.markForSync(true);
        }
        windBladeEntity.setRoll(player.getRandom().nextFloat() * 120f - 60f);
        player.level().addFreshEntity(windBladeEntity);
    }

    @Override
    protected float getInertia() {
        return 1.0F;
    }

    @Override
    public boolean isOnFire() {
        return false;
    }

    // Handle entity hit logic
    private void handleEntityHit(LivingEntity entity) {
        if (this.level().isClientSide() || this.getOwner() == null) {
            return;
        }

        if (hitEntities.contains(entity.getId())) {
            return;
        }

        if (this.getOwner() instanceof LivingEntity owner && entity != owner) {
            int currentLifeCount = this.entityData.get(DATA_LIFE_COUNT);
            int decrease = (BeyonderUtil.getSequence(owner) * 9) + 30;
            currentLifeCount = currentLifeCount - decrease;
            if (this.getMaxLife() == 100) {
                entity.invulnerableTime = 1;
                entity.hurtTime = 1;
                entity.hurtDuration = 1;
            }
            if (this.getOwner() == null) {
                entity.hurt(BeyonderUtil.genericSource(this, entity), (float) currentLifeCount / 10);
            } else {
                entity.hurt(BeyonderUtil.genericSource(this.getOwner(), entity), (float) currentLifeCount / 10);
            }
            this.entityData.set(DATA_LIFE_COUNT, currentLifeCount);
            hitEntities.add(entity.getId());
            if (currentLifeCount <= 0) {
                this.discard();
            }
        }
    }

    private void handleBlockHit(BlockPos block) {
        if (this.level().isClientSide) {
            return;
        }

        BeyonderUtil.destroyBlocksInSphereNotHittingOwner(this, block, Math.max(2,BeyonderUtil.getScale(this) / 2), 0);
    }

    @Override
    public @NotNull ParticleOptions getTrailParticle() {
        return ParticleInit.NULL_PARTICLE.get();
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_DANGEROUS, true);
        this.entityData.define(DATA_LIFE_COUNT, 400);
        this.entityData.define(DATA_ROLL, 0f);
        this.entityData.define(MAX_LIFE, 240);
    }

    public float getRoll() {
        return this.entityData.get(DATA_ROLL);
    }

    public void setRoll(float roll) {
        this.entityData.set(DATA_ROLL, roll);
    }

    public int getMaxLife() {
        return this.entityData.get(MAX_LIFE);
    }

    public void setMaxLife(int maxLife) {
        this.entityData.set(MAX_LIFE, maxLife);
    }

    public boolean isDangerous() {
        return this.entityData.get(DATA_DANGEROUS);
    }

    @Override
    protected boolean shouldBurn() {
        return false;
    }

    @Override
    public void shoot(double x, double y, double z, float velocity, float inaccuracy) {
        Vec3 vector3d = (new Vec3(x, y, z)).normalize().add(this.random.nextGaussian() * (double) 0.0075F * (double) inaccuracy, this.random.nextGaussian() * (double) 0.0075F * (double) inaccuracy, this.random.nextGaussian() * (double) 0.0075F * (double) inaccuracy).scale(velocity);
        this.setDeltaMovement(vector3d);
        float f = (float) Math.sqrt(SMath.getHorizontalDistanceSqr(vector3d));
        this.setYRot((float) (Mth.atan2(vector3d.x, vector3d.z) * (double) (180F / (float) Math.PI)));
        this.setXRot((float) (Mth.atan2(vector3d.y, f) * (double) (180F / (float) Math.PI)));
        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
    }

    @Override
    public void tick() {
        super.tick();

        Vec3 motion = this.getDeltaMovement();
        if (!motion.equals(Vec3.ZERO)) {
            float yaw = (float)(Mth.atan2(motion.x, motion.z) * (180F / Math.PI));
            float pitch = (float)(Mth.atan2(motion.y, Math.sqrt(motion.x * motion.x + motion.z * motion.z)) * (180F / Math.PI));

            this.setYRot(yaw);
            this.setXRot(pitch);
            this.yRotO = yaw;
            this.xRotO = pitch;
        }

        if (this.tickCount % 20 == 0) {
            if (this.tickCount >= this.getMaxLife()) {
                this.discard();
                return;
            }
        }

        if (this.level().isClientSide()) {
            return;
        }
        if (this.getOwner() == null) {
            return;
        }
        float scale = BeyonderUtil.getScale(this);
        AABB expandedBox = this.getBoundingBox().inflate(scale * 1.2);
        List<LivingEntity> nearbyEntities = this.level().getEntitiesOfClass(LivingEntity.class, expandedBox, entity -> entity != this.getOwner() && entity.isAlive());
        for (LivingEntity entity : nearbyEntities) {
            handleEntityHit(entity);
        }
        int minX = Mth.floor(expandedBox.minX);
        int minY = Mth.floor(expandedBox.minY);
        int minZ = Mth.floor(expandedBox.minZ);
        int maxX = Mth.ceil(expandedBox.maxX);
        int maxY = Mth.ceil(expandedBox.maxY);
        int maxZ = Mth.ceil(expandedBox.maxZ);
        boolean hitBlock = false;
        for (int x = minX; x <= maxX && !hitBlock; x++) {
            for (int y = minY; y <= maxY && !hitBlock; y++) {
                for (int z = minZ; z <= maxZ && !hitBlock; z++) {
                    Block block = this.level().getBlockState(new net.minecraft.core.BlockPos(x, y, z)).getBlock();
                    if (block != Blocks.AIR && block != Blocks.CAVE_AIR && block != Blocks.VOID_AIR) {
                        handleBlockHit(this.getOnPos());
                        hitBlock = true;
                    }
                }
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Dangerous", this.entityData.get(DATA_DANGEROUS));
        tag.putInt("LifeCount", this.entityData.get(DATA_LIFE_COUNT));
        tag.putInt("MaxLife", this.entityData.get(MAX_LIFE));
        tag.putFloat("Roll", this.entityData.get(DATA_ROLL));

        // Save hit entities
        int[] hitEntityArray = hitEntities.stream().mapToInt(Integer::intValue).toArray();
        tag.putIntArray("HitEntities", hitEntityArray);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);

        if (tag.contains("Dangerous")) {
            this.entityData.set(DATA_DANGEROUS, tag.getBoolean("Dangerous"));
        }
        if (tag.contains("LifeCount")) {
            this.entityData.set(DATA_LIFE_COUNT, tag.getInt("LifeCount"));
        }
        if (tag.contains("MaxLife")) {
            this.entityData.set(MAX_LIFE, tag.getInt("MaxLife"));
        }
        if (tag.contains("Roll")) {
            this.entityData.set(DATA_ROLL, tag.getFloat("Roll"));
        }

        // Load hit entities
        if (tag.contains("HitEntities")) {
            int[] hitEntityArray = tag.getIntArray("HitEntities");
            hitEntities.clear();
            for (int id : hitEntityArray) {
                hitEntities.add(id);
            }
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "controller", 0, this::predicate));
    }

    private PlayState predicate(AnimationState<WindBladeEntity> animationState) {
        AnimationController<WindBladeEntity> controller = animationState.getController();
        return PlayState.CONTINUE;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}