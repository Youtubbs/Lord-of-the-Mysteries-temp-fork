package net.swimmingtuna.lotm.blocks.stations.ritual_table.block;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.swimmingtuna.lotm.beyonder.api.BeyonderClass;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EFunctions;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EventManager;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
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
        DEITIES_SACRIFICIAL_ITEMS.put(new HashSet<>(Arrays.asList(Items.COAL, Items.WITHER_ROSE)), BeyonderClassInit.SLEEPLESS.get());
        DEITIES_NAMES.put(BeyonderClassInit.SLEEPLESS.get(), "Evernight Goddess");
        DEITIES_ANSWERS.put(BeyonderClassInit.SLEEPLESS.get(), new HashSet<>(Arrays.asList("sight", "strength", "restrain", "cleanse")));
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
                if (timer == 180){
                    player.displayClientMessage(Component.literal("<" + player.getDisplayName().getString() + "> "+ getDeityPraying(deity)[0]), false);
                }
                if (timer == 120){
                    player.displayClientMessage(Component.literal("<" + player.getDisplayName().getString() + "> "+ getDeityPraying(deity)[1]), false);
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
                applyMobEffect(entity, MobEffects.NIGHT_VISION, 12000, 0, false, false);
            }
            if (prayType.equals("strength")) {
                applyMobEffect(entity, MobEffects.DAMAGE_BOOST, 3600, 0, false,false);
                applyMobEffect(entity, MobEffects.MOVEMENT_SPEED, 3600, 0, false,false);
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
        }
    }

    public static void applyMobEffect(LivingEntity pPlayer, MobEffect mobEffect, int duration, int amplifier, boolean ambient, boolean visible) {
        MobEffectInstance currentEffect = pPlayer.getEffect(mobEffect);
        MobEffectInstance newEffect = new MobEffectInstance(mobEffect, duration, amplifier, ambient, visible);
        if (currentEffect == null) {
            pPlayer.addEffect(newEffect);
        } else if (currentEffect.getAmplifier() < amplifier) {
            pPlayer.addEffect(newEffect);
        } else if (currentEffect.getAmplifier() == amplifier && duration >= currentEffect.getDuration()) {
            pPlayer.addEffect(newEffect);
        }
    }

    public static String[] getDeityPraying(BeyonderClass deity){
        String[] parts;
        if(deity == BeyonderClassInit.SLEEPLESS.get()){
            parts = new String[]{"The Evernight Goddess that stands higher than the cosmos and more eternal than eternity...", "You are The Lady of Crimson, The Mother of Concealment, The Empress of Misfortune and Horror."};
        }else{
            parts = new String[]{};
        }
        return parts;
    }

    public static String getPrayPart(BeyonderClass deity, String pray){
        String part = "";
        if(deity == BeyonderClassInit.SLEEPLESS.get()){
            if(pray.equals("sight")){
                part = "Your child came to ask for the Blessing of Sight.";
            }
            if (pray.equals("strength")) {
                part = "Your child came to ask for the Blessing of Strength.";
            }
            if (pray.equals("restrain")) {
                part = "I pray you restrain the vessels of Evil near me.";
            }
        }
        return part;
    }

    public static String getDeityName(BeyonderClass deity){
        return DEITIES_NAMES.get(deity);
    }
}