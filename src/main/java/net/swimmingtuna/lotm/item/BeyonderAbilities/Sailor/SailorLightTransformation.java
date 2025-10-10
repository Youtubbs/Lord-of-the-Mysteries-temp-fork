package net.swimmingtuna.lotm.item.BeyonderAbilities.Sailor;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EFunctions;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EventManager;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.init.ItemInit;
import net.swimmingtuna.lotm.item.BeyonderAbilities.SimpleAbilityItem;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.*;

public class SailorLightTransformation extends SimpleAbilityItem {

    public SailorLightTransformation(Properties properties) {
        super(properties, BeyonderClassInit.SAILOR, 1, 0, 20);
    }

    @Override
    public InteractionResult useAbility(Level level, LivingEntity player, InteractionHand hand) {
        if (!checkAll(player)) {
            return InteractionResult.FAIL;
        }
        addCooldown(player);
        useSpirituality(player);
        lightTransformation(player);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.literal("Upon use, enable your ability to transform into light periodically. If enabled, every 2.5 seconds, you will move at light speed to the direction you're looking, and any between you and the end location will be hit with light speed attacks."));
        tooltipComponents.add(Component.literal("Spirituality Used: ").append(Component.literal("400").withStyle(ChatFormatting.YELLOW)));
        tooltipComponents.add(Component.literal("Cooldown: ").append(Component.literal("5 Seconds").withStyle(ChatFormatting.YELLOW)));
        tooltipComponents.add(SimpleAbilityItem.getPathwayText(this.requiredClass.get()));
        tooltipComponents.add(SimpleAbilityItem.getClassText(this.requiredSequence, this.requiredClass.get()));
        super.baseHoverText(stack, level, tooltipComponents, tooltipFlag);
    }

    private void lightTransformation(LivingEntity player) {
        if (!player.level().isClientSide()) {
            CompoundTag tag = player.getPersistentData();
            boolean lightTransformation = tag.getBoolean("sailorLightTransformation");
            tag.putBoolean("sailorLightTransformation", !lightTransformation);
            if (player instanceof Player pPlayer) {
                pPlayer.displayClientMessage(Component.literal("Light Transformation Turned " + (lightTransformation ? "Off" : "On")).withStyle(ChatFormatting.BOLD, ChatFormatting.YELLOW), true);
            }
            EventManager.addToRegularLoop(player, EFunctions.LIGHTTRANSFORMATION.get());
        }
    }

    public static void lightTick(LivingEntity player) {
        //SAILOR LIGHTNING TRAVEL
        if (!player.level().isClientSide()) {
            if (player.getPersistentData().getBoolean("sailorLightTransformation")) {
                if (player.tickCount % 50 == 0) {
                    Level level = player.level();
                    Vec3 lookVector = player.getLookAngle();
                    BlockPos startPos = player.blockPosition();
                    BlockPos endPos = new BlockPos((int) (player.getX() + 40 * lookVector.x()), (int) (player.getY() + 1 + 40 * lookVector.y()), (int) (player.getZ() + 40 * lookVector.z()));
                    BlockPos blockPos = new BlockPos(endPos.getX(), endPos.getY(), endPos.getZ());
                    double distance = startPos.getCenter().distanceTo(blockPos.getCenter());
                    Vec3 direction = new Vec3(endPos.getX() - startPos.getX(), endPos.getY() - startPos.getY(), endPos.getZ() - startPos.getZ()).normalize();

                    Random random = new Random();
                    float r, g, b;
                    do {
                        r = 0.3f + random.nextFloat() * 0.7f;
                        g = 0.3f + random.nextFloat() * 0.7f;
                        b = 0.3f + random.nextFloat() * 0.7f;
                    } while (Math.abs(r - g) < 0.2f && Math.abs(g - b) < 0.2f && Math.abs(r - b) < 0.2f);
                    DustParticleOptions particleOptions = new DustParticleOptions(new Vector3f(r, g, b), 1.0f);
                    Set<BlockPos> visitedPositions = new HashSet<>();
                    for (double i = 0; i <= distance; i += 0.5) {
                        BlockPos pos = new BlockPos((int) (startPos.getX() + i * direction.x), (int) (startPos.getY() + i * direction.y), (int) (startPos.getZ() + i * direction.z));
                        double particleX = startPos.getX() + i * direction.x;
                        double particleY = startPos.getY() + i * direction.y;
                        double particleZ = startPos.getZ() + i * direction.z;
                        if (level instanceof ServerLevel serverLevel) {
                            serverLevel.sendParticles(particleOptions, particleX, particleY, particleZ,0, 0, 0, 0,0);
                        }
                        List<BlockPos> blockPositions = new ArrayList<>();
                        for (BlockPos offsetedPos : BlockPos.betweenClosed(pos.offset(-2, -2, -2), pos.offset(2, 2, 2))) {
                            if (visitedPositions.contains(offsetedPos)) continue;
                            visitedPositions.add(offsetedPos);
                            BlockState blockState = level.getBlockState(offsetedPos);
                            blockPositions.add(offsetedPos);
                            if (!blockState.isAir() && blockState.getBlock().defaultDestroyTime() != -1.0F) {
                                BeyonderUtil.setAir(player, offsetedPos);
                            }
                        }
                        for (BlockPos blockPosToUpdate : blockPositions) {
                            Block block = level.getBlockState(blockPosToUpdate).getBlock();
                            level.blockUpdated(blockPosToUpdate, block);
                        }
                        AABB boundingBox = new AABB(pos).inflate(6);
                        List<LivingEntity> entities = level.getEntitiesOfClass(LivingEntity.class, boundingBox);
                        for (LivingEntity entity : entities) {
                            if (entity != player && !BeyonderUtil.areAllies(player, entity)) {
                                entity.getPersistentData().putInt("sailorLightDamage", (int) (float) BeyonderUtil.getDamage(player).get(ItemInit.LIGHT_TRANSFORMATION.get()));
                                entity.getPersistentData().putInt("sailorLightTransformationHurt", 40);
                                entity.getPersistentData().putUUID("sailorLightTransformationHurtOwner", player.getUUID());
                                EventManager.addToRegularLoop(entity, EFunctions.LIGHTTRANSFORMATIONHURT.get());
                            }
                        }
                    }
                    player.teleportTo(player.getX() + lookVector.scale(40).x(), Math.max(-63, player.getY() + lookVector.scale(40).y()), player.getZ() + lookVector.scale(40).z());
                }
            } else {
                EventManager.removeFromRegularLoop(player, EFunctions.LIGHTTRANSFORMATION.get());
            }
        }
    }


    @Override
    public Rarity getRarity(ItemStack pStack) {
        return Rarity.create("SAILOR_ABILITY", ChatFormatting.BLUE);
    }

    @Override
    public int getPriority(LivingEntity livingEntity, LivingEntity target) {
        if (target != null) {
            return (int) target.distanceTo(livingEntity);
        }
        return 0;
    }
}
