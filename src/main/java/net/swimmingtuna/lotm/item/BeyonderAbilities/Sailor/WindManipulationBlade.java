package net.swimmingtuna.lotm.item.BeyonderAbilities.Sailor;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.util.Lazy;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.entity.WindBladeEntity;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EFunctions;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EventManager;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.init.ItemInit;
import net.swimmingtuna.lotm.item.BeyonderAbilities.SimpleAbilityItem;
import net.swimmingtuna.lotm.networking.packet.UpdateItemInHandC2S;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import net.swimmingtuna.lotm.util.LeftClickHandler.LeftClickHandlerSkillP;
import net.swimmingtuna.lotm.util.LeftClickHandler.LeftClickType;
import net.swimmingtuna.lotm.util.ReachChangeUUIDs;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.List;

public class WindManipulationBlade extends LeftClickHandlerSkillP {

    public WindManipulationBlade(Properties properties) {
        super(properties, BeyonderClassInit.SAILOR, 6, 100, 30);
    }

    @Override
    public InteractionResult useAbility(Level level, LivingEntity player, InteractionHand hand) {
        if (!checkAll(player)) {
            return InteractionResult.FAIL;
        }
        addCooldown(player);
        useSpirituality(player);
        windManipulationBlade(player);
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useAbilityOnEntity(ItemStack stack, LivingEntity player, LivingEntity interactionTarget, InteractionHand hand) {
        if (!player.level().isClientSide()) {
            if (!checkAll(player, BeyonderClassInit.SAILOR.get(), 4, 900, true)) {
                if (!checkAll(player)) {
                    return InteractionResult.FAIL;
                } else {
                    windManipulationBlade(player);
                    addCooldown(player);
                    useSpirituality(player);
                    return InteractionResult.SUCCESS;
                }
            }
            addCooldown(player, this, 600);
            useSpirituality(player, 900);
            windManipulationBladeTarget(player, interactionTarget);
        }
        return InteractionResult.SUCCESS;
    }

    public static void windManipulationBlade(LivingEntity player) {
        if (!player.level().isClientSide()) {
            WindBladeEntity.testShoot(player);
        }
    }

    public static void windManipulationBladeTarget(LivingEntity living, LivingEntity interactionTarget) {
        if (!living.level().isClientSide() && !interactionTarget.level().isClientSide()) {
            EventManager.addToRegularLoop(living, EFunctions.WIND_BLADE_TICK.get());
            living.getPersistentData().putUUID("windManipulationBladeUUID", interactionTarget.getUUID());
            living.getPersistentData().putInt("windManipulationBlade", (int) (float) BeyonderUtil.getDamage(living).get(ItemInit.WIND_MANIPULATION_BLADE.get()) * 20);
        }
    }

    public static void windBladeTick(LivingEvent.LivingTickEvent event) {
        LivingEntity living = event.getEntity();
        CompoundTag tag = living.getPersistentData();
        if (!living.level().isClientSide()) {
            if (tag.getInt("windManipulationBlade") >= 1) {
                int x = tag.getInt("windManipulationBlade");
                tag.putInt("windManipulationBlade", x - 1);
                LivingEntity target = null;
                if (living.getPersistentData().contains("windManipulationBladeUUID")) {
                    target = BeyonderUtil.getLivingEntityFromUUID(living.level(), living.getPersistentData().getUUID("windManipulationBladeUUID"));
                }
                if (target != null && target.isAlive()) {
                    int randomX = (int) BeyonderUtil.getRandomInRange(10);
                    int randomY = (int) BeyonderUtil.getRandomInRange(10);
                    int randomZ = (int) BeyonderUtil.getRandomInRange(10);
                    Vec3 directionToTarget = target.position().subtract(living.position()).normalize();
                    Vec3 velocity = directionToTarget.scale(3.0);
                    Vec3 spawnPos = living.position().add(randomX - 5, randomY - 5, randomZ - 5);
                    WindBladeEntity windBladeEntity = new WindBladeEntity(living.level(), living, velocity.x(), velocity.y(), velocity.z());
                    windBladeEntity.shoot(directionToTarget.x, directionToTarget.y, directionToTarget.z, 2.0f, 0.1f);
                    windBladeEntity.hurtMarked = true;
                    int damage = (int) (float) BeyonderUtil.getDamage(living).get(ItemInit.WIND_MANIPULATION_BLADE.get());
                    if (!windBladeEntity.level().isClientSide()) {
                        BeyonderUtil.setScale(windBladeEntity, damage);
                    }
                    windBladeEntity.setMaxLife(100);
                    windBladeEntity.setRoll(living.getRandom().nextFloat() * 120f - 60f);
                    windBladeEntity.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
                    living.level().addFreshEntity(windBladeEntity);
                }
            } else {
                EventManager.removeFromRegularLoop(living, EFunctions.WIND_BLADE_TICK.get());
            }
        }
    }



    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.literal("Upon use, shoots out a blade of wind. Below Sequence 4, use this on a target to shoot out an army of wind blades around you"));
        tooltipComponents.add(Component.literal("Left Click for Wind Manipulation (Cushion)"));
        tooltipComponents.add(Component.literal("Spirituality Used: ").append(Component.literal("100 or 900 if used on a target").withStyle(ChatFormatting.YELLOW)));
        tooltipComponents.add(Component.literal("Cooldown: ").append(Component.literal("1.5 Seconds or 30 seconds if used on a target").withStyle(ChatFormatting.YELLOW)));
        tooltipComponents.add(SimpleAbilityItem.getPathwayText(this.requiredClass.get()));
        tooltipComponents.add(SimpleAbilityItem.getClassText(this.requiredSequence, this.requiredClass.get()));
        super.baseHoverText(stack, level, tooltipComponents, tooltipFlag);
    }
    @Override
    public Rarity getRarity(ItemStack pStack) {
        return Rarity.create("SAILOR_ABILITY", ChatFormatting.BLUE);
    }

    @Override
    public int getPriority(LivingEntity livingEntity, LivingEntity target) {
        if (target != null) {
            return 30;
        }
        return 0;
    }
    @Override
    public <T> LeftClickType getleftClickEmpty(T item) {
        return new UpdateItemInHandC2S((Integer) item, new ItemStack(ItemInit.WIND_MANIPULATION_FLIGHT.get()));
    }

    private final Lazy<Multimap<Attribute, AttributeModifier>> lazyAttributeMap = Lazy.of(this::createAttributeMap);

    @SuppressWarnings("deprecation")
    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot == EquipmentSlot.MAINHAND) {
            return this.lazyAttributeMap.get();
        }
        return super.getDefaultAttributeModifiers(slot);
    }

    private Multimap<Attribute, AttributeModifier> createAttributeMap() {
        ImmutableMultimap.Builder<Attribute, AttributeModifier> attributeBuilder = ImmutableMultimap.builder();
        attributeBuilder.putAll(super.getDefaultAttributeModifiers(EquipmentSlot.MAINHAND));
        attributeBuilder.put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(ReachChangeUUIDs.BEYONDER_ENTITY_REACH, "Reach modifier", 100, AttributeModifier.Operation.ADDITION));
        attributeBuilder.put(ForgeMod.BLOCK_REACH.get(), new AttributeModifier(ReachChangeUUIDs.BEYONDER_BLOCK_REACH, "Reach modifier", 100, AttributeModifier.Operation.ADDITION));
        return attributeBuilder.build();
    }
}