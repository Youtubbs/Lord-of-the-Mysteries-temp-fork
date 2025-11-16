package net.swimmingtuna.lotm.item.BeyonderAbilities.Apprentice;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.swimmingtuna.lotm.entity.Mobs.PlayerMobEntity;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.init.ItemInit;
import net.swimmingtuna.lotm.item.BeyonderAbilities.SimpleAbilityItem;
import net.swimmingtuna.lotm.networking.packet.UpdateItemInHandC2S;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import net.swimmingtuna.lotm.util.LeftClickHandler.LeftClickHandlerSkillP;
import net.swimmingtuna.lotm.util.LeftClickHandler.LeftClickType;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class TrickEscapeTrick extends LeftClickHandlerSkillP {
    private static final int MIN_TELEPORT_Y = -63;
    private static final int MAX_Y_OFFSET = 5;

    public TrickEscapeTrick(Properties properties) {
        super(properties, BeyonderClassInit.APPRENTICE, 8, 150, 200);
    }

    @Override
    public InteractionResult useAbility(Level level, LivingEntity livingEntity, InteractionHand hand){
        if(!checkAll(livingEntity)){
            return InteractionResult.FAIL;
        }
        escape(livingEntity);
        if( livingEntity instanceof Player player) {
            if (!player.isShiftKeyDown()) {
                addCooldown(player);
                useSpirituality(player);
            }
        } else {
            addCooldown(livingEntity);
            useSpirituality(livingEntity);
        }
        return InteractionResult.SUCCESS;
    }

    public static void escape(LivingEntity entity){
        if(!entity.level().isClientSide()){
            int maxEscapes = (int) BeyonderUtil.getDamage(entity, ItemInit.TRICKESCAPETRICK.get());
            CompoundTag tag = entity.getPersistentData();
            if(entity instanceof Player player) {
                if(player.isShiftKeyDown()) {
                    player.displayClientMessage(Component.literal("Escape Tricks prepared: ").withStyle(BeyonderUtil.getStyle(player)).append(Component.literal("" + tag.getInt("escapeTrickCount")).withStyle(ChatFormatting.WHITE)), true);
                    return;
                }
            } if (tag.getInt("escapeTrickCount") < maxEscapes) {
                tag.putInt("escapeTrickCount", tag.getInt("escapeTrickCount") + 1);
                if (entity instanceof Player player ) {
                    player.displayClientMessage(Component.literal("Trick prepared!").withStyle(BeyonderUtil.getStyle(player)), true);
                }
            } else {
                if(entity instanceof Player player) {
                    player.displayClientMessage(Component.literal("Can't prepare anymore Escape Tricks.").withStyle(BeyonderUtil.getStyle(player)), true);
                }
            }
        }
    }

    public static void escapeTrickAttackEvent(LivingAttackEvent event) {
        LivingEntity attacked = event.getEntity();
        if (!attacked.level().isClientSide() && attacked.getPersistentData().getInt("escapeTrickCount") >= 1) {
            int range = (int) BeyonderUtil.getDamage(attacked, ItemInit.TRICKESCAPETRICK.get()) * 10;
            double distanceMultiplier = 0.4;
            int adjustedRange = (int) (range * distanceMultiplier);
            boolean teleported = tryTeleportToSafeLocation(attacked, attacked.level(), adjustedRange);
            if (teleported) {
                attacked.getPersistentData().putInt("escapeTrickCount", attacked.getPersistentData().getInt("escapeTrickCount") - 1);
                Entity attacker = event.getSource().getEntity();
                if (attacker instanceof LivingEntity living && attacked instanceof Mob mob && mob.getTarget() == null) {
                    mob.setTarget(living);
                }
                event.setCanceled(true);
                if (attacked instanceof Player player) {
                    player.displayClientMessage(Component.literal("Remaining Escape Tricks: ").withStyle(BeyonderUtil.getStyle(player)).append(Component.literal("" + player.getPersistentData().getInt("escapeTrickCount")).withStyle(ChatFormatting.WHITE)), true);
                }
            } else {
                if (attacked.level() instanceof ServerLevel serverLevel) {
                    for (int p = 0; p < 10 * BeyonderUtil.getScale(attacked); p++) {
                        float randomInt = BeyonderUtil.getRandomInRange(BeyonderUtil.getScale(attacked));
                        serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, attacked.getX() + randomInt, attacked.getY() + randomInt, attacked.getZ() + randomInt, 0, 0, 0, 0, 0f);
                    }
                    attacked.getPersistentData().putInt("escapeTrickCount", attacked.getPersistentData().getInt("escapeTrickCount") - 1);
                    event.setCanceled(true);
                    Entity attacker = event.getSource().getEntity();
                    if (attacker instanceof LivingEntity living && attacked instanceof Mob mob && mob.getTarget() == null) {
                        mob.setTarget(living);
                    }
                    float randomInt = BeyonderUtil.getRandomInRange(BeyonderUtil.getScale(attacked));
                    serverLevel.sendParticles(ParticleTypes.FLASH, attacked.getX() + randomInt, attacked.getY() + randomInt, attacked.getZ() + randomInt, 0, 0, 0, 0, 0f);
                }
            }
        }
    }

    private static boolean tryTeleportToSafeLocation(LivingEntity entity, Level level, int range) {
        BlockPos entityPos = entity.blockPosition();
        int originalY = entityPos.getY();
        List<BlockPos> validPositions = new ArrayList<>();

        // Scan all blocks in spherical range
        for (int x = -range; x <= range; x++) {
            for (int y = -MAX_Y_OFFSET; y <= MAX_Y_OFFSET; y++) {
                for (int z = -range; z <= range; z++) {
                    // Check if within sphere
                    double distanceSquared = x * x + y * y + z * z;
                    if (distanceSquared > range * range) {
                        continue;
                    }

                    BlockPos checkPos = entityPos.offset(x, y, z);

                    // Skip if below minimum Y level
                    if (checkPos.getY() < MIN_TELEPORT_Y) {
                        continue;
                    }

                    // Check if this position is air
                    if (level.getBlockState(checkPos).isAir()) {
                        validPositions.add(checkPos);
                    }
                }
            }
        }

        // If we found valid positions, teleport to a random one
        if (!validPositions.isEmpty()) {
            Collections.shuffle(validPositions);
            BlockPos targetPos = validPositions.get(0);
            Vec3 targetVec = new Vec3(targetPos.getX() + 0.5, targetPos.getY(), targetPos.getZ() + 0.5);
            performTeleport(entity, targetVec);
            return true;
        }

        return false;
    }

    private static void performTeleport(LivingEntity entity, Vec3 targetVec) {
        if (entity.level() instanceof ServerLevel serverLevel) {
            for (int p = 0; p < 10 * BeyonderUtil.getScale(entity); p++) {
                float randomInt = BeyonderUtil.getRandomInRange(BeyonderUtil.getScale(entity));
                serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, entity.getX() + randomInt, entity.getY() + randomInt, entity.getZ() + randomInt, 0, 0, 0, 0, 0f);
            }
            float randomInt = BeyonderUtil.getRandomInRange(BeyonderUtil.getScale(entity));
            serverLevel.sendParticles(ParticleTypes.FLASH, entity.getX() + randomInt, entity.getY() + randomInt, entity.getZ() + randomInt, 0, 0, 0, 0, 0f);
        }
        entity.teleportTo(targetVec.x, targetVec.y, targetVec.z);
    }

    public static void escapeTrickHurtEvent(LivingHurtEvent event) {
        LivingEntity attacked = event.getEntity();
        if(attacked.getPersistentData().getInt("escapeTrickCount") > 0) {
            if (BeyonderUtil.currentPathwayMatches(attacked, BeyonderClassInit.APPRENTICE.get()) && BeyonderUtil.getSequence(attacked) > 4) {
                int range = (int) BeyonderUtil.getDamage(attacked,ItemInit.TRICKESCAPETRICK.get()) * 2;
                boolean teleported = tryTeleportToSafeLocation(attacked, attacked.level(), range);
                if (teleported) {
                    attacked.getPersistentData().putInt("escapeTrickCount", attacked.getPersistentData().getInt("escapeTrickCount") - 1);
                    if (BeyonderUtil.getSequence(attacked) > 4) {
                        event.setAmount(event.getAmount() / 2);
                    } else {
                        Entity attacker = event.getSource().getEntity();
                        if (attacker instanceof LivingEntity living && attacked instanceof Mob mob && mob.getTarget() == null) {
                            mob.setTarget(living);
                        }
                        event.setCanceled(true);
                    }
                    if (attacked instanceof Player player) {
                        player.displayClientMessage(Component.literal("Remaining Escape Tricks: ").withStyle(BeyonderUtil.getStyle(player)).append(Component.literal("" + player.getPersistentData().getInt("escapeTrickCount")).withStyle(ChatFormatting.WHITE)), true);
                    }
                } else {
                    if (attacked.level() instanceof ServerLevel serverLevel) {
                        for (int p = 0; p < 10 * BeyonderUtil.getScale(attacked); p++) {
                            float randomInt = BeyonderUtil.getRandomInRange(BeyonderUtil.getScale(attacked));
                            serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, attacked.getX() + randomInt, attacked.getY() + randomInt, attacked.getZ() + randomInt, 0, 0, 0, 0, 0f);
                        }
                        attacked.getPersistentData().putInt("escapeTrickCount", attacked.getPersistentData().getInt("escapeTrickCount") - 1);
                        if (BeyonderUtil.getSequence(attacked) > 4) {
                            event.setAmount(event.getAmount() / 2);
                        }  else {
                            Entity attacker = event.getSource().getEntity();
                            if (attacker instanceof LivingEntity living && attacked instanceof Mob mob && mob.getTarget() == null) {
                                mob.setTarget(living);
                            }
                            event.setCanceled(true);
                        }
                        float randomInt = BeyonderUtil.getRandomInRange(BeyonderUtil.getScale(attacked));
                        serverLevel.sendParticles(ParticleTypes.FLASH, attacked.getX() + randomInt, attacked.getY() + randomInt, attacked.getZ() + randomInt, 0, 0, 0, 0, 0f);
                    }
                }
            }
        }
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.literal("Upon use, saves an Escape Trick, which causes the next time you take damage to be canceled, turning you into smoke and teleporting a small distance away."));
        tooltipComponents.add(Component.literal("Left click for Trick: Flash"));
        tooltipComponents.add(Component.literal("Spirituality Used: ").append(Component.literal("150").withStyle(ChatFormatting.YELLOW)));
        tooltipComponents.add(Component.literal("Cooldown: ").append(Component.literal("10 Seconds").withStyle(ChatFormatting.YELLOW)));
        tooltipComponents.add(SimpleAbilityItem.getPathwayText(this.requiredClass.get()));
        tooltipComponents.add(SimpleAbilityItem.getClassText(this.requiredSequence, this.requiredClass.get()));
        super.baseHoverText(stack, level, tooltipComponents, tooltipFlag);
    }

    @Override
    public Rarity getRarity(ItemStack pStack) {
        return Rarity.create("APPRENTICE_ABILITY", ChatFormatting.AQUA);
    }

    @Override
    public int getPriority(LivingEntity livingEntity, LivingEntity target) {
        if (PlayerMobEntity.isCopy(livingEntity)) {
            return 0;
        }
        int maxEscapes = (int) BeyonderUtil.getDamage(livingEntity,ItemInit.TRICKESCAPETRICK.get());
        int escapeTrickCount = livingEntity.getPersistentData().getInt("escapeTrickCount");
        if (target == null && escapeTrickCount < maxEscapes) {
            return 30;
        } else if (escapeTrickCount >= maxEscapes) {
            return 0;
        }
        return 0;
    }
    @Override
    public <T> LeftClickType getleftClickEmpty(T item) {
        return new UpdateItemInHandC2S((Integer) item, new ItemStack(ItemInit.TRICKFLASH.get()));
    }
}