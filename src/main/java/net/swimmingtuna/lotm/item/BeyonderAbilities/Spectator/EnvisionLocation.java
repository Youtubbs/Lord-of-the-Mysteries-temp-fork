package net.swimmingtuna.lotm.item.BeyonderAbilities.Spectator;


import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.init.ItemInit;
import net.swimmingtuna.lotm.item.BeyonderAbilities.SimpleAbilityItem;
import net.swimmingtuna.lotm.networking.packet.UpdateItemInHandC2S;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import net.swimmingtuna.lotm.util.LeftClickHandler.LeftClickHandlerSkillP;
import net.swimmingtuna.lotm.util.LeftClickHandler.LeftClickType;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.List;

public class EnvisionLocation extends LeftClickHandlerSkillP {

    public EnvisionLocation(Properties properties) {
        super(properties, BeyonderClassInit.SPECTATOR, 0, 0, 0);
    }

    @Override
    public InteractionResult useAbility(Level level, LivingEntity player, InteractionHand hand) {
        int blinkDistance = player.getPersistentData().getInt("BlinkDistance");
        if (!checkAll(player, BeyonderClassInit.SPECTATOR.get(), 0, blinkDistance * 4, true)) {
            return InteractionResult.FAIL;
        }
        addCooldown(player, this, 20 / BeyonderUtil.getDreamIntoReality(player));
        useSpirituality(player, blinkDistance);
        envisionLocationBlink(player);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int itemSlot, boolean isSelected) {
        if (entity instanceof Player player && !player.isSpectator()) {
            if (player.isShiftKeyDown()) {
                int blinkDistance = player.getPersistentData().getInt("BlinkDistance");
                if (player.isShiftKeyDown()) {
                    if (player.getMainHandItem().getItem() instanceof EnvisionLocation && BeyonderUtil.currentPathwayMatches(player, BeyonderClassInit.SPECTATOR.get())) {
                        player.getPersistentData().putInt("BlinkDistance", blinkDistance + 5);
                        player.displayClientMessage(Component.literal("Blink Distance is " + blinkDistance).withStyle(BeyonderUtil.getStyle(player)), true);
                        if (blinkDistance >= 201) {
                            player.displayClientMessage(Component.literal("Blink Distance is 0").withStyle(BeyonderUtil.getStyle(player)), true);
                            player.getPersistentData().putInt("BlinkDistance", 0);
                        }
                    }
                }
            }
        }
        super.inventoryTick(stack, level, entity, itemSlot, isSelected);
    }

    public static void envisionLocationTeleport(Entity player, double x, double y, double z) {
        player.teleportTo(x, y, z);
    }

    public static void envisionLocationTeleport(Entity entity, Level destination, double x, double y, double z) {
        if (entity == null || entity.level().isClientSide()) {
            return;
        }

        ServerLevel currentWorld = (ServerLevel) entity.level();
        MinecraftServer server = currentWorld.getServer();
        ServerLevel destinationWorld = server.getLevel(destination.dimension());

        if (destinationWorld == null) {
            return;
        }

        if (entity instanceof ServerPlayer player) {
            player.teleportTo(destinationWorld, x, y, z, player.getYRot(), player.getXRot());
        } else {
            Entity newEntity = entity.getType().create(destinationWorld);
            if (newEntity != null) {
                newEntity.restoreFrom(entity);
                newEntity.moveTo(x, y, z, entity.getYRot(), entity.getXRot());
                entity.discard();
                destinationWorld.addFreshEntity(newEntity);
            }
        }
    }

    public void envisionLocationBlink(LivingEntity player) {
        if (!player.level().isClientSide()) {
            int blinkDistance = player.getPersistentData().getInt("BlinkDistance");
            if (player instanceof Mob mob && mob.getTarget() != null) {
                blinkDistance = (int) mob.distanceTo(mob.getTarget());
            }
            Level level = player.level();
            Vec3 lookVector = player.getLookAngle();
            double targetX = player.getX() + blinkDistance * lookVector.x();
            double targetY = (player.getY() + 1) + blinkDistance * lookVector.y();
            double targetZ = player.getZ() + blinkDistance * lookVector.z();
            if (player instanceof Player) {
                player.teleportTo(targetX, targetY, targetZ);
            } else if (player instanceof Mob mob && mob.getTarget() != null) {
                mob.teleportTo(mob.getTarget().getX(), mob.getTarget().getY(), mob.getTarget().getZ());
            }
            BlockPos playerPos = new BlockPos((int) player.getX(), (int) player.getY(), (int) player.getZ());
            BlockPos playerPos1 = new BlockPos((int) player.getX() + 1, (int) player.getY() + 1, (int) player.getZ() + 1);

            for (int x = -2; x <= 2; x++) {
                for (int y = -2; y <= 2; y++) {
                    for (int z = -2; z <= 2; z++) {
                        BlockPos targetPos = playerPos.offset(x, y, z);
                        BlockPos targetPos1 = playerPos.offset(x + 1, y + 1, z + 1);
                        BlockState blockState = level.getBlockState(targetPos);
                        if (blockState.getDestroySpeed(level, targetPos) <= 3) {
                            BeyonderUtil.destroyBlock(player, targetPos);
                            BeyonderUtil.destroyBlock(player, playerPos);
                            BeyonderUtil.destroyBlock(player, targetPos1);
                            BeyonderUtil.destroyBlock(player, playerPos1);
                        }
                    }
                }
            }
        }
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.literal("While holding this item, type in coordinates or a player's name to envision your location to them. You can also right click to envision yourself in the direction you're looking"));
        tooltipComponents.add(Component.literal("Shift to increase blinking distance"));
        tooltipComponents.add(Component.literal("Left Click for Envision Location (Blink)"));
        tooltipComponents.add(Component.literal("Spirituality Used: ").append(Component.literal("Blink Distance x 4").withStyle(ChatFormatting.YELLOW)));
        tooltipComponents.add(Component.literal("Cooldown: ").append(Component.literal("None").withStyle(ChatFormatting.YELLOW)));
        tooltipComponents.add(SimpleAbilityItem.getPathwayText(this.requiredClass.get()));
        tooltipComponents.add(SimpleAbilityItem.getClassText(this.requiredSequence, this.requiredClass.get()));
        super.baseHoverText(stack, level, tooltipComponents, tooltipFlag);
    }

    public static boolean isThreeIntegers(String message) {
        message = message.replace(",", " ").trim();
        message = message.replaceAll("\\s+", " ");
        try {
            String[] parts = message.split(" ");
            if (parts.length != 3) return false;
            for (String part : parts) {
                Integer.parseInt(part);
            }
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    @Override
    public @NotNull Rarity getRarity(ItemStack pStack) {
        return Rarity.create("SPECTATOR_ABILITY", ChatFormatting.AQUA);
    }

    @Override
    public int getPriority(LivingEntity livingEntity, LivingEntity target) {
        if (target != null && target.getHealth() <= livingEntity.getHealth()) {
            livingEntity.getPersistentData().putInt("BlinkDistance", (int) target.distanceTo(livingEntity));
            return (int) (100 - (target.getHealth()));
        } else if (livingEntity.getHealth() <= 20) {
            livingEntity.getPersistentData().putInt("BlinkDistance", 100);
            return 80;
        }
        return 10;
    }
    @Override
    public <T> LeftClickType getleftClickEmpty(T item) {
        return new UpdateItemInHandC2S((Integer) item, new ItemStack(ItemInit.ENVISION_KINGDOM.get()));
    }
}
