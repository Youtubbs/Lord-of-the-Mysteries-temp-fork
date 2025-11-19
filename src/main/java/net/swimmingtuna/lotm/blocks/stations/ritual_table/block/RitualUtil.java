package net.swimmingtuna.lotm.blocks.stations.ritual_table.block;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.swimmingtuna.lotm.beyonder.api.BeyonderClass;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EFunctions;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EventManager;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Apprentice.TravelersDoor;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Spectator.EnvisionLocation;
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

        //Hanged Man and Paragon
    }

    @Nullable
    public static BeyonderClass getDeity(ItemStack[] sacrifices) {
        HashSet<Item> itemSacrifices = new HashSet<>();
        for(ItemStack stack : sacrifices){
            itemSacrifices.add(stack.getItem());
        }
        if(DEITIES_SACRIFICIAL_ITEMS.containsKey(itemSacrifices)) return DEITIES_SACRIFICIAL_ITEMS.get(itemSacrifices);
        return null;
    }

    @Nullable
    public static String getAnswer(BeyonderClass deity, String pray){
        pray = pray.toLowerCase().replace(" ", "_");
        HashSet<String> answers = DEITIES_ANSWERS.get(deity);
        if(answers.contains(pray)){
            return pray;
        }
        return null;
    }

    public static void prayTick(LivingEntity entity){
        CompoundTag tag = entity.getPersistentData();
        int timer = tag.getInt("prayTimerTick");
        BeyonderClass deity = BeyonderUtil.getPathwayFromName(tag.getString("pathwayPraying"));
        String prayType = tag.getString("prayType");
        if(timer > 0){
            if(entity instanceof Player player){
                if (timer == 240){
                    player.displayClientMessage(Component.literal("<" + player.getDisplayName().getString() + "> "+ getDeityPraying(deity)[0]), false);
                }
                if (timer == 180){
                    player.displayClientMessage(Component.literal("<" + player.getDisplayName().getString() + "> "+ getDeityPraying(deity)[1]), false);
                }
                if (timer == 120) {
                    player.displayClientMessage(Component.literal("<" + player.getDisplayName().getString() + "> "+ getDeityPraying(deity)[2]), false);
                }
                if (timer == 60){
                    player.displayClientMessage(Component.literal("<" + player.getDisplayName().getString() + "> "+ getPrayPart(deity, prayType)), false);
                }
            }
            tag.putInt("prayTimerTick", timer - 1);
        }else{
            doEffect(entity, deity, prayType);
            tag.remove("prayTimerTick");
            tag.remove("pathwayPraying");
            tag.remove("prayType");
            EventManager.removeFromRegularLoop(entity, EFunctions.RITUAL_PRAY_MESSAGES_TICK.get());
        }
    }

    public static void doEffect(LivingEntity entity, BeyonderClass deity, String prayType){
        Level level = entity.level();
        if(level.isClientSide)return;
        if(deity == BeyonderClassInit.SLEEPLESS.get()){
            if (prayType.equals("sight")){
                BeyonderUtil.applyMobEffect(entity, MobEffects.NIGHT_VISION, 12000, 0, false, false);
            }
            if (prayType.equals("strength")) {
                BeyonderUtil.applyMobEffect(entity, MobEffects.DAMAGE_BOOST, 3600, 0, false,false);
                BeyonderUtil.applyMobEffect(entity, MobEffects.MOVEMENT_SPEED, 3600, 0, false,false);
            }
            if (prayType.equals("restrain")) {
                for (LivingEntity living : BeyonderUtil.getNonAlliesNearby(entity, 40)) {
                    BeyonderUtil.applyParalysis(living, 120);
                }
            }
            if (prayType.equals("cleanse")) {
                for (LivingEntity living : entity.level().getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(40))) {
                    CompoundTag tag = living.getPersistentData();
                    double corruption = tag.getDouble("corruption");
                    tag.putDouble("corruption", Math.max(0, corruption - 30));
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
                for (LivingEntity living : BeyonderUtil.getNonAlliesNearby(entity, 20)) {
                    BeyonderUtil.applyBattleHypnotism(living, 200);
                }
            }
            if (prayType.equals("sight")){
                BeyonderUtil.applyMobEffect(entity, MobEffects.NIGHT_VISION, 12000, 0, false, false);
            }
            if (prayType.equals("strength")) {
                BeyonderUtil.applyMobEffect(entity, MobEffects.REGENERATION, 3600, 0, false,false);
                BeyonderUtil.applyMobEffect(entity, MobEffects.MOVEMENT_SPEED, 3600, 1, false,false);
            }
        } else if (deity == BeyonderClassInit.APPRENTICE.get()) {

        }
    }

    public static String getPrayPart(BeyonderClass deity, String pray){
        String part = "";
        if(deity == BeyonderClassInit.SLEEPLESS.get()){
            if(pray.equals("sight")){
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
        } else if (deity == BeyonderClassInit.SPECTATOR.get()){
            if (pray.equals("hide")) {
                part = "Your child requests for the Blessing of Stealth";
            }
            if (pray.equals("awe")) {
                part = "I pray you Awe those nearby with Your brilliance.";
            }
            if(pray.equals("sight")){
                part = "Your child requests for the Blessing of Sight.";
            }
            if (pray.equals("strength")) {
                part = "Your child requests for the Blessing of Strength.";
            }
            if (pray.equals("battle hypnosis")) {
                part = "I pray you hynotize my enemies.";
            }
        }
        return part;
    }


    public static String[] getDeityPraying(BeyonderClass deity){
        String[] parts = new String[]{"", "", ""};
        if(deity == BeyonderClassInit.SLEEPLESS.get()){
            parts = new String[]{"The Evernight Goddess that stands higher than the cosmos and more eternal than eternity...", "You are The Lady of Crimson, The Mother of Concealment, The Empress of Misfortune and Horror...", "Mistress of Repose and Silence."};
        } else if (deity == BeyonderClassInit.SPECTATOR.get()){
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
        } else if (deity == BeyonderClassInit.SAVANT.get()) {
            parts = new String[]{"Embodiment of Essence...", "Guardian of Craftsmen...", "Brilliance of Technology."};
        }
        return parts;
    }

    public static String getDeityName(BeyonderClass deity){
        return DEITIES_NAMES.get(deity);
    }
}