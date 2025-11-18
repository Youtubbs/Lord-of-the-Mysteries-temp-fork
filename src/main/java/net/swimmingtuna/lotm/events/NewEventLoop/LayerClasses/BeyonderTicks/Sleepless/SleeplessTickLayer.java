package net.swimmingtuna.lotm.events.NewEventLoop.LayerClasses.BeyonderTicks.Sleepless;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.IFunction;
import net.swimmingtuna.lotm.util.BeyonderUtil;

public class SleeplessTickLayer implements IFunction {
    public static int speed = 0;
    public static int strength = 0;
    public static int haste = 0;
    public static int resistance = 0;
    public static int regeneration = 0;

    public static int slowness = 0;
    public static int weakness = 0;
    public static int miningFatigue = 0;

    @Override
    public void use(LivingEvent.LivingTickEvent event) {
        LivingEntity player = event.getEntity();
        if (player.tickCount % 60 != 0) return;
        int sequenceLevel = BeyonderUtil.getSequence(player);
        Level level = player.level();
        CompoundTag tag = player.getPersistentData();
        boolean isNight = level.isNight();
        boolean isDark = player.level().getMaxLocalRawBrightness(player.blockPosition()) <= 7;
        if(!level.isClientSide){
            handleNightEffects(player, sequenceLevel, isNight, isDark);
        }
    }

    public void handleNightEffects(LivingEntity player, int sequence, boolean isNight, boolean isDark){
        applyMobEffect(player, MobEffects.NIGHT_VISION, 300, 0, false, false);
        CompoundTag tag = player.getPersistentData();
        if(isNight || (isDark && sequence <= 4)) {
            if (sequence <= 4) {
                applyMobEffect(player, MobEffects.MOVEMENT_SPEED, 100, speed + 1, false, false);
                applyMobEffect(player, MobEffects.DIG_SPEED, 100, haste + 1, false, false);
                applyMobEffect(player, MobEffects.DAMAGE_RESISTANCE, 100, resistance + 1, false, false);
                applyMobEffect(player, MobEffects.DAMAGE_BOOST, 100, strength + 2, false, false);
                applyMobEffect(player, MobEffects.REGENERATION, 100, regeneration + 2, false, false);
                tag.putFloat("sleeplessNightBuff", 1.5f);
            } else if (sequence <= 6) {
                applyMobEffect(player, MobEffects.MOVEMENT_SPEED, 100, speed + 1, false, false);
                applyMobEffect(player, MobEffects.DIG_SPEED, 100, haste + 1, false, false);
                applyMobEffect(player, MobEffects.DAMAGE_RESISTANCE, 100, resistance + 1, false, false);
                applyMobEffect(player, MobEffects.DAMAGE_BOOST, 100, strength + 1, false, false);
                applyMobEffect(player, MobEffects.REGENERATION, 100, regeneration + 1, false, false);
                tag.putFloat("sleeplessNightBuff", 1.3f);
            } else {
                applyMobEffect(player, MobEffects.MOVEMENT_SPEED, 100, speed + 1, false, false);
                applyMobEffect(player, MobEffects.DIG_SPEED, 100, haste + 1, false, false);
                applyMobEffect(player, MobEffects.REGENERATION, 100, regeneration + 1, false, false);
                tag.putFloat("sleeplessNightBuff", 1.1f);
            }
        }else{
            applyMobEffect(player, MobEffects.MOVEMENT_SLOWDOWN, 100, slowness, false, false);
            applyMobEffect(player, MobEffects.WEAKNESS, 100, weakness, false, false);
            applyMobEffect(player, MobEffects.DIG_SLOWDOWN, 100, miningFatigue, false, false);
            tag.putFloat("sleeplessNightBuff", 0.9f);
        }
    }

    public void applyMobEffect(LivingEntity pPlayer, MobEffect mobEffect, int duration, int amplifier, boolean ambient, boolean visible) {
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

    @Override
    public String getID() {
        return "SleeplessTickEventID";
    }
}