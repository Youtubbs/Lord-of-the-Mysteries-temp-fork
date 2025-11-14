package net.swimmingtuna.lotm.util;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;
import net.swimmingtuna.lotm.LOTM;

public enum ModArmorMaterials implements ArmorMaterial {
    DAWN("dawn", 26, new int[]{ 3, 6, 8, 3}, 25, SoundEvents.ARMOR_EQUIP_GOLD, 2.0f, 1f),
    SILVER("silver", 15, new int[]{6, 12, 10, 7}, 9, SoundEvents.ARMOR_EQUIP_IRON, 4f, 0.5f),
    SOLOMONS_MASK("solomons_mask", 1000, new int[]{15, 15, 15, 15}, 9, SoundEvents.ARMOR_EQUIP_NETHERITE, 8f, 2.0f);




    private final String name;
    private final int durabilityMultiplier;
    private final int[] protectionAmounts;
    private final int enchantmentValue;
    private final SoundEvent equipSound;
    private final float toughness;
    private final float knockbackResistance;

    private static final int[] BASE_DURABILITY = { 11, 15, 16, 13};
    private static final int[] MAX_DAWN_BONUS = { 3, 7, 3, 4};


    ModArmorMaterials(String name, int durabilityMultiplier, int[] protectionAmounts, int enchantmentValue, SoundEvent equipSound, float toughness, float knockbackResistance) {
        this.name = name;
        this.durabilityMultiplier = durabilityMultiplier;
        this.protectionAmounts = protectionAmounts;
        this.enchantmentValue = enchantmentValue;
        this.equipSound = equipSound;
        this.toughness = toughness;
        this.knockbackResistance = knockbackResistance;
    }

    @Override
    public int getDurabilityForType(ArmorItem.Type type) {
        return BASE_DURABILITY[type.ordinal()] * this.durabilityMultiplier;
    }

    @Override
    public int getDefenseForType(ArmorItem.Type type) {
        return this.protectionAmounts[type.ordinal()];
    }



    @Override
    public int getEnchantmentValue() {
        return enchantmentValue;
    }

    @Override
    public SoundEvent getEquipSound() {
        return this.equipSound;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return null;
    }

    @Override
    public String getName() {
        return LOTM.MOD_ID + ":" + this.name;
    }

    @Override
    public float getToughness() {
        return this.toughness;
    }

    @Override
    public float getKnockbackResistance() {
        return this.knockbackResistance;
    }

    public static int getDawnArmorBonus(ArmorItem.Type type, int sequence) {
        if (sequence < 0 || sequence > 6) {
            return 0;
        }
        int maxBonus = MAX_DAWN_BONUS[type.ordinal()];
        return maxBonus - (sequence * maxBonus / 6);
    }

    public static float getDawnToughnessBonus(int sequence) {
        if (sequence < 0 || sequence > 6) {
            return 0f;
        }
        float maxToughnessBonus = 3.0f;
        return maxToughnessBonus * (6 - sequence) / 6.0f;
    }
}
