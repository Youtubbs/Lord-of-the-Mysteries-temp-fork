package net.swimmingtuna.lotm.events.NewEventLoop.LayerClasses.BeyonderTicks.Sailor;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.protocol.game.ClientboundPlayerAbilitiesPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.swimmingtuna.lotm.beyonder.api.BeyonderClass;
import net.swimmingtuna.lotm.entity.DragonBreathEntity;
import net.swimmingtuna.lotm.entity.LightningEntity;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EFunctions;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EventManager;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.IFunction;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.init.EntityInit;
import net.swimmingtuna.lotm.networking.LOTMNetworkHandler;
import net.swimmingtuna.lotm.networking.packet.ClientAngerDataS2C;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import net.swimmingtuna.lotm.util.EntityUtil.BeamEntity;

import java.util.UUID;

import static net.swimmingtuna.lotm.util.BeyonderUtil.applyMobEffect;

public class SailorTickLayer implements IFunction {

    public static final UUID SPEED_UUID = UUID.fromString("fa2e4cdc-5887-4366-a550-dd8a4fc5a3e2");

    @Override
    public void use(LivingEvent.LivingTickEvent event) {
        LivingEntity player = event.getEntity();
        if (player.level().isClientSide) {
            return;
        }
        if (player.tickCount % 10 == 0 && player instanceof ServerPlayer serverPlayer && BeyonderUtil.getSequence(player) <= 8) {
            float health = player.getHealth();
            float maxHealth = player.getMaxHealth();
            int percentHealth = (int) ((health / maxHealth) * 100);
            LOTMNetworkHandler.sendToPlayer(new ClientAngerDataS2C(percentHealth), serverPlayer);
            int missingHealthPercent = 100 - percentHealth;
            float speedBoost = (missingHealthPercent / 10.0f) * 0.02f;
            AttributeInstance walkSpeed = player.getAttribute(Attributes.MOVEMENT_SPEED);
            if (walkSpeed != null) {
                walkSpeed.removeModifier(SPEED_UUID);
                if (speedBoost > 0) {
                    AttributeModifier speedModifier = new AttributeModifier(
                            SPEED_UUID,
                            "sailor_low_health_speed",
                            speedBoost,
                            AttributeModifier.Operation.ADDITION
                    );
                    walkSpeed.addTransientModifier(speedModifier);
                }
            }
        }
        int matterTimer = player.getPersistentData().getInt("matterAccelerationEntitiesTimer");
        if (player.tickCount % 2 == 0) {
            if (BeyonderUtil.currentPathwayAndSequenceMatchesNoException(player, BeyonderClassInit.SAILOR.get(), 0) || (player.getPersistentData().getBoolean("rainEyes"))) {
                for (Entity pEntity : player.level().getEntitiesOfClass(Entity.class, player.getBoundingBox().inflate(110))) {
                    if (!BeyonderUtil.isEntityAlly(player, pEntity)) {
                        if (BeyonderUtil.getSequence(player) == 0) {
                            if (pEntity instanceof Projectile projectile) {
                                float projectileHeight = pEntity.getBbHeight();
                                float projectileWidth = pEntity.getBbWidth();
                                float projectileSize = Math.min(50, Math.max(10, projectileHeight * projectileWidth * 100));
                                double distance = pEntity.distanceTo(player);
                                double pushThreshold = Math.max(8.0, projectileSize * 0.25);
                                if (distance <= pushThreshold) {
                                    Vec3 playerPos = player.position();
                                    Vec3 projectilePos = pEntity.position();
                                    Vec3 pushDirection = projectilePos.subtract(playerPos).normalize();
                                    double pushForce = (projectileSize / 15.0) * (pushThreshold / Math.max(0.3, distance)) * 1.5;
                                    pushForce = Math.min(pushForce, 5.0);
                                    Vec3 pushVelocity = pushDirection.scale(pushForce);
                                    pEntity.setDeltaMovement(pEntity.getDeltaMovement().add(pushVelocity));
                                    pEntity.hurtMarked = true;
                                }
                            } else if (pEntity instanceof LightningEntity lightningEntity) {
                                if (lightningEntity.getLastPos().distanceTo(player.getOnPos().getCenter()) <= 30) {
                                    float randomX = Math.max(50, BeyonderUtil.getRandomInRange(100));
                                    float randomZ = Math.max(50, BeyonderUtil.getRandomInRange(100));
                                    if (lightningEntity.getTargetEntity() == player) {
                                        lightningEntity.setTargetEntity(null);
                                        lightningEntity.setTargetPos(new Vec3(randomX, player.getY() - 100, randomZ));
                                    }
                                    if (lightningEntity.getTargetPos().distanceTo(Vec3.atLowerCornerOf(player.getOnPos())) <= 20) {
                                        lightningEntity.setTargetPos(new Vec3(randomX, player.getY() - 100, randomZ));
                                    }
                                }
                            } else if (pEntity instanceof BeamEntity beamEntity) {
                                if (player.tickCount % 6 == 0) {
                                    if (beamEntity.getOwner() == null || beamEntity.getIsLivingOwner()) {
                                        beamEntity.setRange(5);
                                    } else if (beamEntity.getOwner() != null && beamEntity.getOwner() != player) {
                                        beamEntity.getPersistentData().putBoolean("beamIgnoreOwner", true);
                                        Vec3 targetPos = new Vec3(beamEntity.getOwner().getX(), beamEntity.getOwner().getY(), beamEntity.getOwner().getZ());
                                        Vec3 currentPos = beamEntity.position();
                                        Vec3 direction = targetPos.subtract(currentPos).normalize();
                                        beamEntity.setRange((int) Math.min(100, beamEntity.distanceTo(beamEntity.getOwner()) + 10));
                                        beamEntity.setIsLivingOwner(false);
                                        beamEntity.setFixedDirection(direction);
                                    }
                                }
                            }
                        }
                        if (BeyonderUtil.getSequence(player) <= 2) {
                            if (player.getPersistentData().getBoolean("rainEyes")) {
                                if (pEntity instanceof LivingEntity living && living.tickCount % 200 == 0 && !BeyonderUtil.isInvisible(living) && pEntity != player) {
                                    if (BeyonderUtil.getPathway(living) != null || living instanceof Player) {
                                        int x = (int) living.getX();
                                        int y = (int) living.getY();
                                        int z = (int) living.getZ();
                                        String pathway = "non-existent";
                                        BeyonderClass pathwayResult = BeyonderUtil.getPathway(living);
                                        if (pathwayResult != null) {
                                            pathway = BeyonderUtil.getPathwayName(pathwayResult);
                                        }
                                        Style chatFormatting = BeyonderUtil.getStyle(living);
                                        int sequence = BeyonderUtil.getSequence(living);
                                        String name = living.getName().getString();
                                        int distance = (int) living.distanceTo(player);
                                        ChatFormatting sequenceColor;
                                        if (sequence >= 7 && sequence <= 9) {
                                            sequenceColor = ChatFormatting.GREEN;
                                        } else if (sequence >= 5 && sequence <= 6) {
                                            sequenceColor = ChatFormatting.YELLOW;
                                        } else if (sequence >= 3 && sequence <= 4) {
                                            sequenceColor = ChatFormatting.RED;
                                        } else if (sequence >= 0 && sequence <= 2) {
                                            sequenceColor = ChatFormatting.DARK_RED;
                                        } else {
                                            sequenceColor = ChatFormatting.WHITE;
                                        }
                                        Component message = Component.literal("")
                                                .append(Component.literal(name).withStyle(ChatFormatting.BOLD, ChatFormatting.GREEN))
                                                .append(Component.literal(" is a ").withStyle(ChatFormatting.BOLD))
                                                .append(Component.literal("Sequence ").withStyle(ChatFormatting.BOLD))
                                                .append(Component.literal(String.valueOf(sequence)).withStyle(ChatFormatting.BOLD, sequenceColor))
                                                .append(Component.literal(" ").withStyle(ChatFormatting.BOLD))
                                                .append(Component.literal(pathway).withStyle(chatFormatting)
                                                        .append(Component.literal(", and located ").withStyle(ChatFormatting.BOLD))
                                                        .append(Component.literal(String.valueOf(distance)).withStyle(ChatFormatting.BOLD, ChatFormatting.BLUE))
                                                        .append(Component.literal(" blocks away from you at ").withStyle(ChatFormatting.BOLD))
                                                        .append(Component.literal(x + "," + y + "," + z).withStyle(ChatFormatting.BOLD, ChatFormatting.AQUA)));

                                        player.sendSystemMessage(message);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (matterTimer >= 1) {
            player.getPersistentData().putInt("matterAccelerationEntitiesTimer", matterTimer - 1);
            int damage = 0;
            if (player.tickCount % 2 == 0) {
                for (Entity entity : player.level().getEntitiesOfClass(Entity.class, player.getBoundingBox().inflate(150))) {
                    if (entity.getPersistentData().getInt("matterAccelerationEntitiesTimer") >= 1 && player.isAlive()) {
                        if (entity == player) {
                            continue;
                        }
                        damage++;
                        CompoundTag tag = entity.getPersistentData();
                        if (tag.getInt("matterAccelerationEntitiesIgnoreCollision") >= 1) {
                            tag.putInt("matterAccelerationEntitiesIgnoreCollision", tag.getInt("matterAccelerationEntitiesIgnoreCollision") - 1);
                        }
                        int matterX = tag.getInt("matterAccelerationEntitiesX");
                        int matterY = tag.getInt("matterAccelerationEntitiesY");
                        int matterZ = tag.getInt("matterAccelerationEntitiesZ");
                        Vec3 targetPos = new Vec3(matterX, matterY, matterZ);
                        Vec3 currentPos = entity.position();
                        if (targetPos.distanceTo(currentPos) <= 5) {
                            entity.teleportTo(targetPos.x(), targetPos.y(), targetPos.z());
                        } else {
                            Vec3 direction = targetPos.subtract(currentPos).normalize();
                            double pullStrength = 6.0;
                            Vec3 velocity = direction.scale(pullStrength);
                            entity.setDeltaMovement(velocity);
                            entity.hurtMarked = true;
                        }
                        tag.putInt("matterAccelerationEntitiesTimer", tag.getInt("matterAccelerationEntitiesTimer") - 1);
                        if (damage != 0 && entity instanceof LivingEntity living) {
                            living.hurt(BeyonderUtil.genericSource(player, living), damage * 0.2f);
                            living.invulnerableTime = 1;
                            living.hurtTime = 1;
                            living.hurtDuration = 1;
                        }
                        entity.getPersistentData().putInt("matterAccelerationEntitiesIgnoreCollision", 3);
                        if (entity instanceof LivingEntity living) {
                            EventManager.addToRegularLoop(living, EFunctions.MATTER_ACCELERATION_ENTITIES_TICK.get());
                        }
                    }
                }
            }
            for (Projectile projectile : player.level().getEntitiesOfClass(Projectile.class, player.getBoundingBox().inflate(200))) {
                if (projectile.getPersistentData().getInt("matterAccelerationEntitiesTimer") >= 1) {
                    Vec3 projectileVec3 = projectile.getOnPos().getCenter();
                    CompoundTag tag = projectile.getPersistentData();
                    int matterX = tag.getInt("matterAccelerationEntitiesX");
                    int matterY = tag.getInt("matterAccelerationEntitiesY");
                    int matterZ = tag.getInt("matterAccelerationEntitiesZ");
                    Vec3 matterPos = new Vec3(matterX, matterY, matterZ);
                    Vec3 projectileMovement = new Vec3(matterPos.x() - projectileVec3.x(), matterPos.y() - projectileVec3.y(), matterPos.z() - projectileVec3.z()).scale(1);
                    projectile.setDeltaMovement(projectileMovement.x(), projectileMovement.y(), projectileMovement.z());
                    projectile.hurtMarked = true;
                    projectile.getPersistentData().putInt("matterAccelerationEntitiesTimer", projectile.getPersistentData().getInt("matterAccelerationEntitiesTimer") - 1);
                }
            }
        }
        int sequenceLevel = BeyonderUtil.getSequence(player);
        CompoundTag tag = player.getPersistentData();
        boolean enhancedFlight = tag.getBoolean("sailorFlight1");
        if (BeyonderUtil.currentPathwayAndSequenceMatchesNoException(player, BeyonderClassInit.SAILOR.get(), 6) && player.isShiftKeyDown() && player.fallDistance >= 3 && !BeyonderUtil.isCreative(player) && !enhancedFlight) {
            Vec3 movement = player.getDeltaMovement();
            if (movement.y() < 0) {
                double deltaX = Math.cos(Math.toRadians(player.getYRot() + 90)) * 0.06;
                double deltaZ = Math.sin(Math.toRadians(player.getYRot() + 90)) * 0.06;
                player.setDeltaMovement(movement.x + deltaX, -0.05, movement.z + deltaZ);
                player.fallDistance = 5;
                player.hurtMarked = true;
            }
        }
        int dolhpinsGrace = 0;
        int speed = 0;
        int strength = 0;
        int haste = 0;
        int resistance = 0;
        int regeneration = 0;
        boolean sailorFlight1 = tag.getBoolean("sailorFlight1");
        Projectile projectile = BeyonderUtil.getProjectiles(player, 50);
        if (projectile != null) {
            LivingEntity target = BeyonderUtil.getTarget(projectile, 75, 0);
            if (target != null) {
                if (sequenceLevel <= 8 && player.getPersistentData().getBoolean("sailorProjectileMovement")) {
                    double dx = target.getX() - projectile.getX();
                    double dy = target.getY() - projectile.getY();
                    double dz = target.getZ() - projectile.getZ();
                    double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    double projectileSpeed = 1.2;
                    projectile.setDeltaMovement((dx / length) * projectileSpeed, (dy / length) * projectileSpeed, (dz / length) * projectileSpeed);
                    projectile.hurtMarked = true;
                }
            }
        }
        if (player.isInWaterOrRain()) {
            if (player instanceof Player pPlayer) {
                Abilities playerAbilites = pPlayer.getAbilities();
                playerAbilites.setFlyingSpeed(0.1F);
                pPlayer.onUpdateAbilities();
                if (player instanceof ServerPlayer serverPlayer) {
                    serverPlayer.connection.send(new ClientboundPlayerAbilitiesPacket(serverPlayer.getAbilities()));
                }
            }
            if (sequenceLevel <= 4) {
                applyMobEffect(player, MobEffects.DOLPHINS_GRACE, 300, dolhpinsGrace + 2, false, false);
                applyMobEffect(player, MobEffects.MOVEMENT_SPEED, 300, speed + 1, false, false);
                applyMobEffect(player, MobEffects.DIG_SPEED, 300, haste + 1, false, false);
                applyMobEffect(player, MobEffects.DAMAGE_RESISTANCE, 300, resistance + 1, false, false);
                applyMobEffect(player, MobEffects.DAMAGE_BOOST, 300, strength + 2, false, false);
                applyMobEffect(player, MobEffects.REGENERATION, 300, regeneration + 2, false, false);
            } else if (sequenceLevel <= 6) {
                applyMobEffect(player, MobEffects.DOLPHINS_GRACE, 300, dolhpinsGrace + 1, false, false);
                applyMobEffect(player, MobEffects.MOVEMENT_SPEED, 300, speed + 1, false, false);
                applyMobEffect(player, MobEffects.DIG_SPEED, 300, haste + 1, false, false);
                applyMobEffect(player, MobEffects.DAMAGE_RESISTANCE, 300, resistance + 1, false, false);
                applyMobEffect(player, MobEffects.DAMAGE_BOOST, 300, strength + 1, false, false);
                applyMobEffect(player, MobEffects.REGENERATION, 300, regeneration + 1, false, false);
            } else {
                applyMobEffect(player, MobEffects.DOLPHINS_GRACE, 300, dolhpinsGrace + 1, false, false);
                applyMobEffect(player, MobEffects.MOVEMENT_SPEED, 300, speed + 1, false, false);
                applyMobEffect(player, MobEffects.DIG_SPEED, 300, haste + 1, false, false);
                applyMobEffect(player, MobEffects.REGENERATION, 300, regeneration + 1, false, false);
            }
        }
        if (!player.level().isRaining() && !sailorFlight1 && player instanceof Player pPlayer) {
            Abilities playerAbilites = pPlayer.getAbilities();
            playerAbilites.setFlyingSpeed(0.05F);
            pPlayer.onUpdateAbilities();
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.connection.send(new ClientboundPlayerAbilitiesPacket(serverPlayer.getAbilities()));
            }
        }
    }

    @Override
    public String getID() {
        return "SailorTickEventID";
    }
}
