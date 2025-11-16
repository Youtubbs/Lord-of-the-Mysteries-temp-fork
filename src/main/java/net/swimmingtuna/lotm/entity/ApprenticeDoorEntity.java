package net.swimmingtuna.lotm.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.swimmingtuna.lotm.capabilities.concealed_data.CONCEALMENT_TYPES;
import net.swimmingtuna.lotm.capabilities.concealed_data.ConcealedUtils;
import net.swimmingtuna.lotm.capabilities.concealed_space.ConcealedSpaceUtils;
import net.swimmingtuna.lotm.capabilities.sealed_data.SealedUtils;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EFunctions;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EventManager;
import net.swimmingtuna.lotm.init.BlockInit;
import net.swimmingtuna.lotm.init.EntityInit;
import net.swimmingtuna.lotm.init.ItemInit;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import net.swimmingtuna.lotm.util.CustomEntityDataSerializers;
import net.swimmingtuna.lotm.world.worldgen.dimension.DimensionInit;
import org.jetbrains.annotations.NotNull;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Random;
import java.util.UUID;

public class ApprenticeDoorEntity extends Entity implements GeoEntity {
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    public enum DoorMode {
        TELEPORT_ONLY,
        DOOR_MIRAGE,
        EXILE,
        CONCEALED_SPACE,
        MAZE,
        STARFALL,
        BLACKHOLE,
        GAMMARAY
    }

    public enum DoorAnimationKind {
        BEHIND,
        BELLOW,
        FADE_IN
    }

    private static final EntityDataAccessor<Float> PITCH = SynchedEntityData.defineId(ApprenticeDoorEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<DoorMode> DOOR_MODE = SynchedEntityData.defineId(ApprenticeDoorEntity.class, CustomEntityDataSerializers.DOOR_MODE);
    private static final EntityDataAccessor<DoorAnimationKind> DOOR_ANIMATION_KIND = SynchedEntityData.defineId(ApprenticeDoorEntity.class, CustomEntityDataSerializers.DOOR_ANIMATION_KIND);
    private static final EntityDataAccessor<Boolean> HAS_PLAYED_ANIMATION = SynchedEntityData.defineId(ApprenticeDoorEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> IS_DYING = SynchedEntityData.defineId(ApprenticeDoorEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> FREE_TO_USE = SynchedEntityData.defineId(ApprenticeDoorEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> SEQUENCE = SynchedEntityData.defineId(ApprenticeDoorEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(ApprenticeDoorEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FULL_LIFE = SynchedEntityData.defineId(ApprenticeDoorEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> YAW = SynchedEntityData.defineId(ApprenticeDoorEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> IS_ENTERING_CONCEALED_SPACE = SynchedEntityData.defineId(ApprenticeDoorEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> X = SynchedEntityData.defineId(ApprenticeDoorEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> Y = SynchedEntityData.defineId(ApprenticeDoorEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> Z = SynchedEntityData.defineId(ApprenticeDoorEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<String> DESTINATION = SynchedEntityData.defineId(ApprenticeDoorEntity.class, EntityDataSerializers.STRING);

    private UUID creator;
    private UUID sealUUID;

    public ApprenticeDoorEntity(EntityType<?> pEntityType, Level pLevel) {
        super(pEntityType, pLevel);
    }

    //Concealed Spaces
    public ApprenticeDoorEntity(Level level, UUID creator, int sequence, int life, float yaw, float x, float y, float z, boolean isEntering, Level dimensionDestination, DoorAnimationKind animationKind) {
        this(EntityInit.APPRENTICE_DOOR_ENTITY.get(), level);
        this.entityData.set(DOOR_MODE, DoorMode.CONCEALED_SPACE);
        this.entityData.set(DOOR_ANIMATION_KIND, animationKind);
        this.entityData.set(SEQUENCE, sequence);
        this.entityData.set(LIFE, life);
        this.entityData.set(FULL_LIFE, life);
        this.entityData.set(YAW, yaw);
        this.entityData.set(X, x);
        this.entityData.set(Y, y);
        this.entityData.set(Z, z);
        this.entityData.set(IS_ENTERING_CONCEALED_SPACE, isEntering);
        this.entityData.set(DESTINATION, dimensionDestination.dimension().location().toString());

        this.creator = creator;
    }

    //Maze
    public ApprenticeDoorEntity(Level level, UUID creator, UUID sealUUID, int sequence, float yaw, float x, float y, float z, Level dimensionDestination) {
        this(EntityInit.APPRENTICE_DOOR_ENTITY.get(), level);
        this.entityData.set(DOOR_MODE, DoorMode.MAZE);
        this.entityData.set(DOOR_ANIMATION_KIND, DoorAnimationKind.FADE_IN);
        this.entityData.set(SEQUENCE, sequence);
        this.entityData.set(LIFE, 10);
        this.entityData.set(FULL_LIFE, 10);
        this.entityData.set(YAW, yaw);
        this.entityData.set(X, x);
        this.entityData.set(Y, y);
        this.entityData.set(Z, z);
        this.entityData.set(DESTINATION, dimensionDestination.dimension().location().toString());

        this.creator = creator;
        this.sealUUID = sealUUID;
    }

    //Teleport only
    public ApprenticeDoorEntity(Level level, LivingEntity creator, int sequence, int life, float yaw, float x, float y, float z, Level dimensionDestination, DoorAnimationKind animationKind) {
        this(EntityInit.APPRENTICE_DOOR_ENTITY.get(), level);
        this.entityData.set(DOOR_MODE, DoorMode.TELEPORT_ONLY);
        this.entityData.set(DOOR_ANIMATION_KIND, animationKind);
        this.entityData.set(SEQUENCE, sequence);
        this.entityData.set(LIFE, life);
        this.entityData.set(FULL_LIFE, life);
        this.entityData.set(YAW, yaw);
        this.entityData.set(X, x);
        this.entityData.set(Y, y);
        this.entityData.set(Z, z);
        this.entityData.set(DESTINATION, dimensionDestination.dimension().location().toString());

        this.creator = creator.getUUID();
    }

    //Door mirage
    public ApprenticeDoorEntity(Level level, LivingEntity target, int sequence, float yaw, float x, float y, float z) {
        this(EntityInit.APPRENTICE_DOOR_ENTITY.get(), level);
        this.entityData.set(DOOR_MODE, DoorMode.DOOR_MIRAGE);
        this.entityData.set(DOOR_ANIMATION_KIND, DoorAnimationKind.FADE_IN);
        this.entityData.set(SEQUENCE, sequence);
        this.entityData.set(LIFE, 30);
        this.entityData.set(FULL_LIFE, 30);
        this.entityData.set(YAW, yaw);
        this.entityData.set(X, x);
        this.entityData.set(Y, y);
        this.entityData.set(Z, z);
        this.entityData.set(DESTINATION, level.dimension().location().toString());

        this.creator = target.getUUID();
    }

    //Exile
    public ApprenticeDoorEntity(Level level, LivingEntity creator, float yaw, int life) {
        this(EntityInit.APPRENTICE_DOOR_ENTITY.get(), level);
        this.entityData.set(DOOR_MODE, DoorMode.EXILE);
        this.entityData.set(DOOR_ANIMATION_KIND, DoorAnimationKind.FADE_IN);
        this.entityData.set(SEQUENCE, BeyonderUtil.getSequence(creator));
        this.entityData.set(LIFE, life);
        this.entityData.set(FULL_LIFE, life);
        this.entityData.set(YAW, yaw);
        this.creator = creator.getUUID();
    }

    //Starfall
    public ApprenticeDoorEntity(LivingEntity creator, Level level, float yaw, float pitch, int life) {
        this(EntityInit.APPRENTICE_DOOR_ENTITY.get(), level);
        this.entityData.set(DOOR_MODE, DoorMode.STARFALL);
        this.entityData.set(DOOR_ANIMATION_KIND, DoorAnimationKind.FADE_IN);
        this.entityData.set(SEQUENCE, BeyonderUtil.getSequence(creator));
        this.entityData.set(LIFE, life);
        this.entityData.set(FULL_LIFE, life);
        this.entityData.set(YAW, yaw);
        this.entityData.set(PITCH, pitch);
        this.creator = creator.getUUID();
    }

    //Black Hole
    public ApprenticeDoorEntity(LivingEntity creator, int life, Level level, float yaw, float pitch) {
        this(EntityInit.APPRENTICE_DOOR_ENTITY.get(), level);
        this.entityData.set(DOOR_MODE, DoorMode.BLACKHOLE);
        this.entityData.set(DOOR_ANIMATION_KIND, DoorAnimationKind.FADE_IN);
        this.entityData.set(SEQUENCE, BeyonderUtil.getSequence(creator));
        this.entityData.set(LIFE, life);
        this.entityData.set(FULL_LIFE, life);
        this.entityData.set(YAW, yaw);
        this.entityData.set(PITCH, pitch);
        this.creator = creator.getUUID();
    }

    //Gamma Ray
    public ApprenticeDoorEntity(Level level, LivingEntity creator, int life, float yaw, float pitch) {
        this(EntityInit.APPRENTICE_DOOR_ENTITY.get(), level);
        this.entityData.set(DOOR_MODE, DoorMode.GAMMARAY);
        this.entityData.set(DOOR_ANIMATION_KIND, DoorAnimationKind.FADE_IN);
        this.entityData.set(SEQUENCE, BeyonderUtil.getSequence(creator));
        this.entityData.set(LIFE, life);
        this.entityData.set(FULL_LIFE, life);
        this.entityData.set(YAW, yaw);
        this.entityData.set(PITCH, pitch);
        this.creator = creator.getUUID();
    }


    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide()) {
            if (getDoorMode() == DoorMode.STARFALL) {
                if (this.tickCount == 1) {
                    this.getPersistentData().putInt("apprenticeDoorTeleportX", (int) this.getX());
                    this.getPersistentData().putInt("apprenticeDoorTeleportY", (int) this.getY());
                    this.getPersistentData().putInt("apprenticeDoorTeleportZ", (int) this.getZ());
                }
                if (this.tickCount > 1) {
                    int x = this.getPersistentData().getInt("apprenticeDoorTeleportX");
                    int y = this.getPersistentData().getInt("apprenticeDoorTeleportY");
                    int z = this.getPersistentData().getInt("apprenticeDoorTeleportZ");
                    this.teleportTo(x, y, z);
                }
                handleLife();
            }
            if (getDoorMode() == DoorMode.BLACKHOLE || getDoorMode() == DoorMode.GAMMARAY) {
                handleLife();
            }
            if (getDoorMode() == DoorMode.TELEPORT_ONLY) {
                if (!this.level().isClientSide) {
                    handleLife();
                    if (BeyonderUtil.isEntityColliding(this, this.level(), 1.0)) {
                        LivingEntity entity = BeyonderUtil.checkLivingEntityCollision(this, this.level(), 1.0);
                        if (entity != null && entity.isShiftKeyDown()) teleport(entity);
                    }
                }
            }
            if (getDoorMode() == DoorMode.CONCEALED_SPACE) {
                if (!this.level().isClientSide) {
                    handleLife();
                    if (BeyonderUtil.isEntityColliding(this, this.level(), 1.0)) {
                        LivingEntity entity = BeyonderUtil.checkLivingEntityCollision(this, this.level(), 1.0);
                        if (entity != null && entity.isShiftKeyDown()) {
                            teleport(entity);
                        }
                    }
                }
            }

            if (getDoorMode() == DoorMode.DOOR_MIRAGE) {
                if (!this.level().isClientSide) {
                    handleLife();
                    LivingEntity target = getCreator();
                    if (target != null) {
                    target.getPersistentData().putDouble("xDoorMirageStuck", this.getX());
                    target.getPersistentData().putDouble("yDoorMirageStuck", this.getY());
                    target.getPersistentData().putDouble("zDoorMirageStuck", this.getZ());
                    teleport(target);
                    }
                }
            }
            if (!this.level().isClientSide()) {
                if (getDoorMode() == DoorMode.EXILE && getCreator() != null) {
                    handleLife();
                    int chunkRadius = 5;
                    ChunkPos centerChunk = new ChunkPos(this.blockPosition());
                    if (this.level() instanceof ServerLevel serverLevel) {
                        for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
                            for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
                                ChunkPos chunkPos = new ChunkPos(centerChunk.x + dx, centerChunk.z + dz);
                                serverLevel.getChunkSource().addRegionTicket(TicketType.PLAYER, chunkPos, 3, chunkPos);
                            }
                        }
                    }
                    for (LivingEntity livingEntity : BeyonderUtil.getNonAlliesNearby(getCreator(), BeyonderUtil.getDamage(getCreator(), ItemInit.EXILE.get()))) {
                        if (BeyonderUtil.isCreative(livingEntity)) {
                            continue;
                        }
                        double x = this.getX() - livingEntity.getX();
                        double y = this.getY() - livingEntity.getY();
                        double z = this.getZ() - livingEntity.getZ();
                        double magnitude = Math.sqrt(x * x + y * y + z * z);
                        livingEntity.setDeltaMovement(x / magnitude * 2, y / magnitude * 2, z / magnitude * 2);
                        livingEntity.hurtMarked = true;
                    }
                    for (LivingEntity livingEntity : this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(2))) {
                        if (livingEntity.getPersistentData().getInt("shouldntExileWithDoor") == 0) {
                            double x = livingEntity.getX();
                            EventManager.addToRegularLoop(livingEntity, EFunctions.EXILE.get());
                            double z = livingEntity.getZ();
                            double surfaceY = BeyonderUtil.findSurfaceY(livingEntity, x, z, DimensionInit.EXILED_DIMENSION_LEVEL_KEY);
                            CompoundTag tag = livingEntity.getPersistentData();
                            tag.putInt("exileDoorX", (int) x);
                            tag.putInt("exileDoorY", (int) livingEntity.getY());
                            tag.putInt("exileDoorZ", (int) z);
                            tag.putInt("exileDoorTimer", 400);
                            tag.putString("exileDoorDimension", livingEntity.level().dimension().location().toString());
                            if (livingEntity instanceof Player player) {
                                if (surfaceY != -1) {
                                    BeyonderUtil.teleportEntity(player, DimensionInit.EXILED_DIMENSION_LEVEL_KEY.location(), x, surfaceY, z);
                                }
                            } else {
                                Random random = new Random();
                                livingEntity.getPersistentData().putInt("exileDoorMob", random.nextInt(3));
                                livingEntity.teleportTo(0, livingEntity.getY() + 110, 0);
                                BeyonderUtil.applyStun(livingEntity, 400);
                            }
                        }
                    }
                } else if (getCreator() == null && getDoorMode() == DoorMode.EXILE) {
                    this.delete();
                }
            }
            if (getDoorMode() == DoorMode.MAZE) {
                if (BeyonderUtil.isEntityColliding(this, this.level(), 1.0)) {
                    LivingEntity entity = BeyonderUtil.checkLivingEntityCollision(this, this.level(), 1.0);
                    if (entity != null && entity.isShiftKeyDown()) {
                        teleport(entity);
                    }
                }
                if (!this.level().getBlockState(new BlockPos(this.getBlockX(), this.getBlockY() - 1, this.getBlockZ())).getBlock().equals(BlockInit.VOID_BLOCK.get())) {
                    delete();
                }
            }
        }
    }

    public boolean getEnterConcealedSpace() {
        return this.entityData.get(IS_ENTERING_CONCEALED_SPACE);
    }

    public DoorMode getDoorMode() {
        return this.entityData.get(DOOR_MODE);
    }

    public void setYaw(float yaw) {
        this.entityData.set(YAW, yaw);
    }

    public UUID getSealUUID() {
        return this.sealUUID;
    }


    public DoorAnimationKind getAnimationKind() {
        return this.entityData.get(DOOR_ANIMATION_KIND);
    }

    public boolean isFreeToUse() {
        return this.entityData.get(FREE_TO_USE);
    }


    public int getLife() {
        return this.entityData.get(LIFE);
    }

    public int getFullLife() {
        return this.entityData.get(FULL_LIFE);
    }

    public LivingEntity getCreator() {
        if (this.creator == null) return null;

        if (!this.level().isClientSide()) {
            MinecraftServer server = this.level().getServer();
            if (server != null) {
                Entity player = server.getPlayerList().getPlayer(this.creator);
                if (player instanceof LivingEntity living) {
                    return living;
                }

                for (ServerLevel world : server.getAllLevels()) {
                    Entity e = world.getEntity(this.creator);
                    if (e instanceof LivingEntity living) {
                        return living;
                    }
                }
            }
        }
        return null;
    }

    public int getSequence() {
        return this.entityData.get(SEQUENCE);
    }

    public float getTeleportX() {
        return this.entityData.get(X);
    }

    public float getTeleportY() {
        return this.entityData.get(Y);
    }

    public float getTeleportZ() {
        return this.entityData.get(Z);
    }

    public float getPitch() {
        return this.entityData.get(PITCH);
    }

    public void setPitch(float pitch) {
        this.entityData.set(PITCH, pitch);
    }

    public Level getDimensionDestination() {
        ResourceLocation location = new ResourceLocation(this.entityData.get(DESTINATION));
        ResourceKey<Level> dimensionKey = ResourceKey.create(Registries.DIMENSION, location);
        MinecraftServer server = this.getServer();
        return server.getLevel(dimensionKey);
    }

    public float getYaw() {
        return this.entityData.get(YAW);
    }

    public void delete() {
        this.remove(RemovalReason.DISCARDED);
    }

    private void handleLife() {
        int life = getLife();
        if (getDoorMode() == DoorMode.GAMMARAY) {
            if (!this.level().isClientSide()) {
                this.setPos(this.getX(), this.getY(), this.getZ());
                this.hasImpulse = true;
            }
            this.getPersistentData().putInt("ignoreShouldntRender", 10);
            //max life is 340
            CompoundTag tag = this.getPersistentData();
            int x = tag.getInt("gammaRayTargetX");
            int y = tag.getInt("gammaRayTargetY");
            int z = tag.getInt("gammaRayTargetZ");
            if (this.tickCount == 20) {
                BlackSphereEntity blackSphereEntity = new BlackSphereEntity(EntityInit.BLACK_SPHERE_ENTITY.get(), this.level());
                if (this.creator != null) {
                    blackSphereEntity.setOwner(this.getCreator());
                }
                blackSphereEntity.setTargetX(x);
                blackSphereEntity.setTargetY(y);
                blackSphereEntity.setTargetZ(z);
                blackSphereEntity.teleportTo(this.getX(), this.getY(), this.getZ());
                this.level().addFreshEntity(blackSphereEntity);
                this.delete();
                this.discard();
            }
        }
        if (getDoorMode() == DoorMode.BLACKHOLE) {
            int doorConsumedCount = this.getPersistentData().getInt("doorConsumedCount");
            int damage = Math.max(2, this.getPersistentData().getInt("doorLayeringDamage"));
            if (doorConsumedCount >= 60) {
                BlackHoleEntity blackHoleEntity = new BlackHoleEntity(EntityInit.BLACK_HOLE_ENTITY.get(), this.level());
                blackHoleEntity.teleportTo(this.getX(), this.getY(), this.getZ());
                BeyonderUtil.setTargetScale(blackHoleEntity, damage);
                if (this.creator != null) {
                    blackHoleEntity.setOwner(this.getCreator());
                }
                this.level().addFreshEntity(blackHoleEntity);
                this.discard();
            }
            int removedCount = 0;
            for (ApprenticeDoorEntity apprenticeDoor : this.level().getEntitiesOfClass(ApprenticeDoorEntity.class, this.getBoundingBox().inflate(25))) {
                if (removedCount >= 3) {
                    break;
                }
                if (!apprenticeDoor.getPersistentData().getBoolean("countedForDoorLayering")) {
                    apprenticeDoor.getPersistentData().putBoolean("countedForDoorLayering", true);
                    removedCount++;
                }
            }
            this.getPersistentData().putInt("doorConsumedCount", doorConsumedCount + removedCount);
        }
        if (getDoorMode() == DoorMode.STARFALL) {
            boolean x = this.getPersistentData().getBoolean("largeStarfall");
            int targetX = 0;
            int targetY = 0;
            int targetZ = 0;
            if (!x) {
                if (this.creator != null) {
                    LivingEntity owner = BeyonderUtil.getLivingEntityFromUUID(this.level(), this.creator);
                    if (owner != null) {
                        owner.getPersistentData().putInt("starfallEntitySearch", 20);
                    }
                }
                if (this.tickCount % 20 == 0 && this.tickCount != 0) {
                    StarfallEntity starfall = new StarfallEntity(EntityInit.STARFALL_ENTITY.get(), this.level());
                    starfall.setRotatePitch((int) BeyonderUtil.getRandomInRange(10));
                    starfall.setRotateYaw((int) BeyonderUtil.getRandomInRange(10));
                    float yaw = this.entityData.get(YAW);
                    float pitch = this.entityData.get(PITCH);
                    Vec3 directionVec;
                    if (this.creator != null) {
                        LivingEntity owner = BeyonderUtil.getLivingEntityFromUUID(this.level(), this.creator);
                        if (owner != null) {
                            int ownerX = owner.getPersistentData().getInt("starfallEntitySearchX");
                            int ownerY = owner.getPersistentData().getInt("starfallEntitySearchY");
                            int ownerZ = owner.getPersistentData().getInt("starfallEntitySearchZ");
                            Vec3 newDir = null;
                            if (ownerX != 0 || ownerY != 0 || ownerZ != 0) {
                                targetX = ownerX;
                                targetY = ownerY;
                                targetZ = ownerZ;
                                newDir = new Vec3(targetX, targetY, targetZ);
                            }

                            Vec3 lookDirection = owner.getLookAngle().normalize();
                            Vec3 ownerPosition = owner.position();
                            Vec3 targetPosition = ownerPosition.add(lookDirection.scale(500.0));

                            if (newDir != null) {
                                targetPosition = newDir;
                            }
                            Vec3 spawnPos = new Vec3(this.getX(), this.getY(), this.getZ());
                            directionVec = targetPosition.subtract(spawnPos).normalize();
                        } else {
                            directionVec = Vec3.directionFromRotation(pitch, yaw);
                        }
                    } else {
                        directionVec = Vec3.directionFromRotation(pitch, yaw);
                    }

                    double dirX = directionVec.x;
                    double dirY = directionVec.y;
                    double dirZ = directionVec.z;
                    double spawnX = this.getX() + dirX * 5.0;
                    double spawnY = this.getY() + dirY * 5.0;
                    double spawnZ = this.getZ() + dirZ * 5.0;
                    starfall.teleportTo(spawnX, spawnY, spawnZ);
                    BeyonderUtil.setScale(starfall, BeyonderUtil.getRandomInRange(4));
                    if (this.creator != null) {
                        LivingEntity owner = BeyonderUtil.getLivingEntityFromUUID(this.level(), this.creator);
                        if (owner != null) {
                            starfall.setOwner(owner);
                        }
                    }
                    double speed = 10.0;
                    starfall.setMaxLife(140);
                    starfall.setRandomColor();
                    starfall.setDeltaMovement(dirX * speed, dirY * speed, dirZ * speed);
                    starfall.hurtMarked = true;
                    this.level().addFreshEntity(starfall);
                }
            } else {
                if (this.tickCount == 70) {
                    StarfallEntity starfall = new StarfallEntity(EntityInit.STARFALL_ENTITY.get(), this.level());
                    starfall.setRotatePitch((int) BeyonderUtil.getRandomInRange(10));
                    starfall.setRotateYaw((int) BeyonderUtil.getRandomInRange(10));
                    float yaw = this.entityData.get(YAW);
                    float pitch = this.entityData.get(PITCH);
                    Vec3 directionVec;

                    if (this.creator != null) {
                        LivingEntity owner = BeyonderUtil.getLivingEntityFromUUID(this.level(), this.creator);
                        if (owner != null) {
                            int ownerX = owner.getPersistentData().getInt("starfallEntitySearchX");
                            int ownerY = owner.getPersistentData().getInt("starfallEntitySearchY");
                            int ownerZ = owner.getPersistentData().getInt("starfallEntitySearchZ");
                            Vec3 newDir = null;
                            if (ownerX != 0 || ownerY != 0 || ownerZ != 0) {
                                targetX = ownerX;
                                targetY = ownerY;
                                targetZ = ownerZ;
                                newDir = new Vec3(targetX, targetY, targetZ);
                            }

                            Vec3 lookDirection = owner.getLookAngle().normalize();
                            Vec3 ownerPosition = owner.position();
                            Vec3 targetPosition = ownerPosition.add(lookDirection.scale(500.0));

                            if (newDir != null) {
                                targetPosition = newDir;
                            }
                            Vec3 spawnPos = new Vec3(this.getX(), this.getY(), this.getZ());
                            directionVec = targetPosition.subtract(spawnPos).normalize();
                        } else {
                            directionVec = Vec3.directionFromRotation(pitch, yaw);
                        }
                    } else {
                        directionVec = Vec3.directionFromRotation(pitch, yaw);
                    }

                    double dirX = directionVec.x;
                    double dirY = directionVec.y;
                    double dirZ = directionVec.z;
                    double spawnX = this.getX() + dirX * 5.0;
                    double spawnY = this.getY() + dirY * 5.0;
                    double spawnZ = this.getZ() + dirZ * 5.0;
                    starfall.teleportTo(spawnX, spawnY, spawnZ);
                    BeyonderUtil.setScale(starfall, 10);
                    double speed = 8.0;
                    if (this.creator != null) {
                        LivingEntity owner = BeyonderUtil.getLivingEntityFromUUID(this.level(), this.creator);
                        if (owner != null) {
                            starfall.setOwner(owner);
                        }
                    }
                    starfall.setMaxLife(160);
                    starfall.setColorMode(StarfallEntity.ColorMode.YELLOW);
                    starfall.setDeltaMovement(dirX * speed, dirY * speed, dirZ * speed);
                    starfall.hurtMarked = true;
                    this.level().addFreshEntity(starfall);
                }
            }
            if (this.tickCount >= 75) {
                this.discard();
            }
        }
        if (getDoorMode() == DoorMode.TELEPORT_ONLY) {
            if (life < getFullLife() - 30) {
                this.entityData.set(HAS_PLAYED_ANIMATION, true);
                this.entityData.set(FREE_TO_USE, true);
            } else {
                this.entityData.set(HAS_PLAYED_ANIMATION, false);
                this.entityData.set(FREE_TO_USE, false);
            }

            if (life > 0) {
                if (life <= 30) {
                    this.entityData.set(IS_DYING, true);
                    this.entityData.set(FREE_TO_USE, false);
                }
                this.entityData.set(LIFE, life - 1);
            } else {
                delete();
            }
        }

        if (getDoorMode() == DoorMode.DOOR_MIRAGE) {
            if (life > 15) {
                this.entityData.set(HAS_PLAYED_ANIMATION, false);
                this.entityData.set(FREE_TO_USE, false);
            } else {
                this.entityData.set(HAS_PLAYED_ANIMATION, true);
                this.entityData.set(IS_DYING, true);
                this.entityData.set(FREE_TO_USE, true);
            }
            if (life > 0) this.entityData.set(LIFE, life - 1);
            else delete();
        }
        if (getDoorMode() == DoorMode.EXILE) {
            if (life < getFullLife() - 30) {
                this.entityData.set(HAS_PLAYED_ANIMATION, true);
                this.entityData.set(FREE_TO_USE, true);
            } else {
                this.entityData.set(HAS_PLAYED_ANIMATION, false);
                this.entityData.set(FREE_TO_USE, false);
            }

            if (life > 0) {
                if (life <= 30) {
                    this.entityData.set(IS_DYING, true);
                    this.entityData.set(FREE_TO_USE, false);
                }
                this.entityData.set(LIFE, life - 1);
            } else {
                delete();
            }
        }
        if (getDoorMode() == DoorMode.CONCEALED_SPACE) {
            if (life < getFullLife() - 30) {
                this.entityData.set(HAS_PLAYED_ANIMATION, true);
                this.entityData.set(FREE_TO_USE, true);
            } else {
                this.entityData.set(HAS_PLAYED_ANIMATION, false);
                this.entityData.set(FREE_TO_USE, false);
            }

            if (life > 0) {
                if (life <= 30) {
                    this.entityData.set(IS_DYING, true);
                    this.entityData.set(FREE_TO_USE, false);
                }
                this.entityData.set(LIFE, life - 1);
            } else {
                delete();
            }
        }
        if (getDoorMode() == DoorMode.MAZE) {
            this.entityData.set(LIFE, 10);
        }
    }

    private void teleport(LivingEntity entity) {
        if (getDoorMode() == DoorMode.TELEPORT_ONLY) {
            if (isFreeToUse()) {
                if (getSequence() > 7) {
                    if (entity != null && entity == getCreator()) {
                        if (getDimensionDestination().dimension().equals(entity.level().dimension())) {
                            entity.teleportTo(getTeleportX(), getTeleportY(), getTeleportZ());
                        } else {
                            BeyonderUtil.teleportEntity(entity, getDimensionDestination(), getTeleportX(), getTeleportY(), getTeleportZ());
                        }
                    }
                } else {
                    if (entity != null) {
                        if (getDimensionDestination().dimension().equals(entity.level().dimension())) {
                            entity.teleportTo(getTeleportX(), getTeleportY(), getTeleportZ());
                        } else {
                            BeyonderUtil.teleportEntity(entity, getDimensionDestination(), getTeleportX(), getTeleportY(), getTeleportZ());
                        }
                    }
                }
            }
        }

        if (getDoorMode() == DoorMode.DOOR_MIRAGE) {
            if (isFreeToUse() && entity != null) {
                entity.getPersistentData().remove("xDoorMirageStuck");
                entity.getPersistentData().remove("yDoorMirageStuck");
                entity.getPersistentData().remove("zDoorMirageStuck");
                entity.teleportTo(getTeleportX(), getTeleportY(), getTeleportZ());
            }
        }
        if (getDoorMode() == DoorMode.CONCEALED_SPACE) {
            if (isFreeToUse() && entity != null) {
                if (getEnterConcealedSpace()) {
                    ConcealedSpaceUtils.setConcealedSpaceExit(entity, new BlockPos(entity.getBlockX(), entity.getBlockY(), entity.getBlockZ()));
                    ConcealedSpaceUtils.setConcealedSpaceExitDimension(entity, entity.level());

                    UUID uuid = ConcealedUtils.conceal(entity, creator, getSequence(), CONCEALMENT_TYPES.CONCEALED_SPACE);
                    ConcealedSpaceUtils.setSpaceUUID(entity, uuid);
                } else {
                    ConcealedUtils.removeConcealment(entity, ConcealedSpaceUtils.getSpaceUUID(entity));
                }
                this.entityData.set(LIFE, 30);
                BeyonderUtil.teleportEntity(entity, getDimensionDestination(), getTeleportX(), getTeleportY(), getTeleportZ());
            }
        }
        if (getDoorMode() == DoorMode.MAZE) {
            if (entity != null) {
                SealedUtils.removeSeal(entity, entity.getPersistentData().getUUID("mazeSealUUID"));
            }
        }
    }

    private String getOpenAnimation() {
        if (getAnimationKind() == DoorAnimationKind.BEHIND) return "open_behind";
        if (getAnimationKind() == DoorAnimationKind.BELLOW) return "open_below";
        if (getAnimationKind() == DoorAnimationKind.FADE_IN) return "open_fade_in";
        return "";
    }

    private String getCloseAnimation() {
        if (getAnimationKind() == DoorAnimationKind.BEHIND) return "close_behind";
        if (getAnimationKind() == DoorAnimationKind.BELLOW) return "close_below";
        if (getAnimationKind() == DoorAnimationKind.FADE_IN) return "close_fade_in";
        return "";
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DOOR_MODE, DoorMode.TELEPORT_ONLY);
        this.entityData.define(DOOR_ANIMATION_KIND, DoorAnimationKind.BEHIND);
        this.entityData.define(HAS_PLAYED_ANIMATION, false);
        this.entityData.define(IS_DYING, false);
        this.entityData.define(FREE_TO_USE, false);
        this.entityData.define(SEQUENCE, 9);
        this.entityData.define(LIFE, 20);
        this.entityData.define(IS_ENTERING_CONCEALED_SPACE, false);
        this.entityData.define(FULL_LIFE, 20);
        this.entityData.define(YAW, 0F);
        this.entityData.define(X, 0F);
        this.entityData.define(Y, 0F);
        this.entityData.define(Z, 0F);
        this.entityData.define(PITCH, 0F);
        this.entityData.define(DESTINATION, this.level().dimension().location().toString());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("doorMode")) {
            try {
                DoorMode mode = DoorMode.valueOf(tag.getString("doorMode"));
                this.entityData.set(DOOR_MODE, mode);
            } catch (IllegalArgumentException ignored) {
                delete();
            }
        }
        if (tag.contains("pitch")) {
            this.entityData.set(PITCH, tag.getFloat("pitch"));
        }
        if (tag.contains("sealUUID")) {
            this.sealUUID = tag.getUUID("sealUUID");
        }
        if (tag.contains("doorAnimationKind")) {
            try {
                DoorAnimationKind kind = DoorAnimationKind.valueOf(tag.getString("doorAnimationKind"));
                this.entityData.set(DOOR_ANIMATION_KIND, kind);
            } catch (IllegalArgumentException ignored) {
                delete();
            }
        }
        if (tag.contains("isEnteringConcealedSpace")) {
            this.entityData.set(IS_ENTERING_CONCEALED_SPACE, tag.getBoolean("isEnteringConcealedSpace"));
        }
        if (tag.contains("hasPlayedAnimation")) {
            this.entityData.set(HAS_PLAYED_ANIMATION, tag.getBoolean("hasPlayedAnimation"));
        }
        if (tag.contains("isDying")) {
            this.entityData.set(IS_DYING, tag.getBoolean("isDying"));
        }
        if (tag.contains("freeToUse")) {
            this.entityData.set(FREE_TO_USE, tag.getBoolean("freeToUse"));
        }
        if (tag.contains("sequence")) {
            this.entityData.set(SEQUENCE, tag.getInt("sequence"));
        }
        if (tag.contains("life")) {
            this.entityData.set(LIFE, tag.getInt("life"));
        }
        if (tag.contains("fullLife")) {
            this.entityData.set(FULL_LIFE, tag.getInt("fullLife"));
        }
        if (tag.contains("yaw")) {
            this.entityData.set(YAW, tag.getFloat("yaw"));
        }
        if (tag.contains("x")) {
            this.entityData.set(X, tag.getFloat("x"));
        }
        if (tag.contains("y")) {
            this.entityData.set(Y, tag.getFloat("y"));
        }
        if (tag.contains("z")) {
            this.entityData.set(Z, tag.getFloat("z"));
        }
        if (tag.contains("destination")) {
            this.entityData.set(DESTINATION, tag.getString("destination"));
        }

        if (tag.contains("creator")) {
            this.creator = tag.getUUID("creator");
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("pitch", this.entityData.get(PITCH));
        tag.putString("doorMode", this.entityData.get(DOOR_MODE).name());
        tag.putString("doorAnimationKind", this.entityData.get(DOOR_ANIMATION_KIND).name());
        tag.putBoolean("hasPlayedAnimation", this.entityData.get(HAS_PLAYED_ANIMATION));
        tag.putBoolean("isDying", this.entityData.get(IS_DYING));
        tag.putBoolean("freeToUse", this.entityData.get(FREE_TO_USE));
        tag.putInt("sequence", this.entityData.get(SEQUENCE));
        tag.putBoolean("isEnteringConcealedSpace", this.entityData.get(IS_ENTERING_CONCEALED_SPACE));
        tag.putInt("life", this.entityData.get(LIFE));
        tag.putInt("fullLife", this.entityData.get(FULL_LIFE));
        tag.putFloat("yaw", this.entityData.get(YAW));
        tag.putFloat("x", this.entityData.get(X));
        tag.putFloat("y", this.entityData.get(Y));
        tag.putFloat("z", this.entityData.get(Z));
        tag.putString("destination", this.entityData.get(DESTINATION));

        if (this.creator != null) {
            tag.putUUID("creator", this.creator);
        }
        if (this.sealUUID != null) {
            tag.putUUID("sealUUID", this.sealUUID);
        }
    }

    @Override
    public @NotNull AABB getBoundingBoxForCulling() {
        return new AABB(
                this.getX() - 500,
                this.getY() - 500,
                this.getZ() - 500,
                this.getX() + 500,
                this.getY() + 500,
                this.getZ() + 500
        );
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double pDistance) { return true; }

    @Override
    public boolean shouldRender(double pX, double pY, double pZ) { return true; }


    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "controller", 0, this::predicate));
    }

    private PlayState predicate(AnimationState<ApprenticeDoorEntity> animationState) {
        AnimationController<ApprenticeDoorEntity> controller = animationState.getController();

        if (this.getDoorMode() == DoorMode.TELEPORT_ONLY) {
            if (!this.entityData.get(HAS_PLAYED_ANIMATION)) {
                controller.setAnimation(RawAnimation.begin().then(getOpenAnimation(), Animation.LoopType.PLAY_ONCE));
                return PlayState.CONTINUE;
            }

            if (this.entityData.get(IS_DYING)) {
                controller.setAnimation(RawAnimation.begin().then(getCloseAnimation(), Animation.LoopType.PLAY_ONCE));
                return PlayState.CONTINUE;
            }

            controller.setAnimation(RawAnimation.begin().then("idle", Animation.LoopType.LOOP));
        }

        if (this.getDoorMode() == DoorMode.CONCEALED_SPACE) {
            if (!this.entityData.get(HAS_PLAYED_ANIMATION)) {
                controller.setAnimation(RawAnimation.begin().then(getOpenAnimation(), Animation.LoopType.PLAY_ONCE));
                return PlayState.CONTINUE;
            }

            if (this.entityData.get(IS_DYING)) {
                controller.setAnimation(RawAnimation.begin().then(getCloseAnimation(), Animation.LoopType.PLAY_ONCE));
                return PlayState.CONTINUE;
            }

            controller.setAnimation(RawAnimation.begin().then("idle", Animation.LoopType.LOOP));
        }

        if (this.getDoorMode() == DoorMode.DOOR_MIRAGE) {
            controller.setAnimationSpeed(2.0f);

            if (!this.entityData.get(HAS_PLAYED_ANIMATION)) {
                controller.setAnimation(RawAnimation.begin().then(getOpenAnimation(), Animation.LoopType.PLAY_ONCE));
                return PlayState.CONTINUE;
            }

            if (this.entityData.get(IS_DYING)) {
                controller.setAnimation(RawAnimation.begin().then(getCloseAnimation(), Animation.LoopType.PLAY_ONCE));
                return PlayState.CONTINUE;
            }
        }
        animationState.getController().setAnimationSpeed(1.0f);
        return PlayState.CONTINUE;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    @Override
    public boolean shouldBeSaved() {
        return true; // Always save this entity to NBT
    }
}
