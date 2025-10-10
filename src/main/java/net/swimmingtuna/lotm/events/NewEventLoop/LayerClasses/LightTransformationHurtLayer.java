package net.swimmingtuna.lotm.events.NewEventLoop.LayerClasses;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EFunctions;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EventManager;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.IFunction;
import net.swimmingtuna.lotm.util.BeyonderUtil;

public class LightTransformationHurtLayer implements IFunction {
    @Override
    public void use(LivingEvent.LivingTickEvent event) {
        LivingEntity livingEntity = event.getEntity();
        if (!event.getEntity().level().isClientSide()) {
            CompoundTag tag = event.getEntity().getPersistentData();
            if (tag.getInt("sailorLightTransformationHurt") >= 1) {
                tag.putInt("sailorLightTransformationHurt", tag.getInt("sailorLightTransformationHurt") - 1);
                int damage = tag.getInt("sailorLightDamage");
                if (livingEntity.tickCount % 2 == 0) {
                    LivingEntity sailor = null;
                    if (livingEntity.getPersistentData().contains("sailorLightTransformationHurtOwner")) {
                        sailor = BeyonderUtil.getLivingEntityFromUUID(livingEntity.level(), livingEntity.getPersistentData().getUUID("sailorLightTransformationHurtOwner"));
                    }
                    livingEntity.invulnerableTime = 0;
                    livingEntity.hurtTime = 0;
                    livingEntity.hurtDuration = 0;
                    if (livingEntity.level() instanceof ServerLevel serverLevel) {
                        double random = BeyonderUtil.getRandomInRange(2);
                        int random2 = (int) ((Math.random() * 5) - 10);
                        serverLevel.sendParticles(ParticleTypes.EXPLOSION, livingEntity.getX() + random, livingEntity.getY() + random, livingEntity.getZ() + random, 0, 0,0,0,0);
                        serverLevel.playSound(null, livingEntity.getOnPos(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.0f, random2);
                    }
                    if (sailor != null) {
                        livingEntity.hurt(BeyonderUtil.lightningSource(sailor, livingEntity), damage);
                    } else {
                        livingEntity.hurt(livingEntity.damageSources().lightningBolt(), damage);
                    }
                }
            } else {
                EventManager.removeFromRegularLoop(livingEntity, EFunctions.LIGHTTRANSFORMATIONHURT.get());
            }
        }
    }

    @Override
    public String getID() {
        return "LightTransformationHurtEventID";
    }
}
