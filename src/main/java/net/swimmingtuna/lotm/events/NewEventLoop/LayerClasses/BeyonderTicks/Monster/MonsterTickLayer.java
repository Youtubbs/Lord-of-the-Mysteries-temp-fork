package net.swimmingtuna.lotm.events.NewEventLoop.LayerClasses.BeyonderTicks.Monster;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.swimmingtuna.lotm.beyonder.MonsterClass;
import net.swimmingtuna.lotm.client.Configs;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.IFunction;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import net.swimmingtuna.lotm.util.SpamClass;
import net.swimmingtuna.lotm.world.worlddata.WorldMisfortuneData;
import virtuoel.pehkui.api.ScaleTypes;

import java.util.Random;

import static net.swimmingtuna.lotm.util.BeyonderUtil.applyMobEffect;

public class MonsterTickLayer implements IFunction {
    @Override
    public void use(LivingEvent.LivingTickEvent event) {
        int speed = 0;
        int resistance = 0;
        int strength = 0;
        int regen = 0;
        LivingEntity livingEntity = event.getEntity();
        int sequence = BeyonderUtil.getSequence(livingEntity);
        Projectile projectile = BeyonderUtil.getProjectiles(livingEntity, 50);
        CompoundTag tag = livingEntity.getPersistentData();
        if (projectile != null) {
            LivingEntity target = BeyonderUtil.getTarget(projectile, 75, 0);
            if (target != null) {
                if (sequence <= 8 && livingEntity.getPersistentData().getBoolean("monsterProjectileControl")) {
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
        double lotmLuckValue = tag.getDouble("luck");
        if (sequence <= 2 && livingEntity.tickCount % 100 == 0) {
            MonsterClass.showMonsterParticles(livingEntity);
        }
        if (livingEntity.tickCount % 500 == 0 && livingEntity instanceof Player pPlayer) {
            SpamClass.sendMonsterMessage(pPlayer);
        }
        if (sequence == 7) {
            if (livingEntity.tickCount % 200 == 0) {
                tag.putDouble("luck", Math.max(0, lotmLuckValue + 1));
            }
        }
        if (sequence == 6) {
            if (livingEntity.tickCount % 175 == 0) {
                tag.putDouble("luck", Math.max(0, lotmLuckValue + 1));
            }
        }
        if (sequence == 5) {
            if (livingEntity.tickCount % 160 == 0) {
                tag.putDouble("luck", Math.max(0, lotmLuckValue + 1));
            }
        }
        if (sequence == 4) {
            if (livingEntity.tickCount % 100 == 0) {
                tag.putDouble("luck", Math.max(0, lotmLuckValue + 1));
            }
        }
        if (sequence == 3) {
            if (livingEntity.tickCount % 80 == 0) {
                tag.putDouble("luck", Math.max(0, lotmLuckValue + 1));
            }
        }
        if (sequence == 2) {
            if (livingEntity.tickCount % 50 == 0) {
                tag.putDouble("luck", Math.max(0, lotmLuckValue + 1));
            }
        }
        if (sequence == 1) {
            if (livingEntity.tickCount % 35 == 0) {
                tag.putDouble("luck", Math.max(0, lotmLuckValue + 1));
            }
        }
        if (sequence == 0) {
            if (livingEntity.tickCount % 20 == 0) {
                tag.putDouble("luck", Math.max(0, lotmLuckValue + 1));
            }
        }
        if (livingEntity.level() instanceof ServerLevel serverLevel) {
            int misfortuneEnhancement = WorldMisfortuneData.getInstance(serverLevel).getWorldMisfortune();
            boolean calamityNearSpawn = Configs.COMMON.mobsShouldActivateCalamities.get();
            boolean shouldntActiveCalamity = false;
            if (calamityNearSpawn) {
                BlockPos entityPos = livingEntity.getOnPos();
                BlockPos worldSpawnPos = livingEntity.level().getSharedSpawnPos();
                try {
                    if (entityPos.closerThan(worldSpawnPos, 300)) {
                        shouldntActiveCalamity = true;
                    }
                } catch (NullPointerException e) {
                    shouldntActiveCalamity = true;
                }
            }
            if (livingEntity instanceof Player pPlayer && !shouldntActiveCalamity) {
                if (sequence <= 6 && tag.getBoolean("monsterCalamityAttraction") && livingEntity.tickCount % 100 == 0) {
                    int calamityMeteor = tag.getInt("calamityMeteor");
                    int calamityLightningStorm = tag.getInt("calamityLightningStorm");
                    int calamityLightningBolt = tag.getInt("calamityLightningBolt");
                    int calamityGroundTremor = tag.getInt("calamityGroundTremor");
                    int calamityGaze = tag.getInt("calamityGaze");
                    int calamityUndeadArmy = tag.getInt("calamityUndeadArmy");
                    int calamityBabyZombie = tag.getInt("calamityBabyZombie");
                    int calamityWindArmorRemoval = tag.getInt("calamityWindArmorRemoval");
                    int calamityBreeze = tag.getInt("calamityBreeze");
                    int calamityWave = tag.getInt("calamityWave");
                    int calamityExplosion = tag.getInt("calamityExplosion");
                    int calamityTornado = tag.getInt("calamityTornado");
                    Random randomInt = new Random();
                    if (calamityMeteor == 0 && randomInt.nextInt(1000) <= (misfortuneEnhancement) - 1) {
                        tag.putInt("calamityMeteor", (int) Math.max(15, Math.random() * 70));
                    }
                    if (calamityTornado == 0 && randomInt.nextInt(750) <= (misfortuneEnhancement) - 1) {
                        tag.putInt("calamityTornado", (int) Math.max(15, Math.random() * 70));
                    }
                    if (calamityExplosion == 0 && randomInt.nextInt(500) <= (misfortuneEnhancement) - 1) {
                        tag.putInt("calamityExplosion", (int) Math.max(10, Math.random() * 60));
                    }
                    if (calamityWave == 0 && randomInt.nextInt(250) <= (misfortuneEnhancement) - 1) {
                        tag.putInt("calamityWave", (int) Math.max(10, Math.random() * 25));
                    }
                    if (calamityBreeze == 0 && randomInt.nextInt(250) <= (misfortuneEnhancement) - 1) {
                        tag.putInt("calamityBreeze", (int) Math.max(10, Math.random() * 25));
                    }
                    if (calamityWindArmorRemoval == 0 && randomInt.nextInt(400) <= (misfortuneEnhancement) - 1) {
                        tag.putInt("calamityWindArmorRemoval", (int) Math.max(10, Math.random() * 40));
                    }
                    if (calamityBabyZombie == 0 && randomInt.nextInt(200) <= (misfortuneEnhancement) - 1) {
                        tag.putInt("calamityBabyZombie", (int) Math.max(5, Math.random() * 20));
                    }
                    if (calamityUndeadArmy == 0 && randomInt.nextInt(250) <= (misfortuneEnhancement) - 1) {
                        tag.putInt("calamityUndeadArmy", (int) Math.max(5, Math.random() * 20));
                    }
                    if (calamityGaze == 0 && randomInt.nextInt(450) <= (misfortuneEnhancement) - 1) {
                        tag.putInt("calamityGaze", (int) Math.max(10, Math.random() * 50));
                    }
                    if (calamityGroundTremor == 0 && randomInt.nextInt(1000) <= (misfortuneEnhancement) - 1) {
                        tag.putInt("calamityGroundTremor", (int) Math.max(10, Math.random() * 40));
                    }
                    if (calamityLightningBolt == 0 && randomInt.nextInt(150) <= (misfortuneEnhancement) - 1) {
                        tag.putInt("calamityLightningBolt", (int) Math.max(5, Math.random() * 10));
                    }
                    if (calamityLightningStorm == 0 && randomInt.nextInt(600) <= (misfortuneEnhancement) - 1) {
                        tag.putInt("calamityLightningStorm", (int) Math.max(15, Math.random() * 50));
                    }
                }
                if (sequence <= 6 && sequence >= 5 && pPlayer.tickCount % 500 == 0) {
                    if (!tag.getBoolean("monsterCalamityAttraction")) {
                        tag.putBoolean("monsterCalamityAttraction", true);
                    }
                }

                if (sequence <= 6 && livingEntity.tickCount % 20 == 0 && !livingEntity.level().isClientSide()) {
                    int calamityMeteor = tag.getInt("calamityMeteor");
                    int calamityLightningStorm = tag.getInt("calamityLightningStorm");
                    int calamityLightningBolt = tag.getInt("calamityLightningBolt");
                    int calamityGroundTremor = tag.getInt("calamityGroundTremor");
                    int calamityGaze = tag.getInt("calamityGaze");
                    int calamityUndeadArmy = tag.getInt("calamityUndeadArmy");
                    int calamityBabyZombie = tag.getInt("calamityBabyZombie");
                    int calamityWindArmorRemoval = tag.getInt("calamityWindArmorRemoval");
                    int calamityBreeze = tag.getInt("calamityBreeze");
                    int calamityWave = tag.getInt("calamityWave");
                    int calamityExplosion = tag.getInt("calamityExplosion");
                    int calamityTornado = tag.getInt("calamityTornado");
                    if (calamityMeteor == 16) {
                        tag.putInt("calamityMeteorX", (int) livingEntity.getX());
                        tag.putInt("calamityMeteorY", (int) livingEntity.getY());
                        tag.putInt("calamityMeteorZ", (int) livingEntity.getZ());
                        livingEntity.sendSystemMessage(Component.literal("A meteor will start falling to your current location (" + (int) livingEntity.getX() + "," + (int) livingEntity.getY() + "," + (int) livingEntity.getZ() + ") in 15 seconds").withStyle(ChatFormatting.DARK_RED).withStyle(ChatFormatting.BOLD));
                    }
                    if (calamityLightningStorm == 16) {
                        tag.putInt("calamityLightningStormX", (int) livingEntity.getX());
                        tag.putInt("calamityLightningStormY", (int) livingEntity.getY());
                        tag.putInt("calamityLightningStormZ", (int) livingEntity.getZ());
                        livingEntity.sendSystemMessage(Component.literal("A lightning storm will appear at your current location (" + (int) livingEntity.getX() + "," + (int) livingEntity.getY() + "," + (int) livingEntity.getZ() + ") in 15 seconds").withStyle(ChatFormatting.DARK_RED).withStyle(ChatFormatting.BOLD));
                    }
                    if (calamityTornado == 16) {
                        tag.putInt("calamityTornadoX", (int) livingEntity.getX());
                        tag.putInt("calamityTornadoY", (int) livingEntity.getY());
                        tag.putInt("calamityTornadoZ", (int) livingEntity.getZ());
                        livingEntity.sendSystemMessage(Component.literal("A tornado will appear at your current location (" + (int) livingEntity.getX() + "," + (int) livingEntity.getY() + "," + (int) livingEntity.getZ() + ") in 15 seconds").withStyle(ChatFormatting.DARK_RED).withStyle(ChatFormatting.BOLD));
                    }
                    if (calamityWave == 11) {
                        tag.putInt("calamityWaveX", (int) livingEntity.getX());
                        tag.putInt("calamityWaveY", (int) livingEntity.getY());
                        tag.putInt("calamityWaveZ", (int) livingEntity.getZ());
                        livingEntity.sendSystemMessage(Component.literal("A heat wave will pass through at your current location (" + (int) livingEntity.getX() + "," + (int) livingEntity.getY() + "," + (int) livingEntity.getZ() + ") in 10 seconds").withStyle(ChatFormatting.RED).withStyle(ChatFormatting.BOLD));
                    }
                    if (calamityBreeze == 11) {
                        tag.putInt("calamityBreezeX", (int) livingEntity.getX());
                        tag.putInt("calamityBreezeY", (int) livingEntity.getY());
                        tag.putInt("calamityBreezeZ", (int) livingEntity.getZ());
                        livingEntity.sendSystemMessage(Component.literal("An ice cold breeze will pass through at your current location (" + (int) livingEntity.getX() + "," + (int) livingEntity.getY() + "," + (int) livingEntity.getZ() + ") in 10 seconds").withStyle(ChatFormatting.RED).withStyle(ChatFormatting.BOLD));
                    }
                    if (calamityGroundTremor == 11) {
                        tag.putInt("calamityGroundTremorX", (int) livingEntity.getX());
                        tag.putInt("calamityGroundTremorY", (int) livingEntity.getY());
                        tag.putInt("calamityGroundTremorZ", (int) livingEntity.getZ());
                        livingEntity.sendSystemMessage(Component.literal("The ground will tremor at your current location (" + (int) livingEntity.getX() + "," + (int) livingEntity.getY() + "," + (int) livingEntity.getZ() + "), causing a pulse that damages all players and mobs in the ground and sending stone flying, in 10 seconds").withStyle(ChatFormatting.RED).withStyle(ChatFormatting.BOLD));
                    }
                    if (calamityGaze == 11) {
                        tag.putInt("calamityGazeX", (int) livingEntity.getX());
                        tag.putInt("calamityGazeY", (int) livingEntity.getY());
                        tag.putInt("calamityGazeZ", (int) livingEntity.getZ());
                        livingEntity.sendSystemMessage(Component.literal("An outer deity will focus it's gaze at your current location (" + (int) livingEntity.getX() + "," + (int) livingEntity.getY() + "," + (int) livingEntity.getZ() + "), causing corruption, in 10 seconds").withStyle(ChatFormatting.RED).withStyle(ChatFormatting.BOLD));
                    }
                    if (calamityWindArmorRemoval == 11) {
                        tag.putInt("calamityWindArmorRemovalX", (int) livingEntity.getX());
                        tag.putInt("calamityWindArmorRemovalY", (int) livingEntity.getY());
                        tag.putInt("calamityWindArmorRemovalZ", (int) livingEntity.getZ());
                        livingEntity.sendSystemMessage(Component.literal("A gust of wind will take armor off all players and mobs at your current location (" + (int) livingEntity.getX() + "," + (int) livingEntity.getY() + "," + (int) livingEntity.getZ() + ") in 10 seconds").withStyle(ChatFormatting.RED).withStyle(ChatFormatting.BOLD));
                    }
                    if (calamityExplosion == 11) {
                        tag.putInt("calamityExplosionX", (int) livingEntity.getX());
                        tag.putInt("calamityExplosionY", (int) livingEntity.getY());
                        tag.putInt("calamityExplosionZ", (int) livingEntity.getZ());
                        livingEntity.sendSystemMessage(Component.literal("An accumulation of gas will explode at your current location (" + (int) livingEntity.getX() + "," + (int) livingEntity.getY() + "," + (int) livingEntity.getZ() + ") in 10 seconds").withStyle(ChatFormatting.RED).withStyle(ChatFormatting.BOLD));
                    }
                    if (calamityLightningBolt == 6) {
                        tag.putInt("calamityLightningBoltX", (int) livingEntity.getX());
                        tag.putInt("calamityLightningBoltY", (int) livingEntity.getY());
                        tag.putInt("calamityLightningBoltZ", (int) livingEntity.getZ());
                        livingEntity.sendSystemMessage(Component.literal("A lightning bolt will strike your current location (" + (int) livingEntity.getX() + "," + (int) livingEntity.getY() + "," + (int) livingEntity.getZ() + ") in 5 seconds").withStyle(ChatFormatting.GRAY).withStyle(ChatFormatting.BOLD));
                    }
                    if (calamityUndeadArmy == 6) {
                        tag.putInt("calamityUndeadArmyX", (int) livingEntity.getX());
                        tag.putInt("calamityUndeadArmyY", (int) livingEntity.getY());
                        tag.putInt("calamityUndeadArmyZ", (int) livingEntity.getZ());
                        livingEntity.sendSystemMessage(Component.literal("An undead army will appear at your current location (" + (int) livingEntity.getX() + "," + (int) livingEntity.getY() + "," + (int) livingEntity.getZ() + ") in 5 seconds").withStyle(ChatFormatting.GRAY).withStyle(ChatFormatting.BOLD));
                    }
                    if (calamityBabyZombie == 6) {
                        tag.putInt("calamityBabyZombieX", (int) livingEntity.getX());
                        tag.putInt("calamityBabyZombieY", (int) livingEntity.getY());
                        tag.putInt("calamityBabyZombieZ", (int) livingEntity.getZ());
                        livingEntity.sendSystemMessage(Component.literal("A strengthened baby zombie will appear at your current location (" + (int) livingEntity.getX() + "," + (int) livingEntity.getY() + "," + (int) livingEntity.getZ() + ") in 5 seconds").withStyle(ChatFormatting.GRAY).withStyle(ChatFormatting.BOLD));
                    }
                }

            } else if (!shouldntActiveCalamity && livingEntity instanceof Mob mob && Configs.COMMON.mobsShouldActivateCalamities.get()) {
                if (sequence <= 6 && tag.getBoolean("monsterCalamityAttraction") && livingEntity.tickCount % 100 == 0) {
                    int calamityMeteor = tag.getInt("calamityMeteor");
                    int calamityLightningStorm = tag.getInt("calamityLightningStorm");
                    int calamityLightningBolt = tag.getInt("calamityLightningBolt");
                    int calamityGroundTremor = tag.getInt("calamityGroundTremor");
                    int calamityGaze = tag.getInt("calamityGaze");
                    int calamityUndeadArmy = tag.getInt("calamityUndeadArmy");
                    int calamityBabyZombie = tag.getInt("calamityBabyZombie");
                    int calamityWindArmorRemoval = tag.getInt("calamityWindArmorRemoval");
                    int calamityBreeze = tag.getInt("calamityBreeze");
                    int calamityWave = tag.getInt("calamityWave");
                    int calamityExplosion = tag.getInt("calamityExplosion");
                    int calamityTornado = tag.getInt("calamityTornado");
                    Random randomInt = new Random();
                    if (calamityMeteor == 0 && randomInt.nextInt(1000) <= (misfortuneEnhancement) - 1) {
                        tag.putInt("calamityMeteor", (int) Math.max(15, Math.random() * 70));
                    }
                    if (calamityTornado == 0 && randomInt.nextInt(750) <= (misfortuneEnhancement) - 1) {
                        tag.putInt("calamityTornado", (int) Math.max(15, Math.random() * 70));
                    }
                    if (calamityExplosion == 0 && randomInt.nextInt(500) <= (misfortuneEnhancement) - 1) {
                        tag.putInt("calamityExplosion", (int) Math.max(10, Math.random() * 60));
                    }
                    if (calamityWave == 0 && randomInt.nextInt(250) <= (misfortuneEnhancement) - 1) {
                        tag.putInt("calamityWave", (int) Math.max(10, Math.random() * 25));
                    }
                    if (calamityBreeze == 0 && randomInt.nextInt(250) <= (misfortuneEnhancement) - 1) {
                        tag.putInt("calamityBreeze", (int) Math.max(10, Math.random() * 25));
                    }
                    if (calamityWindArmorRemoval == 0 && randomInt.nextInt(400) <= (misfortuneEnhancement) - 1) {
                        tag.putInt("calamityWindArmorRemoval", (int) Math.max(10, Math.random() * 40));
                    }
                    if (calamityBabyZombie == 0 && randomInt.nextInt(200) <= (misfortuneEnhancement) - 1) {
                        tag.putInt("calamityBabyZombie", (int) Math.max(5, Math.random() * 20));
                    }
                    if (calamityUndeadArmy == 0 && randomInt.nextInt(250) <= (misfortuneEnhancement) - 1) {
                        tag.putInt("calamityUndeadArmy", (int) Math.max(5, Math.random() * 20));
                    }
                    if (calamityGaze == 0 && randomInt.nextInt(450) <= (misfortuneEnhancement) - 1) {
                        tag.putInt("calamityGaze", (int) Math.max(10, Math.random() * 50));
                    }
                    if (calamityGroundTremor == 0 && randomInt.nextInt(1000) <= (misfortuneEnhancement) - 1) {
                        tag.putInt("calamityGroundTremor", (int) Math.max(10, Math.random() * 40));
                    }
                    if (calamityLightningBolt == 0 && randomInt.nextInt(150) <= (misfortuneEnhancement) - 1) {
                        tag.putInt("calamityLightningBolt", (int) Math.max(5, Math.random() * 10));
                    }
                    if (calamityLightningStorm == 0 && randomInt.nextInt(600) <= (misfortuneEnhancement) - 1) {
                        tag.putInt("calamityLightningStorm", (int) Math.max(15, Math.random() * 50));
                    }
                }
                if (sequence <= 6 && livingEntity.tickCount % 20 == 0 && !livingEntity.level().isClientSide()) {
                    int calamityMeteor = tag.getInt("calamityMeteor");
                    int calamityLightningStorm = tag.getInt("calamityLightningStorm");
                    int calamityLightningBolt = tag.getInt("calamityLightningBolt");
                    int calamityGroundTremor = tag.getInt("calamityGroundTremor");
                    int calamityGaze = tag.getInt("calamityGaze");
                    int calamityUndeadArmy = tag.getInt("calamityUndeadArmy");
                    int calamityBabyZombie = tag.getInt("calamityBabyZombie");
                    int calamityWindArmorRemoval = tag.getInt("calamityWindArmorRemoval");
                    int calamityBreeze = tag.getInt("calamityBreeze");
                    int calamityWave = tag.getInt("calamityWave");
                    int calamityExplosion = tag.getInt("calamityExplosion");
                    int calamityTornado = tag.getInt("calamityTornado");
                    Random random1 = new Random();
                    double surfaceBigY = livingEntity.getY();
                    double surfaceMediumY = livingEntity.getY();
                    double surfaceSmallY = livingEntity.getY();
                    double bigRandomX = livingEntity.getX();
                    double bigRandomZ = livingEntity.getZ();
                    double mediumRandomX = livingEntity.getX();
                    double mediumRandomZ = livingEntity.getZ();
                    double smallRandomX = livingEntity.getX();
                    double smallRandomZ = livingEntity.getZ();
                    if (random1.nextInt(2) == 1) {
                        bigRandomX = livingEntity.getX() - 80;
                        bigRandomZ = livingEntity.getZ() - 80;
                        mediumRandomX = livingEntity.getX() - 50;
                        mediumRandomZ = livingEntity.getZ() - 50;
                        smallRandomX = livingEntity.getX() - 25;
                        smallRandomZ = livingEntity.getZ() - 25;
                        surfaceBigY = livingEntity.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos((int) bigRandomX, 0, (int) bigRandomZ)).getY();
                        surfaceMediumY = livingEntity.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos((int) mediumRandomX, 0, (int) mediumRandomZ)).getY();
                        surfaceSmallY = livingEntity.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos((int) smallRandomX, 0, (int) smallRandomZ)).getY();


                    } else {
                        bigRandomX = livingEntity.getX() + 80;
                        bigRandomZ = livingEntity.getZ() + 80;
                        mediumRandomX = livingEntity.getX() + 50;
                        mediumRandomZ = livingEntity.getZ() + 50;
                        smallRandomX = livingEntity.getX() + 25;
                        smallRandomZ = livingEntity.getZ() + 25;
                        surfaceBigY = livingEntity.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos((int) bigRandomX, 0, (int) bigRandomZ)).getY();
                        surfaceMediumY = livingEntity.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos((int) mediumRandomX, 0, (int) mediumRandomZ)).getY();
                        surfaceSmallY = livingEntity.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos((int) smallRandomX, 0, (int) smallRandomZ)).getY();
                    }
                    if (calamityMeteor == 16) {
                        tag.putInt("calamityMeteorX", (int) livingEntity.getX());
                        tag.putInt("calamityMeteorY", (int) livingEntity.getY());
                        tag.putInt("calamityMeteorZ", (int) livingEntity.getZ());
                        mob.getNavigation().moveTo(bigRandomX, surfaceBigY, bigRandomZ, 2.5);
                        for (Player pPlayer : livingEntity.level().getEntitiesOfClass(Player.class, livingEntity.getBoundingBox().inflate(75))) {
                            pPlayer.sendSystemMessage(Component.literal("<" + livingEntity.getName() + ">:" + "A METEOR WILL FALL AT (" + (int) livingEntity.getX() + "," + (int) livingEntity.getY() + "," + (int) livingEntity.getZ() + ") IN 15 SECONDS").withStyle(ChatFormatting.DARK_RED).withStyle(ChatFormatting.BOLD));
                        }
                    }
                    if (calamityLightningStorm == 16) {
                        tag.putInt("calamityLightningStormX", (int) livingEntity.getX());
                        tag.putInt("calamityLightningStormY", (int) livingEntity.getY());
                        tag.putInt("calamityLightningStormZ", (int) livingEntity.getZ());
                        mob.getNavigation().moveTo(bigRandomX, surfaceBigY, bigRandomZ, 2.5);
                        for (Player pPlayer : livingEntity.level().getEntitiesOfClass(Player.class, livingEntity.getBoundingBox().inflate(75))) {
                            pPlayer.sendSystemMessage(Component.literal("<" + livingEntity.getName() + ">:" + "A LIGHTNING STORM WILL START AT (" + (int) livingEntity.getX() + "," + (int) livingEntity.getY() + "," + (int) livingEntity.getZ() + ") IN 15 SECONDS").withStyle(ChatFormatting.DARK_RED).withStyle(ChatFormatting.BOLD));
                        }
                    }
                    if (calamityTornado == 16) {
                        tag.putInt("calamityTornadoX", (int) livingEntity.getX());
                        tag.putInt("calamityTornadoY", (int) livingEntity.getY());
                        tag.putInt("calamityTornadoZ", (int) livingEntity.getZ());
                        mob.getNavigation().moveTo(bigRandomX, surfaceBigY, bigRandomZ, 2.5);
                        for (Player pPlayer : livingEntity.level().getEntitiesOfClass(Player.class, livingEntity.getBoundingBox().inflate(75))) {
                            pPlayer.sendSystemMessage(Component.literal("<" + livingEntity.getName() + ">:" + "A TORNADO WILL SPAWN AT (" + (int) livingEntity.getX() + "," + (int) livingEntity.getY() + "," + (int) livingEntity.getZ() + ") IN 15 SECONDS").withStyle(ChatFormatting.DARK_RED).withStyle(ChatFormatting.BOLD));
                        }
                    }
                    if (calamityWave == 11) {
                        tag.putInt("calamityWaveX", (int) livingEntity.getX());
                        tag.putInt("calamityWaveY", (int) livingEntity.getY());
                        tag.putInt("calamityWaveZ", (int) livingEntity.getZ());
                        mob.getNavigation().moveTo(mediumRandomX, surfaceMediumY, mediumRandomZ, 2.5);
                        for (Player pPlayer : livingEntity.level().getEntitiesOfClass(Player.class, livingEntity.getBoundingBox().inflate(50))) {
                            pPlayer.sendSystemMessage(Component.literal("<" + livingEntity.getName() + ">:" + "A HEAT WAVE WILL PASS BY AT (" + (int) livingEntity.getX() + "," + (int) livingEntity.getY() + "," + (int) livingEntity.getZ() + ") IN 10 SECONDS").withStyle(ChatFormatting.RED).withStyle(ChatFormatting.BOLD));
                        }
                    }
                    if (calamityBreeze == 11) {
                        tag.putInt("calamityBreezeX", (int) livingEntity.getX());
                        tag.putInt("calamityBreezeY", (int) livingEntity.getY());
                        tag.putInt("calamityBreezeZ", (int) livingEntity.getZ());
                        mob.getNavigation().moveTo(mediumRandomX, surfaceMediumY, mediumRandomZ, 2.5);
                        for (Player pPlayer : livingEntity.level().getEntitiesOfClass(Player.class, livingEntity.getBoundingBox().inflate(50))) {
                            pPlayer.sendSystemMessage(Component.literal("<" + livingEntity.getName() + ">:" + "A FREEZING BREEZE WILL PASS BY AT (" + (int) livingEntity.getX() + "," + (int) livingEntity.getY() + "," + (int) livingEntity.getZ() + ") IN 10 SECONDS").withStyle(ChatFormatting.RED).withStyle(ChatFormatting.BOLD));
                        }
                    }
                    if (calamityGroundTremor == 11) {
                        tag.putInt("calamityGroundTremorX", (int) livingEntity.getX());
                        tag.putInt("calamityGroundTremorY", (int) livingEntity.getY());
                        tag.putInt("calamityGroundTremorZ", (int) livingEntity.getZ());
                        mob.getNavigation().moveTo(mediumRandomX, surfaceMediumY, mediumRandomZ, 2.5);
                        for (Player pPlayer : livingEntity.level().getEntitiesOfClass(Player.class, livingEntity.getBoundingBox().inflate(50))) {
                            pPlayer.sendSystemMessage(Component.literal("<" + livingEntity.getName() + ">:" + "A TREMOR WILL OCCUR AT (" + (int) livingEntity.getX() + "," + (int) livingEntity.getY() + "," + (int) livingEntity.getZ() + ") IN 10 SECONDS").withStyle(ChatFormatting.RED).withStyle(ChatFormatting.BOLD));
                        }
                    }
                    if (calamityGaze == 11) {
                        tag.putInt("calamityGazeX", (int) livingEntity.getX());
                        tag.putInt("calamityGazeY", (int) livingEntity.getY());
                        tag.putInt("calamityGazeZ", (int) livingEntity.getZ());
                        mob.getNavigation().moveTo(mediumRandomX, surfaceMediumY, mediumRandomZ, 2.5);
                        for (Player pPlayer : livingEntity.level().getEntitiesOfClass(Player.class, livingEntity.getBoundingBox().inflate(50))) {
                            pPlayer.sendSystemMessage(Component.literal("<" + livingEntity.getName() + ">:" + "AN EVIL EXISTENCE WILL CORRUPT THE AREA AT (" + (int) livingEntity.getX() + "," + (int) livingEntity.getY() + "," + (int) livingEntity.getZ() + ") IN 10 SECONDS").withStyle(ChatFormatting.RED).withStyle(ChatFormatting.BOLD));
                        }
                    }
                    if (calamityWindArmorRemoval == 11) {
                        tag.putInt("calamityWindArmorRemovalX", (int) livingEntity.getX());
                        tag.putInt("calamityWindArmorRemovalY", (int) livingEntity.getY());
                        tag.putInt("calamityWindArmorRemovalZ", (int) livingEntity.getZ());
                        mob.getNavigation().moveTo(mediumRandomX, surfaceMediumY, mediumRandomZ, 2.5);
                        for (Player pPlayer : livingEntity.level().getEntitiesOfClass(Player.class, livingEntity.getBoundingBox().inflate(50))) {
                            pPlayer.sendSystemMessage(Component.literal("<" + livingEntity.getName() + ">:" + "A GUST OF WIND WILL TAKE AWAY ALL ARMOR AT (" + (int) livingEntity.getX() + "," + (int) livingEntity.getY() + "," + (int) livingEntity.getZ() + ") IN 10 SECONDS").withStyle(ChatFormatting.RED).withStyle(ChatFormatting.BOLD));
                        }
                    }
                    if (calamityExplosion == 11) {
                        tag.putInt("calamityExplosionX", (int) livingEntity.getX());
                        tag.putInt("calamityExplosionY", (int) livingEntity.getY());
                        tag.putInt("calamityExplosionZ", (int) livingEntity.getZ());
                        mob.getNavigation().moveTo(mediumRandomX, surfaceMediumY, mediumRandomZ, 2.5);
                        for (Player pPlayer : livingEntity.level().getEntitiesOfClass(Player.class, livingEntity.getBoundingBox().inflate(50))) {
                            pPlayer.sendSystemMessage(Component.literal("<" + livingEntity.getName() + ">:" + "AN EXPLOSION WILL OCCUR AT (" + (int) livingEntity.getX() + "," + (int) livingEntity.getY() + "," + (int) livingEntity.getZ() + ") IN 10 SECONDS").withStyle(ChatFormatting.RED).withStyle(ChatFormatting.BOLD));
                        }
                    }
                    if (calamityLightningBolt == 6) {
                        tag.putInt("calamityLightningBoltX", (int) livingEntity.getX());
                        tag.putInt("calamityLightningBoltY", (int) livingEntity.getY());
                        tag.putInt("calamityLightningBoltZ", (int) livingEntity.getZ());
                        mob.getNavigation().moveTo(smallRandomX, surfaceSmallY, smallRandomX, 2.5);
                        for (Player pPlayer : livingEntity.level().getEntitiesOfClass(Player.class, livingEntity.getBoundingBox().inflate(20))) {
                            pPlayer.sendSystemMessage(Component.literal("<" + livingEntity.getName() + ">:" + "A LIGHTNING BOLT WILL STRIKE AT (" + (int) livingEntity.getX() + "," + (int) livingEntity.getY() + "," + (int) livingEntity.getZ() + ") IN 5 SECONDS").withStyle(ChatFormatting.GRAY).withStyle(ChatFormatting.BOLD));
                        }
                    }
                    if (calamityUndeadArmy == 6) {
                        tag.putInt("calamityUndeadArmyX", (int) livingEntity.getX());
                        tag.putInt("calamityUndeadArmyY", (int) livingEntity.getY());
                        tag.putInt("calamityUndeadArmyZ", (int) livingEntity.getZ());
                        mob.getNavigation().moveTo(smallRandomX, surfaceSmallY, smallRandomX, 2.5);
                        for (Player pPlayer : livingEntity.level().getEntitiesOfClass(Player.class, livingEntity.getBoundingBox().inflate(20))) {
                            pPlayer.sendSystemMessage(Component.literal("<" + livingEntity.getName() + ">:" + "AN UNDEAD ARMY WILL RISE AT (" + (int) livingEntity.getX() + "," + (int) livingEntity.getY() + "," + (int) livingEntity.getZ() + ") IN 5 SECONDS").withStyle(ChatFormatting.GRAY).withStyle(ChatFormatting.BOLD));
                        }
                    }
                    if (calamityBabyZombie == 6) {
                        tag.putInt("calamityBabyZombieX", (int) livingEntity.getX());
                        tag.putInt("calamityBabyZombieY", (int) livingEntity.getY());
                        tag.putInt("calamityBabyZombieZ", (int) livingEntity.getZ());
                        mob.getNavigation().moveTo(smallRandomX, surfaceSmallY, smallRandomX, 2.5);
                        for (Player pPlayer : livingEntity.level().getEntitiesOfClass(Player.class, livingEntity.getBoundingBox().inflate(20))) {
                            pPlayer.sendSystemMessage(Component.literal("<" + livingEntity.getName() + ">:" + "A STRENGTHENED ZOMBIE WILL SPAWN AT (" + (int) livingEntity.getX() + "," + (int) livingEntity.getY() + "," + (int) livingEntity.getZ() + ") IN 5 SECONDS").withStyle(ChatFormatting.GRAY).withStyle(ChatFormatting.BOLD));
                        }
                    }
                }

            }
        }
        MonsterClass.monsterPassive(event);
        if (livingEntity.tickCount % 3 == 0 && sequence <= 7) {
            int reverseChance = (int) (Math.random() * 20 - sequence);
            for (Projectile pProjectile : livingEntity.level().getEntitiesOfClass(Projectile.class, livingEntity.getBoundingBox().inflate(100))) {
                if (pProjectile.getPersistentData().getInt("monsterReverseProjectiles") == 0) {
                    if (pProjectile instanceof Arrow arrow && arrow.tickCount >= 80) {
                        continue;
                    }
                    if (pProjectile.getOwner() instanceof LivingEntity owner && BeyonderUtil.currentPathwayAndSequenceMatchesNoException(owner, BeyonderClassInit.SAILOR.get(), 0)) {
                        continue;
                    }
                    if (reverseChance >= 10) {
                        float scale = ScaleTypes.BASE.getScaleData(pProjectile).getScale();
                        double maxDistance = 6 * scale;
                        double deltaX = Math.abs(pProjectile.getX() - livingEntity.getX());
                        double deltaY = Math.abs(pProjectile.getY() - livingEntity.getY());
                        double deltaZ = Math.abs(pProjectile.getZ() - livingEntity.getZ());
                        if ((deltaX <= maxDistance && deltaY <= maxDistance && deltaZ <= maxDistance) && pProjectile.getOwner() != livingEntity) {
                            double x = pProjectile.getDeltaMovement().x() * -1;
                            double y = pProjectile.getDeltaMovement().y() * -1;
                            double z = pProjectile.getDeltaMovement().z() * -1;
                            pProjectile.setDeltaMovement(x, y, z);
                            pProjectile.hurtMarked = true;
                            if (livingEntity instanceof Player player) {
                                player.displayClientMessage(Component.literal("A strong breeze luckily reversed a projectile headed towards you").withStyle(ChatFormatting.BOLD).withStyle(ChatFormatting.GREEN), true);
                            }
                        }
                    }
                    pProjectile.getPersistentData().putInt("monsterReverseProjectiles", 60);
                } else {
                    pProjectile.getPersistentData().putInt("monsterReverseProjectiles", pProjectile.getPersistentData().getInt("windDodgeProjectilesCounter") - 1);
                }
            }
        }
        if (livingEntity.tickCount % 20 == 0) {
            if (livingEntity instanceof Player) {
                if (sequence == 8 || sequence == 7) {
                    if (livingEntity.getMainHandItem().getItem() instanceof SwordItem) {
                        applyMobEffect(livingEntity, MobEffects.MOVEMENT_SPEED, 60, speed + 1, true, true);
                    }
                    if (livingEntity.getMainHandItem().getItem() instanceof AxeItem) {
                        applyMobEffect(livingEntity, MobEffects.DAMAGE_BOOST, 60, strength + 1, true, true);
                    }
                    if (livingEntity.getMainHandItem().getItem() instanceof PickaxeItem || livingEntity.getMainHandItem().getItem() instanceof ShovelItem) {
                        applyMobEffect(livingEntity, MobEffects.DIG_SPEED, 60, 1, true, true);
                    }
                    if (livingEntity.getMainHandItem().getItem() instanceof BowItem || livingEntity.getMainHandItem().getItem() instanceof CrossbowItem) {
                        applyMobEffect(livingEntity, MobEffects.MOVEMENT_SPEED, 60, speed + 1, true, true);
                    }
                    if (livingEntity.getMainHandItem().getItem() instanceof ShieldItem || livingEntity.getOffhandItem().getItem() instanceof ShieldItem) {
                        applyMobEffect(livingEntity, MobEffects.DAMAGE_RESISTANCE, 60, resistance + 1, true, true);
                    }
                } else if (sequence == 6 || sequence == 5) {
                    if (livingEntity.getMainHandItem().getItem() instanceof SwordItem) {
                        applyMobEffect(livingEntity, MobEffects.MOVEMENT_SPEED, 60, speed + 1, true, true);
                        applyMobEffect(livingEntity, MobEffects.DIG_SPEED, 60, 0, true, true);
                    }
                    if (livingEntity.getMainHandItem().getItem() instanceof AxeItem) {
                        applyMobEffect(livingEntity, MobEffects.DAMAGE_BOOST, 60, strength + 1, true, true);
                        applyMobEffect(livingEntity, MobEffects.DAMAGE_RESISTANCE, 60, resistance + 1, true, true);
                    }
                    if (livingEntity.getMainHandItem().getItem() instanceof PickaxeItem || livingEntity.getMainHandItem().getItem() instanceof ShovelItem) {
                        applyMobEffect(livingEntity, MobEffects.DIG_SPEED, 60, 2, true, true);
                    }
                    if (livingEntity.getMainHandItem().getItem() instanceof BowItem || livingEntity.getMainHandItem().getItem() instanceof CrossbowItem) {
                        applyMobEffect(livingEntity, MobEffects.MOVEMENT_SPEED, 60, speed + 1, true, true);
                    }
                    if (livingEntity.getMainHandItem().getItem() instanceof ShieldItem || livingEntity.getOffhandItem().getItem() instanceof ShieldItem) {
                        applyMobEffect(livingEntity, MobEffects.DAMAGE_RESISTANCE, 60, resistance + 1, true, true);
                    }
                } else if (sequence <= 4) {
                    if (livingEntity.getMainHandItem().getItem() instanceof SwordItem) {
                        applyMobEffect(livingEntity, MobEffects.MOVEMENT_SPEED, 60, speed + 2, true, true);
                        applyMobEffect(livingEntity, MobEffects.DIG_SPEED, 60, 0, true, true);
                    }
                    if (livingEntity.getMainHandItem().getItem() instanceof AxeItem) {
                        applyMobEffect(livingEntity, MobEffects.DAMAGE_BOOST, 60, strength + 1, true, true);
                        applyMobEffect(livingEntity, MobEffects.DAMAGE_RESISTANCE, 60, resistance + 1, true, true);
                    }
                    if (livingEntity.getMainHandItem().getItem() instanceof PickaxeItem || livingEntity.getMainHandItem().getItem() instanceof ShovelItem) {
                        applyMobEffect(livingEntity, MobEffects.DIG_SPEED, 60, 3, true, true);
                    }
                    if (livingEntity.getMainHandItem().getItem() instanceof BowItem || livingEntity.getMainHandItem().getItem() instanceof CrossbowItem) {
                        applyMobEffect(livingEntity, MobEffects.MOVEMENT_SPEED, 60, speed + 2, true, true);
                        applyMobEffect(livingEntity, MobEffects.REGENERATION, 60, regen + 1, true, true);
                    }
                    if (livingEntity.getMainHandItem().getItem() instanceof ShieldItem || livingEntity.getOffhandItem().getItem() instanceof ShieldItem) {
                        applyMobEffect(livingEntity, MobEffects.DAMAGE_RESISTANCE, 60, resistance + 2, true, true);
                    }
                }
            } else {
                applyRandomWeaponEffects(livingEntity, sequence, speed, regen, resistance, strength);
            }
        }
    }

    @Override
    public String getID() {
        return "MonsterTickEventID";
    }

    private void applyRandomWeaponEffects(LivingEntity entity, int sequenceLevel, int speed, int regen, int resistance, int strength) {
        String weaponType = getOrSetRandomWeaponType(entity);
        switch (weaponType) {
            case "sword":
                applySwordEffects(entity, sequenceLevel, speed);
                break;
            case "axe":
                applyAxeEffects(entity, sequenceLevel, strength, resistance);
                break;
            case "pickaxe":
                applyPickaxeEffects(entity, sequenceLevel, speed);
                break;
            case "bow":
                applyBowEffects(entity, sequenceLevel, speed, regen);
                break;
            case "shield":
                applyShieldEffects(entity, sequenceLevel, resistance);
                break;
        }
    }

    private String getOrSetRandomWeaponType(LivingEntity entity) {
        CompoundTag persistentData = entity.getPersistentData();
        String weaponType = persistentData.getString("randomWeaponType");

        if (weaponType.isEmpty()) {
            // Select a random weapon type and store it persistently
            String[] weaponTypes = {"sword", "axe", "pickaxe", "bow", "shield"};
            weaponType = weaponTypes[entity.getRandom().nextInt(weaponTypes.length)];
            persistentData.putString("randomWeaponType", weaponType);
        }

        return weaponType;
    }

    private void applySwordEffects(LivingEntity entity, int sequenceLevel, int speed) {
        if (sequenceLevel == 8 || sequenceLevel == 7) {
            applyMobEffect(entity, MobEffects.MOVEMENT_SPEED, 60, speed + 1, true, true);
        } else if (sequenceLevel == 6 || sequenceLevel == 5) {
            applyMobEffect(entity, MobEffects.MOVEMENT_SPEED, 60, speed + 1, true, true);
            applyMobEffect(entity, MobEffects.DIG_SPEED, 60, 0, true, true);
        } else if (sequenceLevel <= 4) {
            applyMobEffect(entity, MobEffects.MOVEMENT_SPEED, 60, speed + 2, true, true);
            applyMobEffect(entity, MobEffects.DIG_SPEED, 60, 0, true, true);
        }
    }

    private void applyAxeEffects(LivingEntity entity, int sequenceLevel, int strength, int resistance) {
        if (sequenceLevel == 8 || sequenceLevel == 7) {
            applyMobEffect(entity, MobEffects.DAMAGE_BOOST, 60, strength + 1, true, true);
        } else if (sequenceLevel == 6 || sequenceLevel == 5) {
            applyMobEffect(entity, MobEffects.DAMAGE_BOOST, 60, strength + 1, true, true);
            applyMobEffect(entity, MobEffects.DAMAGE_RESISTANCE, 60, resistance + 1, true, true);
        } else if (sequenceLevel <= 4) {
            applyMobEffect(entity, MobEffects.DAMAGE_BOOST, 60, strength + 1, true, true);
            applyMobEffect(entity, MobEffects.DAMAGE_RESISTANCE, 60, resistance + 1, true, true);
        }
    }

    private void applyPickaxeEffects(LivingEntity entity, int sequenceLevel, int speed) {
        if (sequenceLevel == 8 || sequenceLevel == 7) {
            applyMobEffect(entity, MobEffects.MOVEMENT_SPEED, 60, speed + 1, true, true);

        } else if (sequenceLevel == 6 || sequenceLevel == 5) {
            applyMobEffect(entity, MobEffects.MOVEMENT_SPEED, 60, speed + 2, true, true);

        } else if (sequenceLevel <= 4) {
            applyMobEffect(entity, MobEffects.MOVEMENT_SPEED, 60, speed + 3, true, true);
        }
    }

    private void applyBowEffects(LivingEntity entity, int sequenceLevel, int speed, int regen) {
        if (sequenceLevel == 8 || sequenceLevel == 7) {
            applyMobEffect(entity, MobEffects.MOVEMENT_SPEED, 60, speed + 1, true, true);
        } else if (sequenceLevel == 6 || sequenceLevel == 5) {
            applyMobEffect(entity, MobEffects.MOVEMENT_SPEED, 60, speed + 1, true, true);
        } else if (sequenceLevel <= 4) {
            applyMobEffect(entity, MobEffects.MOVEMENT_SPEED, 60, speed + 2, true, true);
            applyMobEffect(entity, MobEffects.REGENERATION, 60, regen + 1, true, true);
        }
    }

    private void applyShieldEffects(LivingEntity entity, int sequenceLevel, int resistance) {
        if (sequenceLevel == 8 || sequenceLevel == 7) {
            applyMobEffect(entity, MobEffects.DAMAGE_RESISTANCE, 60, resistance + 1, true, true);
        } else if (sequenceLevel == 6 || sequenceLevel == 5) {
            applyMobEffect(entity, MobEffects.DAMAGE_RESISTANCE, 60, resistance + 1, true, true);
        } else if (sequenceLevel <= 4) {
            applyMobEffect(entity, MobEffects.DAMAGE_RESISTANCE, 60, resistance + 1, true, true);
        }
    }
}
