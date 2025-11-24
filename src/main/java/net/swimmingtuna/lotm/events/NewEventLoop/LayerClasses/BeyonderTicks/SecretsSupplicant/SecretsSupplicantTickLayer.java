package net.swimmingtuna.lotm.events.NewEventLoop.LayerClasses.BeyonderTicks.SecretsSupplicant;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.IFunction;
import net.swimmingtuna.lotm.util.BeyonderUtil;

public class SecretsSupplicantTickLayer implements IFunction {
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
        int sequence = BeyonderUtil.getSequence(player);
        Level level = player.level();
        CompoundTag tag = player.getPersistentData();
        if (!level.isClientSide()) {
            int kill = tag.getInt("secretsSupplicantKill");
            int sacrifice = tag.getInt("secretsSupplicantSacrifice");
            if (kill >= 1) {
                tag.putInt("secretsSupplicantKill", kill - 1);
            }
            if (tag.getInt("secretsSupplicantKill") == 0) {
                tag.putInt("secretsSupplicantSacrifice", 0);
            }
            int shiftTimeNeeded = 100;
            if (sequence == 7) {
                shiftTimeNeeded = 70;
            } else if (sequence == 5) {
                shiftTimeNeeded = 50;
            } else if (sequence == 4) {
                shiftTimeNeeded = 40;
            } else if (sequence == 3) {
                shiftTimeNeeded = 30;
            } else if (sequence == 2) {
                shiftTimeNeeded = 20;
            } else if (sequence == 1) {
                shiftTimeNeeded = 10;
            } else if (sequence == 0) {
                shiftTimeNeeded = 5;
            }
            if (sacrifice >= shiftTimeNeeded) {
                tag.putInt("secretsSupplicantSacrifice", 0);
                tag.putInt("secretsSupplicantKill", 0);
                player.setHealth(player.getHealth() + (player.getMaxHealth() / 10));
            } else if (sacrifice >= 1 && !player.isShiftKeyDown()) {
                tag.putInt("secretsSupplicantSacrifice", 0);
            }
        }
    }

    @Override
    public String getID() {
        return "SecretsSupplicantEventID";
    }
}