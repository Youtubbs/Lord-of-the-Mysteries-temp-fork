package net.swimmingtuna.lotm.item.BeyonderAbilities.Sailor;

import net.minecraft.ChatFormatting;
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
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.swimmingtuna.lotm.entity.LightningPillarEntity;
import net.swimmingtuna.lotm.entity.PlayerMobEntity;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EFunctions;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EventManager;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.init.EntityInit;
import net.swimmingtuna.lotm.init.ItemInit;
import net.swimmingtuna.lotm.init.ParticleInit;
import net.swimmingtuna.lotm.item.BeyonderAbilities.SimpleAbilityItem;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.List;

public class LightningPillar extends SimpleAbilityItem {

    public LightningPillar(Properties properties) {
        super(properties, BeyonderClassInit.SAILOR, 1, 3500, 1000);
    }

    @Override
    public InteractionResult useAbility(Level level, LivingEntity player, InteractionHand hand) {
        if (!checkAll(player)) {
            return InteractionResult.FAIL;
        }
        lightningPillar(player);
        addCooldown(player);
        useSpirituality(player);
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useAbilityOnEntity(ItemStack stack, LivingEntity player, LivingEntity interactionTarget, InteractionHand hand) {
        if (!player.level().isClientSide()) {
            if (!checkAll(player)) {
                return InteractionResult.FAIL;
            }
            addCooldown(player);
            useSpirituality(player);
            lightningPillar(player, interactionTarget);
        }
        return InteractionResult.SUCCESS;
    }

    private void lightningPillar(LivingEntity player) {
        if (!player.level().isClientSide()) {
            int damage = (int) (float) BeyonderUtil.getDamage(player).get(ItemInit.LIGHTNING_PILLAR.get());
            Vec3 lookVector = player.getLookAngle();
            Vec3 spawnPos = player.position().add(lookVector.scale(50));
            LightningPillarEntity lightningPillar = new LightningPillarEntity(EntityInit.LIGHTNING_PILLAR.get(), player.level());
            lightningPillar.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
            lightningPillar.setWidth((int) (damage * 1.2));
            lightningPillar.setHeight(damage * 10);
            lightningPillar.setOwner(player);
            lightningPillar.setDamage(damage);
            player.level().addFreshEntity(lightningPillar);
        }
    }

    private void lightningPillar(LivingEntity player, LivingEntity interactionTarget) {
        if (!player.level().isClientSide()) {
            int damage = (int) (float) BeyonderUtil.getDamage(player).get(ItemInit.LIGHTNING_PILLAR.get());
            LightningPillarEntity lightningPillar = new LightningPillarEntity(EntityInit.LIGHTNING_PILLAR.get(), player.level());
            lightningPillar.setPos(interactionTarget.getX(), interactionTarget.getY(), interactionTarget.getZ());
            lightningPillar.setWidth((int) (damage * 1.2));
            lightningPillar.setHeight(damage * 10);
            lightningPillar.setOwner(player);
            lightningPillar.setDamage(damage);
            player.level().addFreshEntity(lightningPillar);
        }
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.literal("Upon use, summon a massive lightning pillar which."));
        tooltipComponents.add(Component.literal("Spirituality Used: ").append(Component.literal("3500").withStyle(ChatFormatting.YELLOW)));
        tooltipComponents.add(Component.literal("Cooldown: ").append(Component.literal("50 Seconds").withStyle(ChatFormatting.YELLOW)));
        tooltipComponents.add(SimpleAbilityItem.getPathwayText(this.requiredClass.get()));
        tooltipComponents.add(SimpleAbilityItem.getClassText(this.requiredSequence, this.requiredClass.get()));
        super.baseHoverText(stack, level, tooltipComponents, tooltipFlag);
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