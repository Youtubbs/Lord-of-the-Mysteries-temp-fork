package net.swimmingtuna.lotm.item.BeyonderAbilities.Warrior;


import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EFunctions;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EventManager;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.init.ItemInit;
import net.swimmingtuna.lotm.item.BeyonderAbilities.SimpleAbilityItem;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import net.swimmingtuna.lotm.util.ModArmorMaterials;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

public class DawnArmory extends SimpleAbilityItem {


    public DawnArmory(Properties properties) {
        super(properties, BeyonderClassInit.WARRIOR, 6, 0, 20);
    }

    @Override
    public InteractionResult useAbility(Level level, LivingEntity player, InteractionHand hand) {
        if (!checkAll(player)) {
            return InteractionResult.FAIL;
        }
        addCooldown(player);
        useSpirituality(player);
        storeAndPutArmor(player);
        return InteractionResult.SUCCESS;
    }

    public static void storeAndPutArmor(LivingEntity livingEntity) {
        if (!livingEntity.level().isClientSide()) {
            CompoundTag persistentData = livingEntity.getPersistentData();
            boolean isDawnArmorOn = persistentData.getBoolean("dawnArmorOn");
            if (!BeyonderUtil.currentPathwayAndSequenceMatchesNoException(livingEntity, BeyonderClassInit.WARRIOR.get(), 6)) {
                persistentData.putInt("dawnArmorTimer", 20);
            }
            if (!isDawnArmorOn) {
                CompoundTag armorData = new CompoundTag();
                ListTag armorItems = new ListTag();
                for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    ItemStack armorStack = livingEntity.getItemBySlot(slot);
                    if (!armorStack.isEmpty()) {
                        CompoundTag slotTag = new CompoundTag();
                        slotTag.putInt("dawnArmorSlot", slot.getIndex());
                        armorStack.save(slotTag);
                        armorItems.add(slotTag);
                        livingEntity.setItemSlot(slot, ItemStack.EMPTY);
                    }
                }
                livingEntity.setItemSlot(EquipmentSlot.HEAD, createEnchantedArmor(ItemInit.DAWN_HELMET.get().getDefaultInstance()));
                livingEntity.setItemSlot(EquipmentSlot.CHEST, createEnchantedArmor(ItemInit.DAWN_CHESTPLATE.get().getDefaultInstance()));
                livingEntity.setItemSlot(EquipmentSlot.LEGS, createEnchantedArmor(ItemInit.DAWN_LEGGINGS.get().getDefaultInstance()));
                livingEntity.setItemSlot(EquipmentSlot.FEET, createEnchantedArmor(ItemInit.DAWN_BOOTS.get().getDefaultInstance()));
                armorData.put("dawnArmorItems", armorItems);
                persistentData.put("dawnStoredArmorData", armorData);
                persistentData.putBoolean("dawnArmorOn", true);
                EventManager.addToRegularLoop(livingEntity, EFunctions.DAWN_ARMOR_TICK.get());
            } else {
                EventManager.removeFromRegularLoop(livingEntity, EFunctions.DAWN_ARMOR_TICK.get());
                for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    ItemStack currentArmor = livingEntity.getItemBySlot(slot);
                    if (!currentArmor.isEmpty() && (currentArmor.is(ItemInit.DAWN_HELMET.get()) || currentArmor.is(ItemInit.DAWN_CHESTPLATE.get()) || currentArmor.is(ItemInit.DAWN_LEGGINGS.get()) || currentArmor.is(ItemInit.DAWN_BOOTS.get()))) {
                        livingEntity.setItemSlot(slot, ItemStack.EMPTY);
                    }
                }
                if (persistentData.contains("dawnStoredArmorData")) {
                    CompoundTag armorData = persistentData.getCompound("dawnStoredArmorData");
                    ListTag armorItems = armorData.getList("dawnArmorItems", 10);
                    for (int i = 0; i < armorItems.size(); i++) {
                        CompoundTag slotTag = armorItems.getCompound(i);
                        int slotIndex = slotTag.getInt("dawnArmorSlot");
                        ItemStack armorStack = ItemStack.of(slotTag);
                        EquipmentSlot slot = EquipmentSlot.byTypeAndIndex(EquipmentSlot.Type.ARMOR, slotIndex);
                        if (slot != null) {
                            livingEntity.setItemSlot(slot, armorStack);
                        }
                    }
                    persistentData.remove("dawnStoredArmorData");
                }
                persistentData.putBoolean("dawnArmorOn", false);
            }
        }
    }

    public static void restoreArmor(LivingEntity livingEntity) {
        CompoundTag persistentData = livingEntity.getPersistentData();
        EventManager.removeFromRegularLoop(livingEntity, EFunctions.DAWN_ARMOR_TICK.get());
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack currentArmor = livingEntity.getItemBySlot(slot);
            if (!currentArmor.isEmpty() && (currentArmor.is(ItemInit.DAWN_HELMET.get()) || currentArmor.is(ItemInit.DAWN_CHESTPLATE.get()) || currentArmor.is(ItemInit.DAWN_LEGGINGS.get()) || currentArmor.is(ItemInit.DAWN_BOOTS.get()))) {
                livingEntity.setItemSlot(slot, ItemStack.EMPTY);
            }
        }
        if (persistentData.contains("dawnStoredArmorData")) {
            CompoundTag armorData = persistentData.getCompound("dawnStoredArmorData");
            ListTag armorItems = armorData.getList("dawnArmorItems", 10);
            for (int i = 0; i < armorItems.size(); i++) {
                CompoundTag slotTag = armorItems.getCompound(i);
                int slotIndex = slotTag.getInt("dawnArmorSlot");
                ItemStack armorStack = ItemStack.of(slotTag);
                EquipmentSlot slot = EquipmentSlot.byTypeAndIndex(EquipmentSlot.Type.ARMOR, slotIndex);
                if (slot != null) {
                    livingEntity.setItemSlot(slot, armorStack);
                }
            }
            persistentData.remove("dawnStoredArmorData");
        }
        persistentData.putBoolean("dawnArmorOn", false);
    }

    public static void removeArmor(LivingEntity livingEntity) {
        CompoundTag persistentData = livingEntity.getPersistentData();
        EventManager.removeFromRegularLoop(livingEntity, EFunctions.DAWN_ARMOR_TICK.get());
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack currentArmor = livingEntity.getItemBySlot(slot);
            if (!currentArmor.isEmpty() && (currentArmor.is(ItemInit.DAWN_HELMET.get()) || currentArmor.is(ItemInit.DAWN_CHESTPLATE.get()) || currentArmor.is(ItemInit.DAWN_LEGGINGS.get()) || currentArmor.is(ItemInit.DAWN_BOOTS.get()))) {
                livingEntity.setItemSlot(slot, ItemStack.EMPTY);
            }
        }
        if (persistentData.contains("dawnStoredArmorData")) {
            CompoundTag armorData = persistentData.getCompound("dawnStoredArmorData");
            ListTag armorItems = armorData.getList("dawnArmorItems", 10);
            for (int i = 0; i < armorItems.size(); i++) {
                CompoundTag slotTag = armorItems.getCompound(i);
                int slotIndex = slotTag.getInt("dawnArmorSlot");
                ItemStack armorStack = ItemStack.of(slotTag);
                EquipmentSlot slot = EquipmentSlot.byTypeAndIndex(EquipmentSlot.Type.ARMOR, slotIndex);
                if (slot != null) {
                    livingEntity.setItemSlot(slot, armorStack);
                }
            }
            persistentData.remove("dawnStoredArmorData");
        }
        persistentData.putBoolean("dawnArmorOn", false);
    }

    private static final UUID HELMET_ARMOR_UUID = UUID.fromString("8e6032c1-8efc-4b95-a8ce-7f1a8fa20330");
    private static final UUID CHESTPLATE_ARMOR_UUID = UUID.fromString("57804ffb-9936-4bd4-9e6b-005f597c61b2");
    private static final UUID LEGGINGS_ARMOR_UUID = UUID.fromString("a1b8630b-b280-4ce5-bea8-823098d8319e");
    private static final UUID BOOTS_ARMOR_UUID = UUID.fromString("c677548f-915e-4103-a8dc-893590bcb46d");

    private static final UUID HELMET_TOUGHNESS_UUID = UUID.fromString("e5f6a7b8-c9d0-1234-ef12-345678901234");
    private static final UUID CHESTPLATE_TOUGHNESS_UUID = UUID.fromString("f6a7b8c9-d0e1-2345-f123-456789012345");
    private static final UUID LEGGINGS_TOUGHNESS_UUID = UUID.fromString("a7b8c9d0-e1f2-3456-1234-567890123456");
    private static final UUID BOOTS_TOUGHNESS_UUID = UUID.fromString("b8c9d0e1-f2a3-4567-2345-678901234567");

    private static void updateDawnArmorAttributes(LivingEntity entity) {
        int sequence = BeyonderUtil.getSequence(entity);

        // Remove old modifiers
        removeDawnArmorAttributes(entity);

        // Apply new modifiers based on current sequence
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() == EquipmentSlot.Type.ARMOR) {
                ItemStack armorPiece = entity.getItemBySlot(slot);
                if (armorPiece.getItem() instanceof ArmorItem armorItem) {
                    if (armorItem.getMaterial() == ModArmorMaterials.DAWN) {
                        // Apply armor bonus
                        int armorBonus = ModArmorMaterials.getDawnArmorBonus(armorItem.getType(), sequence);
                        if (armorBonus > 0) {
                            UUID armorModifierUUID = getArmorUUIDForSlot(slot);
                            AttributeModifier armorModifier = new AttributeModifier(
                                    armorModifierUUID,
                                    "Dawn Armor Bonus",
                                    armorBonus,
                                    AttributeModifier.Operation.ADDITION
                            );
                            AttributeInstance armorAttribute = entity.getAttribute(Attributes.ARMOR);
                            if (armorAttribute != null) {
                                armorAttribute.addTransientModifier(armorModifier);
                            }
                        }

                        // Apply toughness bonus
                        float toughnessBonus = ModArmorMaterials.getDawnToughnessBonus(sequence);
                        if (toughnessBonus > 0) {
                            UUID toughnessModifierUUID = getToughnessUUIDForSlot(slot);
                            AttributeModifier toughnessModifier = new AttributeModifier(
                                    toughnessModifierUUID,
                                    "Dawn Toughness Bonus",
                                    toughnessBonus,
                                    AttributeModifier.Operation.ADDITION
                            );
                            AttributeInstance toughnessAttribute = entity.getAttribute(Attributes.ARMOR_TOUGHNESS);
                            if (toughnessAttribute != null) {
                                toughnessAttribute.addTransientModifier(toughnessModifier);
                            }
                        }
                    }
                }
            }
        }
    }

    public static void removeDawnArmorAttributes(LivingEntity entity) {
        AttributeInstance armorAttribute = entity.getAttribute(Attributes.ARMOR);
        if (armorAttribute != null) {
            armorAttribute.removeModifier(HELMET_ARMOR_UUID);
            armorAttribute.removeModifier(CHESTPLATE_ARMOR_UUID);
            armorAttribute.removeModifier(LEGGINGS_ARMOR_UUID);
            armorAttribute.removeModifier(BOOTS_ARMOR_UUID);
        }
        AttributeInstance toughnessAttribute = entity.getAttribute(Attributes.ARMOR_TOUGHNESS);
        if (toughnessAttribute != null) {
            toughnessAttribute.removeModifier(HELMET_TOUGHNESS_UUID);
            toughnessAttribute.removeModifier(CHESTPLATE_TOUGHNESS_UUID);
            toughnessAttribute.removeModifier(LEGGINGS_TOUGHNESS_UUID);
            toughnessAttribute.removeModifier(BOOTS_TOUGHNESS_UUID);
        }
    }

    private static UUID getArmorUUIDForSlot(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> HELMET_ARMOR_UUID;
            case CHEST -> CHESTPLATE_ARMOR_UUID;
            case LEGS -> LEGGINGS_ARMOR_UUID;
            case FEET -> BOOTS_ARMOR_UUID;
            default -> throw new IllegalArgumentException("Invalid armor slot: " + slot);
        };
    }

    private static UUID getToughnessUUIDForSlot(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> HELMET_TOUGHNESS_UUID;
            case CHEST -> CHESTPLATE_TOUGHNESS_UUID;
            case LEGS -> LEGGINGS_TOUGHNESS_UUID;
            case FEET -> BOOTS_TOUGHNESS_UUID;
            default -> throw new IllegalArgumentException("Invalid armor slot: " + slot);
        };
    }

    public static void dawnArmorTickEvent(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.tickCount % 20 == 0 && !entity.level().isClientSide()) {
            boolean shouldCountTimer = !BeyonderUtil.currentPathwayAndSequenceMatchesNoException(entity, BeyonderClassInit.WARRIOR.get(), 6);
            int dawnArmorTimer = entity.getPersistentData().getInt("dawnArmorTimer");
            if (shouldCountTimer) {
                if (dawnArmorTimer >= 1) {
                    entity.getPersistentData().putInt("dawnArmorTimer", dawnArmorTimer - 1);
                }
            }
            if (shouldCountTimer && dawnArmorTimer == 0) {
                restoreArmor(entity);
                removeDawnArmorAttributes(entity);
                EventManager.removeFromRegularLoop(entity, EFunctions.DAWN_ARMOR_TICK.get());
            }
            if (DawnWeaponry.hasFullDawnArmor(entity)) {
                updateDawnArmorAttributes(entity);
            } else {
                restoreArmor(entity);
                removeDawnArmorAttributes(entity);
                EventManager.removeFromRegularLoop(entity, EFunctions.DAWN_ARMOR_TICK.get());
            }
        }
    }

    private static ItemStack createEnchantedArmor(ItemStack armor) {
        armor.enchant(Enchantments.ALL_DAMAGE_PROTECTION, 1);
        armor.enchant(Enchantments.UNBREAKING, 3);
        armor.enchant(Enchantments.FALL_PROTECTION, 3);
        return armor;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.literal("Upon use, remove your current armor and conjure a set of dawn armor from light. If equipped, it will provide massive resistance against physical/supernatural attacks, and will grow stronger in armor value and resistance the stronger you are. Use again to remove the armor."));
        tooltipComponents.add(Component.literal("Spirituality Used: ").append(Component.literal("For every damage taken, 2 spirituality").withStyle(ChatFormatting.YELLOW)));
        tooltipComponents.add(Component.literal("Cooldown: ").append(Component.literal("1 Second").withStyle(ChatFormatting.YELLOW)));
        tooltipComponents.add(getPathwayText(this.requiredClass.get()));
        tooltipComponents.add(getClassText(this.requiredSequence, this.requiredClass.get()));
        super.baseHoverText(stack, level, tooltipComponents, tooltipFlag);
    }

    @Override
    public @NotNull Rarity getRarity(ItemStack pStack) {
        return Rarity.create("WARRIOR_ABILITY", ChatFormatting.YELLOW);
    }

    @Override
    public int getPriority(LivingEntity livingEntity, LivingEntity target) {
        if (livingEntity.getPersistentData().getBoolean("dawnArmorOn") && BeyonderUtil.getSpirituality(livingEntity) <= 200) {
            return 90;
        } else if (!livingEntity.getPersistentData().getBoolean("dawnArmorOn") && target != null) {
            return 100;
        }
        if (DawnWeaponry.hasFullSilverArmor(livingEntity)) {
            return 0;
        }
        return 0;
    }
}


