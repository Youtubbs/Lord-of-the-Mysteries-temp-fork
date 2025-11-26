package net.swimmingtuna.lotm.item.SealedArtifacts;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.armor.SolomonArmorItem;
import net.swimmingtuna.lotm.entity.LightningEntity;
import net.swimmingtuna.lotm.entity.MeteorNoLevelEntity;
import net.swimmingtuna.lotm.entity.SilverLightEntity;
import net.swimmingtuna.lotm.entity.TornadoEntity;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EFunctions;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EventManager;
import net.swimmingtuna.lotm.init.EntityInit;
import net.swimmingtuna.lotm.init.ItemInit;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.List;

public class SolomonsMask extends SolomonArmorItem {


    public SolomonsMask(ArmorMaterial pMaterial, Type pType, Properties pProperties) {
        super(pMaterial, pType, pProperties);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int itemSlot, boolean isSelected) {
        super.inventoryTick(stack, level, entity, itemSlot, isSelected);

        if (entity instanceof LivingEntity livingEntity) {
            ItemStack helmet = livingEntity.getItemBySlot(EquipmentSlot.HEAD);
            if (helmet.getItem() == ItemInit.SOLOMONS_MASK.get()) {
                livingEntity.getPersistentData().putInt("solomonsMask", 5);
                EventManager.addToRegularLoop(livingEntity, EFunctions.SOLOMONS_MASK_TICK.get());
            }
        }
    }

    public static void solomonsMaskTick(LivingEvent.LivingTickEvent event) {
        LivingEntity living = event.getEntity();
        CompoundTag tag = living.getPersistentData();
        if (!living.level().isClientSide()) {
            int maskTick = tag.getInt("solomonsMask");
            int allyTick = tag.getInt("solomonsMaskAlly");
            int deathTimer = tag.getInt("solomonsMaskDeathTimer");
            if (maskTick == 0 && allyTick == 0) {
                if (BeyonderUtil.getScale(living) == 2) {
                    BeyonderUtil.setScale(living, 1);
                }
                EventManager.removeFromRegularLoop(living, EFunctions.SOLOMONS_MASK_TICK.get());
            }
            ItemStack helmet = living.getItemBySlot(EquipmentSlot.HEAD);
            if (helmet.getItem() == ItemInit.SOLOMONS_MASK.get()) {
                tag.putInt("solomonsMaskDeathTimer", deathTimer + 1);
                if (deathTimer >= 400) {
                    tag.putInt("solomonsMaskDeathTimer", 0);
                    BeyonderUtil.applyMentalDamage(living, living, living.getMaxHealth() * 0.5f);
                }
            }
            if (allyTick >= 1) {
                tag.putInt("solomonsMaskAlly", allyTick - 1);
            }
            if (maskTick >= 1) {
                tag.putInt("solomonsMaskAlly", 5);
                tag.putInt("solomonsMask", maskTick - 1);
                if (BeyonderUtil.getScale(living) < 2) {
                    BeyonderUtil.setScale(living, 2);
                }
                if (living.tickCount % 20 == 0) {
                    for (Entity entity : living.level().getEntitiesOfClass(Entity.class, living.getBoundingBox().inflate(80))) {
                        if (entity instanceof Projectile projectile && !(entity instanceof Arrow arrow && arrow.tickCount >= 80)) {
                            double random = Math.random();
                            if (projectile.getPersistentData().getInt("solomonsMaskProjectile") == 0) {
                                if (random <= 0.33) {
                                    projectile.getPersistentData().putInt("solomonsMaskProjectile", 10);
                                    for (LivingEntity livingEntity : BeyonderUtil.getNonAlliesNearby(living, 60)) {
                                        Vec3 direction = livingEntity.position().subtract(projectile.position()).normalize();
                                        double speed = 3.0;
                                        projectile.setDeltaMovement(direction.scale(speed));
                                        break;
                                    }
                                } else if (random <= 0.66) {
                                    projectile.getPersistentData().putInt("solomonsMaskProjectile", 10);
                                    double projectileRandom = Math.random();
                                    Vec3 movement = projectile.getDeltaMovement();
                                    if (projectileRandom <= 0.25) {
                                        TornadoEntity tornado = new TornadoEntity(EntityInit.TORNADO_ENTITY.get(), living.level());
                                        tornado.setPickupEntities(true);
                                        tornado.setPickupBlock(false);
                                        tornado.setTornadoRadius((int) ((int) 5 * Math.min(5, BeyonderUtil.getScale(projectile))));
                                        tornado.setTornadoHeight((int) ((int) 5 * Math.min(5, BeyonderUtil.getScale(projectile))));
                                        tornado.setTornadoLifecount(100);
                                        tornado.teleportTo(projectile.getX(), projectile.getY(), projectile.getZ());
                                        tornado.setTornadoMov(movement.toVector3f());
                                        tornado.hurtMarked = true;
                                        tornado.setTornadoRandom(false);
                                        tornado.setTickCheck(3);
                                        if (projectile.getOwner() != null) {
                                            tornado.setOwner(projectile.getOwner());
                                        } else {
                                            tornado.setOwner(living);
                                        }
                                        living.level().addFreshEntity(tornado);
                                        projectile.discard();
                                    } else if (projectileRandom <= 0.5) {
                                        MeteorNoLevelEntity meteorEntity = new MeteorNoLevelEntity(EntityInit.METEOR_NO_LEVEL_ENTITY.get(), living.level());
                                        meteorEntity.teleportTo(projectile.getX(), projectile.getY(), projectile.getZ());
                                        meteorEntity.noPhysics = true;
                                        BeyonderUtil.setScale(meteorEntity, Math.min(6, BeyonderUtil.getScale(projectile)));
                                        meteorEntity.setDeltaMovement(movement);
                                        if (projectile.getOwner() != null) {
                                            meteorEntity.setOwner(projectile.getOwner());
                                        } else {
                                            meteorEntity.setOwner(living);
                                        }
                                        living.level().addFreshEntity(meteorEntity);
                                        projectile.discard();
                                    } else if (projectileRandom <= 0.75) {
                                        LivingEntity livingTarget = null;
                                        for (LivingEntity livingEntity : BeyonderUtil.getNonAlliesNearby(living, 60)) {
                                            livingTarget = livingEntity;
                                            break;
                                        }
                                        if (livingTarget != null) {
                                            LightningEntity lightningEntity = new LightningEntity(EntityInit.LIGHTNING_ENTITY.get(), living.level());
                                            lightningEntity.setSpeed(10.0f);
                                            lightningEntity.setDeltaMovement(movement);
                                            lightningEntity.setMaxLength(50);
                                            lightningEntity.setDamage((int) BeyonderUtil.getDamage(living, ItemInit.SAILOR_LIGHTNING.get()));
                                            lightningEntity.teleportTo(projectile.getX(), projectile.getY(), projectile.getZ());
                                            lightningEntity.setTargetPos(livingTarget.position());
                                            if (projectile.getOwner() != null) {
                                                lightningEntity.setOwner(projectile.getOwner());
                                                lightningEntity.setOwner(projectile.getOwner());
                                            } else {
                                                lightningEntity.setOwner(living);
                                            }
                                            living.level().addFreshEntity(lightningEntity);
                                            projectile.discard();
                                        }
                                    } else {
                                        SilverLightEntity silverLight = new SilverLightEntity(EntityInit.SILVER_LIGHT_ENTITY.get(), living.level());
                                        silverLight.setShouldTeleport(false);
                                        silverLight.setDeltaMovement(movement);
                                        if (projectile.getOwner() != null) {
                                            silverLight.setOwner(projectile.getOwner());
                                        } else {
                                            silverLight.setOwner(living);
                                        }
                                        silverLight.hurtMarked = true;
                                        silverLight.teleportTo(projectile.getX(), projectile.getY(), projectile.getZ());
                                        BeyonderUtil.setScale(silverLight, 6);
                                        living.level().addFreshEntity(silverLight);
                                        projectile.discard();
                                    }
                                } else {
                                    projectile.getPersistentData().putInt("solomonsMaskProjectile", 10);
                                    if (BeyonderUtil.getScale(projectile) < 5) {
                                        BeyonderUtil.setScale(projectile, BeyonderUtil.getPositiveRandomInRange(5));
                                    }
                                }
                            }
                            if (projectile.getPersistentData().getInt("solomonsMaskProjectile") >= 1) {
                                entity.getPersistentData().putInt("solomonsMaskProjectile", entity.getPersistentData().getInt("solomonsMaskProjectile") - 1);
                            }
                        } else if (entity instanceof LivingEntity livingEntity && (livingEntity == living || BeyonderUtil.areAllies(livingEntity, living))) {
                            livingEntity.getPersistentData().putInt("solomonsMaskAlly", 5);
                        }
                    }
                }
            }
        }
    }


    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.literal("An assymetrical black and gold mask that holds a peculiar majesty.").withStyle(ChatFormatting.GOLD).withStyle(ChatFormatting.BOLD));
        tooltipComponents.add(Component.literal("It can distort rules, changing trajectory, size, and strength of nearby projectiles.").withStyle(ChatFormatting.DARK_GRAY).withStyle(ChatFormatting.BOLD));
        tooltipComponents.add(Component.literal("It will amplify the strength of all abilities your allies use near you").withStyle(ChatFormatting.GRAY).withStyle(ChatFormatting.BOLD));
        tooltipComponents.add(Component.literal("It will increase your size, giving you more solid defenses.").withStyle(ChatFormatting.YELLOW).withStyle(ChatFormatting.BOLD));
        tooltipComponents.add(Component.literal("Any damage dealt from you to allies will be doubled, and you have to kill one entity every 20 seconds this item is on or it will distort you to become extremely weak.").withStyle(ChatFormatting.RED).withStyle(ChatFormatting.BOLD));
        super.appendHoverText(stack, level, tooltipComponents, tooltipFlag);
    }

    @Override
    public @NotNull Rarity getRarity(ItemStack pStack) {
        return Rarity.create("SEALED_ARTIFACT", ChatFormatting.DARK_GRAY);
    }
}
