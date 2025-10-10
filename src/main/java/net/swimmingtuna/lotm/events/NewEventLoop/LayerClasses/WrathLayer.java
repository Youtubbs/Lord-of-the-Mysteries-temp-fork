package net.swimmingtuna.lotm.events.NewEventLoop.LayerClasses;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EFunctions;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EventManager;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.IFunction;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.util.BeyonderUtil;

public class WrathLayer implements IFunction {
    @Override
    public void use(LivingEvent.LivingTickEvent event) {
        LivingEntity livingEntity = event.getEntity();
        if (!livingEntity.level().isClientSide()) {
            CompoundTag tag = livingEntity.getPersistentData();
            if (tag.getInt("sailorWrath") >= 1) {
                tag.putInt("sailorWrath", tag.getInt("sailorWrath") - 1);
            } else {
                EventManager.removeFromRegularLoop(livingEntity, EFunctions.WRATH_TICK.get());
                LivingEntity living = null;
                if (livingEntity.getPersistentData().contains("sailorWrathTarget")) {
                    living = BeyonderUtil.getLivingEntityFromUUID(livingEntity.level(), livingEntity.getPersistentData().getUUID("sailorWrathTarget"));
                }
                if (living != null && livingEntity instanceof Mob mob) {
                    mob.setTarget(living);
                }
                livingEntity.getPersistentData().remove("sailorWrathTarget");
            }
            int lookAtTargetCount = 1;
            if (BeyonderUtil.currentPathwayAndSequenceMatchesNoException(livingEntity, BeyonderClassInit.SAILOR.get(), 2)) {
                int sequence = BeyonderUtil.getSequence(livingEntity);
                if (sequence == 2) {
                    lookAtTargetCount = 40;
                }
                if (sequence == 1) {
                    lookAtTargetCount = 100;
                }
                if (sequence == 0) {
                    lookAtTargetCount = 100000000;
                }
            }
            if (livingEntity instanceof Mob mob) {
                if (!mob.getPersistentData().contains("sailorWrathTarget") && mob.getTarget() != null) {
                    mob.getPersistentData().putUUID("sailorWrathTarget", mob.getTarget().getUUID());
                }
                if (mob.tickCount % lookAtTargetCount == 0) {
                    LivingEntity nearestEntity = mob.level().getNearestEntity(LivingEntity.class, TargetingConditions.forNonCombat().range(16.0), mob, mob.getX(), mob.getEyeY(), mob.getZ(), mob.getBoundingBox().inflate(16.0));
                    if (nearestEntity != null && nearestEntity != mob) {
                        mob.setTarget(nearestEntity);
                    }
                }
            }
            if (livingEntity.tickCount % lookAtTargetCount == 0 && livingEntity instanceof ServerPlayer serverPlayer) {
                LivingEntity nearestEntity = serverPlayer.level().getNearestEntity(LivingEntity.class, TargetingConditions.forNonCombat().range(16.0), serverPlayer, serverPlayer.getX(), serverPlayer.getEyeY(), serverPlayer.getZ(), serverPlayer.getBoundingBox().inflate(16.0));
                if (nearestEntity != null && nearestEntity != serverPlayer) {
                    BeyonderUtil.forceLookAtEntity(serverPlayer, nearestEntity, true);
                }
            }
        }
    }

    @Override
    public String getID() {
        return "WrathEventID";
    }
}
