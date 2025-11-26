package net.swimmingtuna.lotm.events.NewEventLoop.LayerClasses.BeyonderTicks.SecretsSupplicant;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.IFunction;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import net.swimmingtuna.lotm.util.SpamClass;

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
            if (player.tickCount % 500 == 0 && player instanceof Player pPlayer) {
                SpamClass.sendMonsterMessage(pPlayer);
            }
            if (player.tickCount % 200 == 0 && player.getPersistentData().getBoolean("ignoreListening")) {
                boolean messageSent = false;
                for (LivingEntity livingEntity : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(80))) {
                    int pSequence = BeyonderUtil.getSequence(livingEntity);
                    boolean shouldCorrupt = sequence > 4 || !BeyonderUtil.isCloseSequence(player, livingEntity);
                    if (pSequence <= 4 && shouldCorrupt) {
                        double addAmount = Math.max(0, 80 - (pSequence * 15) - Math.min(20, player.distanceTo(livingEntity)));
                        tag.putDouble("corruption", tag.getDouble("corruption") + addAmount);
                        if (!messageSent) {
                            player.sendSystemMessage(Component.literal("You are being corrupted for being near a high level entity").withStyle(ChatFormatting.RED));
                            messageSent = true;
                        }
                    }
                }
            }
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