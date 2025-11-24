package net.swimmingtuna.lotm.blocks.stations.ritual_table.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.swimmingtuna.lotm.beyonder.api.BeyonderClass;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EFunctions;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EventManager;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Apprentice.TravelersDoor;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Warrior.LightOfDawn;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Warrior.MercuryCage;
import net.swimmingtuna.lotm.util.BeyonderUtil;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;

public class RitualUtil {
    public static HashMap<HashSet<Item>, BeyonderClass> DEITIES_SACRIFICIAL_ITEMS = new HashMap<>();
    public static HashMap<BeyonderClass, String> DEITIES_NAMES = new HashMap<>();
    public static HashMap<BeyonderClass, HashSet<String>> DEITIES_ANSWERS = new HashMap<>();

    static {
        DEITIES_SACRIFICIAL_ITEMS.put(new HashSet<>(Arrays.asList(Items.COAL_BLOCK, Items.BLUE_ORCHID)), BeyonderClassInit.SLEEPLESS.get());
        DEITIES_NAMES.put(BeyonderClassInit.SLEEPLESS.get(), "Evernight Goddess");
        DEITIES_ANSWERS.put(BeyonderClassInit.SLEEPLESS.get(), new HashSet<>(Arrays.asList("sight", "strength", "restrain", "cleanse", "conceal")));

        DEITIES_SACRIFICIAL_ITEMS.put(new HashSet<>(Arrays.asList(Items.INK_SAC, Items.BOOK)), BeyonderClassInit.SPECTATOR.get());
        DEITIES_NAMES.put(BeyonderClassInit.SPECTATOR.get(), "All-Seeing");
        DEITIES_ANSWERS.put(BeyonderClassInit.SPECTATOR.get(), new HashSet<>(Arrays.asList("hide", "awe", "battle hypnosis", "sight", "strength")));

        DEITIES_SACRIFICIAL_ITEMS.put(new HashSet<>(Arrays.asList(Items.SUNFLOWER, Items.CLOCK)), BeyonderClassInit.WARRIOR.get());
        DEITIES_NAMES.put(BeyonderClassInit.WARRIOR.get(), "God of Combat");
        DEITIES_ANSWERS.put(BeyonderClassInit.WARRIOR.get(), new HashSet<>(Arrays.asList("strength", "bathe", "glory", "protect", "cage")));

        DEITIES_SACRIFICIAL_ITEMS.put(new HashSet<>(Arrays.asList(Items.EMERALD, Items.RABBIT_FOOT)), BeyonderClassInit.MONSTER.get());
        DEITIES_NAMES.put(BeyonderClassInit.MONSTER.get(), "Snake of Mercury");
        DEITIES_ANSWERS.put(BeyonderClassInit.MONSTER.get(), new HashSet<>(Arrays.asList("luck", "misfortune", "wealth", "calamity", "illness")));

        DEITIES_SACRIFICIAL_ITEMS.put(new HashSet<>(Arrays.asList(Items.LIGHTNING_ROD, Items.DIAMOND)), BeyonderClassInit.SAILOR.get());
        DEITIES_NAMES.put(BeyonderClassInit.SAILOR.get(), "God of Storms");
        DEITIES_ANSWERS.put(BeyonderClassInit.SAILOR.get(), new HashSet<>(Arrays.asList("smite", "lightning", "flight", "strength", "swim")));

        DEITIES_SACRIFICIAL_ITEMS.put(new HashSet<>(Arrays.asList(Items.OAK_DOOR, Items.DIAMOND)), BeyonderClassInit.APPRENTICE.get());
        DEITIES_NAMES.put(BeyonderClassInit.APPRENTICE.get(), "Door of Doors");
        DEITIES_ANSWERS.put(BeyonderClassInit.APPRENTICE.get(), new HashSet<>(Arrays.asList("escape", "conceal", "freeze", "hide", "home")));

        DEITIES_SACRIFICIAL_ITEMS.put(new HashSet<>(Arrays.asList(Items.ROTTEN_FLESH, Items.BLACK_WOOL)), BeyonderClassInit.SECRETSSUPPLICANT.get());
        DEITIES_NAMES.put(BeyonderClassInit.SECRETSSUPPLICANT.get(), "True Creator");
        DEITIES_ANSWERS.put(BeyonderClassInit.SECRETSSUPPLICANT.get(), new HashSet<>(Arrays.asList("strength", "sacrifice", "mend", "shadow", "degeneration")));

        DEITIES_SACRIFICIAL_ITEMS.put(new HashSet<>(Arrays.asList(Items.GOLDEN_AXE, Items.IRON_PICKAXE)), BeyonderClassInit.CORPSECOLLECTOR.get());
        DEITIES_NAMES.put(BeyonderClassInit.CORPSECOLLECTOR.get(), "Death");
        DEITIES_ANSWERS.put(BeyonderClassInit.CORPSECOLLECTOR.get(), new HashSet<>(Arrays.asList("strength", "arise", "channel", "freeze", "soften")));
    }

    @Nullable
    public static BeyonderClass getDeity(ItemStack[] sacrifices) {
        HashSet<Item> itemSacrifices = new HashSet<>();
        for (ItemStack stack : sacrifices) {
            itemSacrifices.add(stack.getItem());
        }
        if (DEITIES_SACRIFICIAL_ITEMS.containsKey(itemSacrifices)) return DEITIES_SACRIFICIAL_ITEMS.get(itemSacrifices);
        return null;
    }

    @Nullable
    public static String getAnswer(BeyonderClass deity, String pray) {
        pray = pray.toLowerCase().replace(" ", "_");
        HashSet<String> answers = DEITIES_ANSWERS.get(deity);
        if (answers.contains(pray)) {
            return pray;
        }
        return null;
    }

    public static void prayTick(LivingEntity entity) {
        CompoundTag tag = entity.getPersistentData();
        int timer = tag.getInt("prayTimerTick");
        BeyonderClass deity = BeyonderUtil.getPathwayFromName(tag.getString("pathwayPraying"));
        String prayType = tag.getString("prayType");
        if (timer > 0) {
            if (entity instanceof Player player) {
                if (timer == 240) {
                    player.displayClientMessage(Component.literal("<" + player.getDisplayName().getString() + "> " + getDeityPraying(deity)[0]), false);
                }
                if (timer == 180) {
                    player.displayClientMessage(Component.literal("<" + player.getDisplayName().getString() + "> " + getDeityPraying(deity)[1]), false);
                }
                if (timer == 120) {
                    player.displayClientMessage(Component.literal("<" + player.getDisplayName().getString() + "> " + getDeityPraying(deity)[2]), false);
                }
                if (timer == 60) {
                    player.displayClientMessage(Component.literal("<" + player.getDisplayName().getString() + "> " + getPrayPart(deity, prayType)), false);
                }
            }
            tag.putInt("prayTimerTick", timer - 1);
        } else {
            doEffect(entity, deity, prayType);
            tag.remove("prayTimerTick");
            tag.remove("pathwayPraying");
            tag.remove("prayType");
            EventManager.removeFromRegularLoop(entity, EFunctions.RITUAL_PRAY_MESSAGES_TICK.get());
        }
    }

    public static void doEffect(LivingEntity entity, BeyonderClass deity, String prayType) {
        Level level = entity.level();
        if (level.isClientSide) return;
        CompoundTag tag = entity.getPersistentData();
        if (deity == BeyonderClassInit.SLEEPLESS.get()) {
            if (prayType.equals("sight")) {
                BeyonderUtil.applyMobEffect(entity, MobEffects.NIGHT_VISION, 12000, 0, false, false);
            }
            if (prayType.equals("strength")) {
                BeyonderUtil.applyMobEffect(entity, MobEffects.DAMAGE_BOOST, 3600, 0, false, false);
                BeyonderUtil.applyMobEffect(entity, MobEffects.MOVEMENT_SPEED, 3600, 0, false, false);
            }
            if (prayType.equals("restrain")) {
                for (LivingEntity living : BeyonderUtil.getNonAlliesNearby(entity, 40)) {
                    BeyonderUtil.applyParalysis(living, 120);
                }
            }
            if (prayType.equals("cleanse")) {
                for (LivingEntity living : entity.level().getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(40))) {
                    CompoundTag pTag = living.getPersistentData();
                    double corruption = pTag.getDouble("corruption");
                    pTag.putDouble("corruption", Math.max(0, corruption - 30));
                }
            }
            if (prayType.equals("conceal")) {
                BeyonderUtil.setInvisible(entity, true, 400);
            }
        } else if (deity == BeyonderClassInit.SPECTATOR.get()) {
            if (prayType.equals("hide")) {
                for (Mob mob : entity.level().getEntitiesOfClass(Mob.class, entity.getBoundingBox().inflate(40))) {
                    if (mob.getTarget() == entity) {
                        mob.setTarget(null);
                    }
                }
                BeyonderUtil.setInvisible(entity, true, 200);
            }
            if (prayType.equals("awe")) {
                for (LivingEntity living : BeyonderUtil.getNonAlliesNearby(entity, 20)) {
                    BeyonderUtil.applyAwe(entity, 100);
                    BeyonderUtil.applyMentalDamage(living, entity, 15.0f);
                }
            }
            if (prayType.equals("battle hypnosis")) {
                AABB boundingBox = new AABB(entity.getOnPos()).inflate(30);
                level.getEntitiesOfClass(LivingEntity.class, boundingBox, LivingEntity::isAlive).forEach(livingEntity -> {
                    if (livingEntity != entity) {
                        BeyonderUtil.applyBattleHypnotism(livingEntity, 160);
                    }
                });
            }
            if (prayType.equals("sight")) {
                BeyonderUtil.applyMobEffect(entity, MobEffects.NIGHT_VISION, 12000, 0, false, false);
            }
            if (prayType.equals("strength")) {
                BeyonderUtil.applyMobEffect(entity, MobEffects.REGENERATION, 3600, 0, false, false);
                BeyonderUtil.applyMobEffect(entity, MobEffects.MOVEMENT_SPEED, 3600, 1, false, false);
            }
        } else if (deity == BeyonderClassInit.APPRENTICE.get()) {
            if (prayType.equals("escape")) {
                if (tag.getInt("escapeTrickCount") < 2) {
                    tag.putInt("escapeTrickCount", 2);
                }
            }
            if (prayType.equals("conceal")) {
                tag.putInt("doorConcealment", 1201);
            }
            if (prayType.equals("freeze")) {
                for (LivingEntity target : BeyonderUtil.getNonAlliesNearby(entity, 30)) {
                    if (target.level() instanceof ServerLevel serverLevel) {
                        Vec3 sourcePos = entity.position().add(0, entity.getBbHeight() * 0.5, 0);
                        Vec3 targetPos = target.position().add(0, target.getBbHeight() * 0.5, 0);
                        double distance = sourcePos.distanceTo(targetPos);
                        Vec3 direction = targetPos.subtract(sourcePos).normalize();
                        int particleCount = (int) (distance * 5);
                        for (int i = 0; i < particleCount; i++) {
                            double progress = i / (double) particleCount;
                            Vec3 pos = sourcePos.add(direction.scale(distance * progress));
                            double offsetX = entity.getRandom().nextGaussian() * 0.02;
                            double offsetY = entity.getRandom().nextGaussian() * 0.02;
                            double offsetZ = entity.getRandom().nextGaussian() * 0.02;
                            serverLevel.sendParticles(ParticleTypes.SNOWFLAKE, pos.x, pos.y, pos.z, 1, offsetX, offsetY, offsetZ, 0.01);
                        }
                    }
                    BeyonderUtil.applyParalysis(target, 100);
                }
            }
            if (prayType.equals("hide")) {
                BeyonderUtil.setInvisible(entity, true, 100);
                for (Mob mob : entity.level().getEntitiesOfClass(Mob.class, entity.getBoundingBox().inflate(40))) {
                    if (mob.getTarget() == entity) {
                        mob.setTarget(null);
                    }
                }
            }
            if (prayType.equals("home")) {
                if (entity instanceof ServerPlayer player && player.getServer() != null) {
                    BlockPos pos;
                    if (player.getRespawnPosition() == null) {
                        pos = new BlockPos(0,70,0);
                    } else {
                        pos = player.getRespawnPosition();
                    }
                    ResourceKey<Level> destination = player.getRespawnDimension();
                    Level pLevel = TravelersDoor.getLevelFromId(player.getServer(), String.valueOf(destination), player.level());
                    TravelersDoor.spawnDoor(player, pos.getX(), pos.getY(), pos.getZ(), pLevel);
                }
            }
        } else if (deity == BeyonderClassInit.WARRIOR.get()) {
            if (prayType.equals("strength")) {
                BeyonderUtil.applyMobEffect(entity, MobEffects.DAMAGE_BOOST, 1200, 1, false, false);
            }
            if (prayType.equals("bathe")) {
                LightOfDawn.lightOfDawnRitual(entity);
            }
            if (prayType.equals("glory")) {
                for (LivingEntity living : BeyonderUtil.getNonAlliesNearby(entity, 20)) {
                    living.getPersistentData().putInt("twilightManifestation", 40);
                    living.getPersistentData().putInt("twilightManifestationSaveMovement", 1);
                }
            }
            if (prayType.equals("protect")) {
                tag.putInt("twilightGiantProtectionRitual", 500);
                EventManager.addToRegularLoop(entity, EFunctions.TWILIGHTGIANT_PROTECTION_RITUAL.get());
            }
            if (prayType.equals("cage")) {
                MercuryCage.mercuryCageRitual(entity);
            }
        } else if (deity == BeyonderClassInit.MONSTER.get()) {
            double luck = tag.getDouble("luck");
            double misfortune = tag.getDouble("misfortune");
            if (prayType.equals("luck")) {
                tag.putDouble("luck", luck + 20);
            }
            if (prayType.equals("misfortune")) {
                for (LivingEntity living : BeyonderUtil.getNonAlliesNearby(entity, 50)) {
                    living.getPersistentData().putDouble("misfortune", living.getPersistentData().getDouble("misfortune") + 20);
                }
            }
            if (prayType.equals("wealth")) {
                tag.putInt("luckDiamonds", 1200);
            }
            if (prayType.equals("calamity")) {
                float random = BeyonderUtil.getPositiveRandomInRange(900);
                if (random <= 5) {
                    tag.putInt("luckMeteor", 2);
                } else if (random <= 70) {
                    tag.putInt("luckLightningLOTM", 2);
                } else if (random <= 100) {
                    tag.putInt("cantUseAbility", tag.getInt("cantUseAbility") + 1);
                } else if (random <= 170) {
                    tag.putInt("luckParalysis", 2);
                } else if (random <= 240) {
                    tag.putInt("luckUnequipArmor", 2);
                } else if (random <= 260) {
                    tag.putInt("luckWarden", 2);
                } else if (random <= 300) {
                    tag.putInt("luckLightningMC", 2);
                } else if (random <= 380) {
                    tag.putInt("luckPoison", 2);
                } else if (random <= 395) {
                    tag.putInt("luckTornado", 2);
                } else if (random <= 440) {
                    tag.putInt("luckStone", 2);
                } else if (random <= 500) {
                    tag.putInt("luckDoubleDamage", tag.getInt("luckDoubleDamage") + 1);
                } else if (random <= 510) {
                    tag.putInt("calamityLightningStorm", 2);
                } else if (random <= 570) {
                    tag.putInt("calamityGroundTremor", 2);
                } else if (random <= 600) {
                    tag.putInt("calamityGaze", 2);
                } else if (random <= 650) {
                    tag.putInt("calamityUndeadArmy", 2);
                } else if (random <= 690) {
                    tag.putInt("calamityBabyZombie", 2);
                } else if (random <= 740) {
                    tag.putInt("calamityBreeze", 2);
                } else if (random <= 800) {
                    tag.putInt("calamityWave", 2);
                } else if (random <= 900) {
                    tag.putInt("calamityExplosion", 2);
                }
            }
            if (prayType.equals("illness")) {
                tag.putInt("luckAttackerPoisoned", tag.getInt("luckAttackerPoisoned") + 1);
            }
        } else if (deity == BeyonderClassInit.SAILOR.get()) {
            if (prayType.equals("smite")) {
                tag.putInt("sailorSmiteRitual", 5);
            }
            if (prayType.equals("lightning")) {
                for (LivingEntity living : BeyonderUtil.getNonAlliesNearby(entity, 30)) {
                    LightningBolt lightningBolt = new LightningBolt(EntityType.LIGHTNING_BOLT, living.level());
                    lightningBolt.moveTo(living.getX(), living.getY(), living.getZ());
                    lightningBolt.setDamage(15);
                    living.level().addFreshEntity(lightningBolt);
                }
            }
            if (prayType.equals("flight")) {
                BeyonderUtil.startFlying(entity, 0.08f, 400);
            }
            if (prayType.equals("strength")) {
                BeyonderUtil.applyMobEffect(entity, MobEffects.DAMAGE_BOOST, 2400, 0, false, false);
                BeyonderUtil.applyMobEffect(entity, MobEffects.REGENERATION, 2400, 0, false, false);
            }
            if (prayType.equals("swim")) {
                BeyonderUtil.applyMobEffect(entity, MobEffects.DOLPHINS_GRACE, 3600, 1, false, false);
            }
        } else if (deity == BeyonderClassInit.SECRETSSUPPLICANT.get()) {
            if (prayType.equals("strength")) {
                BeyonderUtil.applyMobEffect(entity, MobEffects.DAMAGE_BOOST, 2400, 1, false, false);
                BeyonderUtil.applyMobEffect(entity, MobEffects.DAMAGE_RESISTANCE, 2400, 0, false, false);
                BeyonderUtil.applyBleeding(entity,150,1);
            }
            if (prayType.equals("sacrifice")) {
                for (LivingEntity living : entity.level().getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(40))) {
                    living.setHealth(living.getHealth() - 10);
                }
            }
            if (prayType.equals("mend")) {
                entity.setHealth(Math.max(entity.getHealth(), entity.getMaxHealth() - 5));
                BeyonderUtil.removeBleeding(entity);
            }
            if (prayType.equals("shadow")) {

            }
            if (prayType.equals("degeneration")) {
                tag.putInt("secretsSupplicantWither", 10);
            }
        } else if (deity == BeyonderClassInit.CORPSECOLLECTOR.get()) {
            if (prayType.equals("strength")) {
                BeyonderUtil.applyMobEffect(entity, MobEffects.DAMAGE_BOOST, 1800, 1, false, false);
                BeyonderUtil.applyMobEffect(entity, MobEffects.DAMAGE_RESISTANCE, 1800, 0, false, false);
            }
            if (prayType.equals("arise")) {

            }
            if (prayType.equals("channel")) {

            }
            if (prayType.equals("freeze")) {
                for (LivingEntity target : BeyonderUtil.getNonAlliesNearby(entity, 30)) {
                    if (target.level() instanceof ServerLevel serverLevel) {
                        Vec3 sourcePos = entity.position().add(0, entity.getBbHeight() * 0.5, 0);
                        Vec3 targetPos = target.position().add(0, target.getBbHeight() * 0.5, 0);
                        double distance = sourcePos.distanceTo(targetPos);
                        Vec3 direction = targetPos.subtract(sourcePos).normalize();
                        int particleCount = (int) (distance * 5);
                        for (int i = 0; i < particleCount; i++) {
                            double progress = i / (double) particleCount;
                            Vec3 pos = sourcePos.add(direction.scale(distance * progress));
                            double offsetX = entity.getRandom().nextGaussian() * 0.02;
                            double offsetY = entity.getRandom().nextGaussian() * 0.02;
                            double offsetZ = entity.getRandom().nextGaussian() * 0.02;
                            serverLevel.sendParticles(ParticleTypes.SNOWFLAKE, pos.x, pos.y, pos.z, 1, offsetX, offsetY, offsetZ, 0.01);
                        }
                    }
                    BeyonderUtil.applyParalysis(target, 100);
                }
            }
            if (prayType.equals("soften")) {

            }
        }
    }

    public static String getPrayPart(BeyonderClass deity, String pray) {
        String part = "";
        if (deity == BeyonderClassInit.SLEEPLESS.get()) {
            if (pray.equals("sight")) {
                part = "Your child requests for the Blessing of Sight.";
            }
            if (pray.equals("strength")) {
                part = "Your child requests for the Blessing of Strength.";
            }
            if (pray.equals("restrain")) {
                part = "I pray you restrain the vessels of evil near me.";
            }
            if (pray.equals("cleanse")) {
                part = "I pray you cleanse the vessels of evil near me.";
            }
            if (pray.equals("conceal")) {
                part = "Your child requests for the Blessing of Concealment";
            }
        } else if (deity == BeyonderClassInit.SPECTATOR.get()) {
            if (pray.equals("hide")) {
                part = "Your child requests for the Blessing of Stealth";
            }
            if (pray.equals("awe")) {
                part = "I pray you Awe those nearby with Your brilliance.";
            }
            if (pray.equals("sight")) {
                part = "Your child requests for the Blessing of Sight.";
            }
            if (pray.equals("strength")) {
                part = "Your child requests for the Blessing of Strength.";
            }
            if (pray.equals("battle hypnosis")) {
                part = "I pray you hynotize my enemies.";
            }
        } else if (deity == BeyonderClassInit.WARRIOR.get()) {
            if (pray.equals("bathe")) {
                part = "Your child requests you bathe them in light.";
            }
            if (pray.equals("strength")) {
                part = "Your child requests for the Blessing of Strength.";
            }
            if (pray.equals("glory")) {
                part = "I pray you return my enemies to dust.";
            }
            if (pray.equals("cage")) {
                part = "I pray you create a cage for me to fight my foes in.";
            }
            if (pray.equals("protect")) {
                part = "Your child requests you protect him from evil.";
            }
        } else if (deity == BeyonderClassInit.MONSTER.get()) {
            if (pray.equals("luck")) {
                part = "Your child requests you bless them with luck.";
            }
            if (pray.equals("misfortune")) {
                part = "Your child requests you bless my enemies with misfortune.";
            }
            if (pray.equals("illness")) {
                part = "Your child prays you grant my next enemy an illness.";
            }
            if (pray.equals("wealth")) {
                part = "Your child wishes for wealth.";
            }
            if (pray.equals("calamity")) {
                part = "Your child wishes for an immediate calamity.";
            }
        } else if (deity == BeyonderClassInit.SAILOR.get()) {
            if (pray.equals("flight")) {
                part = "Your child requests for the Blessing of Flight.";
            }
            if (pray.equals("strength")) {
                part = "Your child requests for the Blessing of Stealth.";
            }
            if (pray.equals("swim")) {
                part = "Your child prays for the Blessing of the Sea.";
            }
            if (pray.equals("lightning")) {
                part = "Your child wishes for the Blessing of Lightning.";
            }
            if (pray.equals("smite")) {
                part = "Your child wishes use smite their enemies.";
            }
        } else if (deity == BeyonderClassInit.SAILOR.get()) {
            if (pray.equals("flight")) {
                part = "Your child requests for the Blessing of Flight.";
            }
            if (pray.equals("strength")) {
                part = "Your child requests for the Blessing of Stealth.";
            }
            if (pray.equals("swim")) {
                part = "Your child prays for the Blessing of the Sea.";
            }
            if (pray.equals("lightning")) {
                part = "Your child wishes for the Blessing of Lightning.";
            }
            if (pray.equals("smite")) {
                part = "Your child wishes use smite their enemies.";
            }
        } else if (deity == BeyonderClassInit.APPRENTICE.get()) {
            if (pray.equals("escape")) {
                part = "Your child wishes you assist him in escaping danger.";
            }
            if (pray.equals("conceal")) {
                part = "Your child requests for the Blessing of Concealment.";
            }
            if (pray.equals("freeze")) {
                part = "Your child wishes you his freeze his enemies.";
            }
            if (pray.equals("hide")) {
                part = "Your child wishes you hide him from his enemies.";
            }
            if (pray.equals("home")) {
                part = "Your child wishes you return him home.";
            }
        } else if (deity == BeyonderClassInit.SECRETSSUPPLICANT.get()) {
            if (pray.equals("strength")) {
                part = "Your devout believer requests you grant me Strength.";
            }
            if (pray.equals("sacrifice")) {
                part = "Your devout believer offers these sacrifices to you.";
            }
            if (pray.equals("mend")) {
                part = "Your devout believer implores you to mend his wounds.";
            }
            if (pray.equals("shadow")) {
                part = "Your devout believer implores you to bind my enemies with shadows.";
            }
            if (pray.equals("degeneration")) {
                part = "Your devour believer wishes for the Blessing of Degeneration.";
            }
        } else if (deity == BeyonderClassInit.CORPSECOLLECTOR.get()) {
            if (pray.equals("strength")) {
                part = "Your devout believer requests you grant me Strength.";
            }
            if (pray.equals("arise")) {
                part = "Your devout believer prays for the Blessing of Undead.";
            }
            if (pray.equals("channel")) {
                part = "Your devout believer implores a spirit to help him in combat.";
            }
            if (pray.equals("freeze")) {
                part = "Your devout believer implores you to create a frozen domain.";
            }
            if (pray.equals("soften")) {
                part = "Your devour believer implores you soften the ground near them.";
            }
        }
        return part;
    }
    public static String[] getDeityPraying(BeyonderClass deity) {
        String[] parts = new String[]{"", "", ""};
        if (deity == BeyonderClassInit.SLEEPLESS.get()) {
            parts = new String[]{"The Evernight Goddess that stands higher than the cosmos and more eternal than eternity...", "You are The Lady of Crimson, The Mother of Concealment, The Empress of Misfortune and Horror...", "Mistress of Repose and Silence."};
        } else if (deity == BeyonderClassInit.SPECTATOR.get()) {
            parts = new String[]{"The Author of Fate...", "The Cross that tampers wills...", "You are He who observes all and He who dictates all."};
        } else if (deity == BeyonderClassInit.APPRENTICE.get()) {
            parts = new String[]{"Great Door of All Doors...", "Guide of Endless Cosmos...", "Key to all Mysterious Worlds."};
        } else if (deity == BeyonderClassInit.SAILOR.get()) {
            parts = new String[]{"King of the Skies and Emperor of the Seas...", "Lord of the Calamity...", "God of the Storms."};
        } else if (deity == BeyonderClassInit.WARRIOR.get()) {
            parts = new String[]{"Symbol of Power and Glory, the Great Knight God...", "Master of War, Patron of Guns...", "Twilight of All Things."};
        } else if (deity == BeyonderClassInit.MONSTER.get()) {
            parts = new String[]{"The Embodiment of Luck, the Clairvoyant Monster...", "The Calamity that Spreads Misfortune, The Eyes that Look at Fate...", "The Keeper of Chaos and Madness."};
        } else if (deity == BeyonderClassInit.SECRETSSUPPLICANT.get()) {
            parts = new String[]{"The Lord that Created Everything...", "The Lord who Reigns Behind the Curtain of Shadows...", "The Degenerature Nature of all Living Things."};
        } else if (deity == BeyonderClassInit.CORPSECOLLECTOR.get()) {
            parts = new String[]{"The Essence of Death...", "Lord of the Dead...", "Final Home to all Living-beings."};
        }
        return parts;
    }

    public static String getDeityName(BeyonderClass deity) {
        return DEITIES_NAMES.get(deity);
    }

    public static void ritualAttack(LivingAttackEvent event) {
        DamageSource source = event.getSource();
        Entity entitySourceOwner = source.getEntity();
        Entity entitySource = source.getEntity();
        if (entitySource != null) {
            if (entitySourceOwner instanceof Projectile projectile && projectile.getOwner() != null) {
                entitySourceOwner = projectile.getOwner();
            }
        }
        LivingEntity attacked = event.getEntity();
        if (entitySourceOwner != null && !attacked.level().isClientSide()) {
            CompoundTag tag = entitySourceOwner.getPersistentData();
            if (entitySourceOwner.getPersistentData().getInt("sailorSmiteRitual") >= 1) {
                LightningBolt lightningBolt = new LightningBolt(EntityType.LIGHTNING_BOLT, attacked.level());
                lightningBolt.moveTo(attacked.getX(), attacked.getY(), attacked.getZ());
                lightningBolt.setDamage(6);
                attacked.level().addFreshEntity(lightningBolt);
                tag.putInt("sailorSmiteRitual", tag.getInt("sailorSmiteRitual") - 1);
            }
            if (entitySourceOwner.getPersistentData().getInt("secretsSupplicantWither") >= 1) {
                BeyonderUtil.applyMobEffect(attacked, MobEffects.WITHER, 200, 5, false,false);
                entitySourceOwner.getPersistentData().putInt("secretsSupplicantWither", entitySourceOwner.getPersistentData().getInt("secretsSupplicantWither") - 1);
            }
        }
    }
}