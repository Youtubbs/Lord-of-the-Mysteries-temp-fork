package net.swimmingtuna.lotm.item.OtherItems;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.util.Lazy;
import net.swimmingtuna.lotm.entity.BlackEntity;
import net.swimmingtuna.lotm.entity.Mobs.InterdimensionalHunterEntity;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.item.BeyonderAbilities.SimpleAbilityItem;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import net.swimmingtuna.lotm.util.ReachChangeUUIDs;

public class TestItem extends SimpleAbilityItem {


    private final Lazy<Multimap<Attribute, AttributeModifier>> lazyAttributeMap = Lazy.of(this::createAttributeMap);

    public TestItem(Properties properties) {
        super(properties, BeyonderClassInit.SAILOR, 3, 600, 40);
    }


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

        //reach should be___
        attributeBuilder.putAll(super.getDefaultAttributeModifiers(EquipmentSlot.MAINHAND));
        attributeBuilder.put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(ReachChangeUUIDs.BEYONDER_ENTITY_REACH, "Reach modifier", 200, AttributeModifier.Operation.ADDITION)); //adds a 12 block reach for interacting with entities
        attributeBuilder.put(ForgeMod.BLOCK_REACH.get(), new AttributeModifier(ReachChangeUUIDs.BEYONDER_BLOCK_REACH, "Reach modifier", 200, AttributeModifier.Operation.ADDITION)); //adds a 12 block reach for interacting with blocks, p much useless for this item
        return attributeBuilder.build();
    }

    @Override
    public InteractionResult useAbilityOnBlock(UseOnContext pContext) {
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useAbilityOnEntity(ItemStack stack, LivingEntity player, LivingEntity interactionTarget, InteractionHand hand) {
        if (!player.level().isClientSide()) {
            if (interactionTarget instanceof InterdimensionalHunterEntity interdimensionalHunterEntity) {
                BeyonderUtil.applyAwe(interdimensionalHunterEntity, 60);
                if (player.isShiftKeyDown()) {
                    interdimensionalHunterEntity.forcePlayAnimation(InterdimensionalHunterEntity.HunterAnimation.SLASH);
                } else {
                    interdimensionalHunterEntity.forcePlayAnimation(InterdimensionalHunterEntity.HunterAnimation.AXE);
                }
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useAbility(Level level, LivingEntity livingEntity, InteractionHand hand) {
        if (!level.isClientSide()) {
            if (livingEntity instanceof Player player) {
                BeyonderUtil.setSpirituality(livingEntity, BeyonderUtil.getMaxSpirituality(player));
                for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                    ItemStack stack = player.getInventory().getItem(i);
                    if (!stack.isEmpty()) {
                        player.getCooldowns().removeCooldown(stack.getItem());
                    }
                }
            }
            BlackEntity blackEntity = new BlackEntity(livingEntity.level(), livingEntity, 0, 0, 0);
            blackEntity.setPos(livingEntity.getX(), livingEntity.getY(), livingEntity.getZ());
            blackEntity.setWidth((float) 70);
            blackEntity.setHeight((float) 1);
            blackEntity.setLength((float) 100);
            blackEntity.setCone();
            float yaw = livingEntity.getYRot();
            blackEntity.setCustomYaw(yaw);
            blackEntity.setCustomPitch(livingEntity.getXRot());
            blackEntity.setSpace(true);
            livingEntity.level().addFreshEntity(blackEntity);
            /*
            MinecraftServer server = livingEntity.getServer();
            if (server != null && livingEntity instanceof Player pPlayer) {
                if (pPlayer.level().dimension() == Level.OVERWORLD) {
                    ServerLevel spiritWorld = server.getLevel(DimensionInit.SPIRIT_WORLD_LEVEL_KEY);
                    if (BeyonderUtil.getSequence(pPlayer) == 0) {
                        if (spiritWorld != null) {
                            pPlayer.sendSystemMessage(Component.literal("Transporting to Spirit World...").withStyle(ChatFormatting.BOLD).withStyle(ChatFormatting.BLUE));
                            pPlayer.teleportTo(spiritWorld, pPlayer.getX(), pPlayer.getY(), pPlayer.getZ(), Set.of(), pPlayer.getYRot(), pPlayer.getXRot());
                        }
                    }
                } else if (pPlayer.level().dimension() == DimensionInit.SPIRIT_WORLD_LEVEL_KEY) {
                    ServerLevel overworldWorld = server.getLevel(Level.OVERWORLD);
                    if (overworldWorld != null) {
                        pPlayer.sendSystemMessage(Component.literal("Transporting to Overworld...").withStyle(ChatFormatting.BOLD).withStyle(ChatFormatting.GREEN));
                        pPlayer.teleportTo(overworldWorld, pPlayer.getX(), pPlayer.getY(), pPlayer.getZ(), Set.of(), pPlayer.getYRot(), pPlayer.getXRot());
                    }
                }
            }

             */
        }
        return InteractionResult.SUCCESS;
    }
}
