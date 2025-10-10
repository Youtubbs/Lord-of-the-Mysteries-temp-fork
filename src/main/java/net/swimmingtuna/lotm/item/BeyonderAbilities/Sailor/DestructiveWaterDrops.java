package net.swimmingtuna.lotm.item.BeyonderAbilities.Sailor;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.swimmingtuna.lotm.entity.DestructiveWaterDropEntity;
import net.swimmingtuna.lotm.entity.PlayerMobEntity;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EFunctions;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EventManager;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.init.ItemInit;
import net.swimmingtuna.lotm.init.ParticleInit;
import net.swimmingtuna.lotm.item.BeyonderAbilities.SimpleAbilityItem;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.List;

public class DestructiveWaterDrops extends SimpleAbilityItem {

    public DestructiveWaterDrops(Properties properties) {
        super(properties, BeyonderClassInit.SAILOR, 3, 750, 600);
    }

    @Override
    public InteractionResult useAbility(Level level, LivingEntity player, InteractionHand hand) {
        if (!checkAll(player)) {
            return InteractionResult.FAIL;
        }
        acidicRain(player);
        addCooldown(player);
        useSpirituality(player);
        return InteractionResult.SUCCESS;
    }

    private void acidicRain(LivingEntity player) {
        if (!player.level().isClientSide()) {
            EventManager.addToRegularLoop(player, EFunctions.DESTRUCTIVE_WATER_DROP_TICK.get());
            player.getPersistentData().putInt("destructiveWaterDrops", (int) (float) BeyonderUtil.getDamage(player).get(ItemInit.DESTRUCTIVE_WATER_DROPS.get()));
        }
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.literal("Upon use, conjure water drops with immenese destruction randomly around you, similar to mines, which when someone gets near one, will explode and deal massive damage."));
        tooltipComponents.add(Component.literal("Spirituality Used: ").append(Component.literal("750").withStyle(ChatFormatting.YELLOW)));
        tooltipComponents.add(Component.literal("Cooldown: ").append(Component.literal("30 Seconds").withStyle(ChatFormatting.YELLOW)));
        tooltipComponents.add(SimpleAbilityItem.getPathwayText(this.requiredClass.get()));
        tooltipComponents.add(SimpleAbilityItem.getClassText(this.requiredSequence, this.requiredClass.get()));
        super.baseHoverText(stack, level, tooltipComponents, tooltipFlag);
    }

    public static void destructiveWaterDropTick(LivingEvent.LivingTickEvent event) {
        LivingEntity livingEntity = event.getEntity();
        CompoundTag tag = livingEntity.getPersistentData();
        if (!livingEntity.level().isClientSide()) {
            if (tag.getInt("destructiveWaterDrops") >= 1) {
                int x = tag.getInt("destructiveWaterDrops");
                double radius = 80;

                    if (x % 2 == 0) {
                        double angle = livingEntity.getRandom().nextDouble() * 2 * Math.PI;
                        double distance = livingEntity.getRandom().nextDouble() * radius;
                        double xOffset = Math.cos(angle) * distance;
                        double zOffset = Math.sin(angle) * distance;
                        double yOffset = livingEntity.getRandom().nextDouble() * radius - radius / 2;
                        DestructiveWaterDropEntity waterDrop = new DestructiveWaterDropEntity(livingEntity.level(), livingEntity, 0, 0, 0);
                        waterDrop.setPos(livingEntity.getX() + xOffset, livingEntity.getY() + livingEntity.getEyeHeight() + yOffset, livingEntity.getZ() + zOffset);
                        waterDrop.setNoGravity(true);
                        waterDrop.setMaxLife(400);
                        waterDrop.setDamage((int) (float) BeyonderUtil.getDamage(livingEntity).get(ItemInit.DESTRUCTIVE_WATER_DROPS.get()) / 6);
                        waterDrop.setRadius(10);
                        livingEntity.level().addFreshEntity(waterDrop);
                    }
                tag.putInt("destructiveWaterDrops", x - 1);
            } else {
                EventManager.removeFromRegularLoop(livingEntity, EFunctions.DESTRUCTIVE_WATER_DROP_TICK.get());
            }
        }
    }
    @Override
    public int getPriority(LivingEntity livingEntity, LivingEntity target) {
        if (target != null) {
            return 55;
        }
        return 0;
    }

    @Override
    public Rarity getRarity(ItemStack pStack) {
        return Rarity.create("SAILOR_ABILITY", ChatFormatting.BLUE);
    }
}