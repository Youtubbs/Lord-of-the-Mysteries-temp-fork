package net.swimmingtuna.lotm.entity;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.swimmingtuna.lotm.init.EntityInit;
import net.swimmingtuna.lotm.init.ParticleInit;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import org.jetbrains.annotations.NotNull;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class DestructiveWaterDropEntity extends AbstractHurtingProjectile implements GeoEntity {

    private static final EntityDataAccessor<Integer> DAMAGE = SynchedEntityData.defineId(DestructiveWaterDropEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> RADIUS = SynchedEntityData.defineId(DestructiveWaterDropEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MAX_LIFE = SynchedEntityData.defineId(DestructiveWaterDropEntity.class, EntityDataSerializers.INT);

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private static final RawAnimation ORBIT_ANIMATION = RawAnimation.begin().thenLoop("animation.destructivewater.orbit");

    public DestructiveWaterDropEntity(EntityType<? extends DestructiveWaterDropEntity> entityType, Level level) {
        super(entityType, level);
    }

    public DestructiveWaterDropEntity(Level level, LivingEntity shooter, double offsetX, double offsetY, double offsetZ) {
        super(EntityInit.DESTRUCTIVE_WATER_DROP.get(), shooter, offsetX, offsetY, offsetZ, level);
    }

    @Override
    protected float getInertia() {
        return 1.0f;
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
    public void playerTouch(Player pPlayer) {
        if (!this.level().isClientSide()) {
            BeyonderUtil.destroyBlocksInSphereNotHittingOwner(this, this.getOnPos(), this.getRadius(), this.getDamage());
        }
    }

    @Override
    protected void onHit(HitResult pResult) {
        if (!this.level().isClientSide()) {
            BeyonderUtil.destroyBlocksInSphereNotHittingOwner(this, this.getOnPos(), this.getRadius(), this.getDamage());
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (!this.level().isClientSide()) {
            BeyonderUtil.destroyBlocksInSphereNotHittingOwner(this, this.getOnPos(), this.getRadius(), this.getDamage());
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (!this.level().isClientSide()) {
            BeyonderUtil.destroyBlocksInSphereNotHittingOwner(this, this.getOnPos(), this.getRadius(), this.getDamage());
        }
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DAMAGE, 1);
        this.entityData.define(RADIUS, 1);
        this.entityData.define(MAX_LIFE, 300);
    }

    @Override
    protected boolean shouldBurn() {
        return false;
    }

    public int getDamage() {
        return this.entityData.get(DAMAGE);
    }

    public void setDamage(int damage) {
        this.entityData.set(DAMAGE, damage);
    }

    public int getMaxLife() {
        return this.entityData.get(MAX_LIFE);
    }

    public void setMaxLife(int maxLife) {
        this.entityData.set(MAX_LIFE, maxLife);
    }

    public int getRadius() {
        return this.entityData.get(RADIUS);
    }

    public void setRadius(int radius) {
        this.entityData.set(RADIUS, radius);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.tickCount % 20 == 0) {
            if (this.tickCount >= this.getMaxLife()) {
                this.discard();
            }
        }
        if (this.level() instanceof ServerLevel serverLevel) {
            int damage = (int) this.getDamage();
            double xSpawn = this.getX() + BeyonderUtil.getRandomInRange((float) damage);
            double ySpawn = this.getY() + BeyonderUtil.getRandomInRange((float) damage);
            double zSpawn = this.getZ() + BeyonderUtil.getRandomInRange((float) damage);

            for (Entity entity : this.level().getEntitiesOfClass(Entity.class, this.getBoundingBox().inflate(3))) {
                if (entity instanceof DestructiveWaterDropEntity) {
                    continue;
                }
                if (!(entity instanceof LivingEntity) && entity.getBoundingBox().getSize() <= this.getDamage()) {
                    entity.discard();
                    this.discard();
                    BeyonderUtil.destroyBlocksInSphereNotHittingOwner(this, this.getOnPos(), this.getRadius(), this.getDamage());
                }
                if (entity instanceof LivingEntity) {
                    BeyonderUtil.destroyBlocksInSphereNotHittingOwner(this, this.getOnPos(), this.getRadius(), this.getDamage());
                }
            }
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "orbit_controller", 0, this::animationPredicate));
    }

    private PlayState animationPredicate(AnimationState<DestructiveWaterDropEntity> state) {
        state.getController().setAnimation(ORBIT_ANIMATION);
        return PlayState.CONTINUE;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}