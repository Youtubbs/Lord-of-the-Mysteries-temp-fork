package net.swimmingtuna.lotm.capabilities.sleep_data;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EFunctions;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EventManager;

import java.util.Optional;

public class SleepUtils {
    public enum SLEEP_LEVEL{
        AWAKE,
        TIRED,
        VERY_TIRED,
        SLEEPY,
        LIGHT_SLEEP,
        DEEP_SLEEP
    }

    public static Optional<ISleepDataCapability> getSleepData(LivingEntity entity){
        return entity.getCapability(SleepDataProvider.SLEEP_DATA).resolve();
    }

    public static boolean hasTickPercentage(LivingEntity entity){
        return getSleepData(entity).map(data -> data.sleepPercentage() > 0).orElse(false);
    }

    public static float getSleepPercentage(LivingEntity entity){
        return getSleepData(entity).map(ISleepDataCapability::sleepPercentage).orElse(0f);
    }

    public static int getTimePerSleepTick(LivingEntity entity){
        return getSleepData(entity).map(ISleepDataCapability::timePerSleepTick).orElse(0);
    }

    private static float roundPercentage(float value){
        return Math.round(value * 100f) / 100f;
    }

    public static void setSleepPercentage(LivingEntity entity, float percentage){
        entity.getCapability(SleepDataProvider.SLEEP_DATA).ifPresent(data -> {
            data.setSleepPercentage(Math.max(0f, Math.min(1.0f, roundPercentage(percentage))));
        });
        EventManager.addToRegularLoop(entity, EFunctions.SLEEP_TICK.get());
    }

    public static void addSleepPercentage(LivingEntity entity, float percentage){
        setSleepPercentage(entity, getSleepPercentage(entity) + percentage);
    }

    public static void decreaseTickPercentage(LivingEntity entity){
        float newValue = Math.max(0f, getSleepPercentage(entity) - 0.01f);
        setSleepPercentage(entity, roundPercentage(newValue));
    }

    public static void setTimePerSleepTick(LivingEntity entity, int time){
        entity.getCapability(SleepDataProvider.SLEEP_DATA).ifPresent(data -> {
            data.setTimePerSleepTick(time);
        });
    }

    public static void increaseTimePerTick(LivingEntity entity){
        setTimePerSleepTick(entity, getTimePerSleepTick(entity) + 1);
    }

    public static void resetTimePerTick(LivingEntity entity){
        setTimePerSleepTick(entity, 0);
    }

    public static SLEEP_LEVEL getSleepLevel(float percentage){
        if(percentage < 0.2f) return SLEEP_LEVEL.AWAKE;
        else if(percentage < 0.4f) return SLEEP_LEVEL.TIRED;
        else if(percentage < 0.6f) return SLEEP_LEVEL.VERY_TIRED;
        else if(percentage < 0.8f) return SLEEP_LEVEL.SLEEPY;
        else if(percentage < 1f) return SLEEP_LEVEL.LIGHT_SLEEP;
        else return SLEEP_LEVEL.DEEP_SLEEP;
    }

    public static int getTimeForAwake(SLEEP_LEVEL sleepLevel){
        if(sleepLevel == SLEEP_LEVEL.AWAKE) return 5;
        else if(sleepLevel == SLEEP_LEVEL.TIRED) return 10;
        else if(sleepLevel == SLEEP_LEVEL.VERY_TIRED) return 15;
        else if(sleepLevel == SLEEP_LEVEL.SLEEPY) return 25;
        else if(sleepLevel == SLEEP_LEVEL.LIGHT_SLEEP) return 50;
        else return 10000;
    }

    public static void sleepTick(LivingEntity entity){
        Level level = entity.level();
        if(!level.isClientSide){
            float percentage = getSleepPercentage(entity);
            SLEEP_LEVEL sleepLevel = getSleepLevel(percentage);
            int timeBetweenTick = getTimeForAwake(sleepLevel);
            int timePerSleepTick = getTimePerSleepTick(entity);
            if(hasTickPercentage(entity)){
                if(timeBetweenTick != 10000){
                    if (timePerSleepTick > 0 && timePerSleepTick % timeBetweenTick == 0) {
                        decreaseTickPercentage(entity);
                        resetTimePerTick(entity);
                    }
                    increaseTimePerTick(entity);
                }
            }else{
                EventManager.removeFromRegularLoop(entity, EFunctions.SLEEP_TICK.get());
            }
            if(entity instanceof Player player){
                player.displayClientMessage(Component.literal("Level: " + getSleepLevel(percentage).name() + ", Percentage: " + percentage + ", Tick: " + timePerSleepTick + "/" + timeBetweenTick), true);
            }
        }
    }

    public static void damageSleep(){

    }
}