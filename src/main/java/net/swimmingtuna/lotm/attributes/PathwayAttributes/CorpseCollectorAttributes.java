package net.swimmingtuna.lotm.attributes.PathwayAttributes;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.swimmingtuna.lotm.attributes.BaseAttributes;
import net.swimmingtuna.lotm.attributes.ModAttributes;
import net.swimmingtuna.lotm.client.Configs;

import java.util.List;

public class CorpseCollectorAttributes extends BaseAttributes {
    public static final List<Double> healthList
            = List.of(125.0, 102.0, 81.0, 62.0, 50.0, 40.0, 34.0, 30.0, 28.0, 24.0);
    public static final List<Double> speedList
            = List.of(0.125, 0.11, 0.092, 0.09, 0.08, 0.065, 0.065, 0.05, 0.05, 0.02);
    public static final List<Double> attackList
            = List.of(20.0, 18.0, 15.0, 12.0, 9.0, 6.2, 5.2, 4.3, 3.5, 2.0);
    public static final List<Double> jumpList
            = List.of(0.225, 0.2, 0.175, 0.175, 0.15, 0.15, 0.125, 0.125, 0.1, 0.0);
    public static final List<Double> armorList
            = List.of(10.0, 10.0, 10.0, 10.0, 10.0, 8.0, 6.0, 4.0, 4.0, 2.0);
    public static final List<Double> armorToughnessList
            = List.of(13.0, 11.0, 11.0, 10.0, 9.0, 6.0, 5.0, 5.0, 4.0, 2.0);
    public static final List<Double> digSpeedList
            = List.of(12.0, 11.0, 10.0, 9.0, 8.0, 7.0, 6.0, 5.0, 4.0, 2.0);

    public static void applyAll(LivingEntity entity, int seq) {
        AttributeInstance healthAttr = entity.getAttribute(Attributes.MAX_HEALTH);
        if (healthAttr != null) {
            apply(healthAttr, healthBoostID, (healthList.get(seq) * Configs.COMMON.healthMultiplier.get())- 20.0, "HealthBoost");
        }

        AttributeInstance speedAttr = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speedAttr != null) {
            apply(speedAttr, speedID, speedList.get(seq), "SpeedBoost");
        }

        AttributeInstance attackAttr = entity.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attackAttr != null) {
            apply(attackAttr, attackID, attackList.get(seq), "AttackBoost");
        }

        AttributeInstance armorAttr = entity.getAttribute(Attributes.ARMOR);
        if (armorAttr != null) {
            apply(armorAttr, armorID, armorList.get(seq), "ArmorBoost");
        }

        AttributeInstance armorToughnessAttr = entity.getAttribute(Attributes.ARMOR_TOUGHNESS);
        if (armorToughnessAttr != null) {
            apply(armorToughnessAttr, armorToughnessID, armorToughnessList.get(seq), "ArmorToughnessBoost");
        }

        AttributeInstance jumpAttr = entity.getAttribute(ModAttributes.JUMP_BOOST.get());
        if (jumpAttr != null) {
            apply(jumpAttr, jumpID, jumpList.get(seq), "JumpBoost");
        }

        AttributeInstance digSpeedAttr = entity.getAttribute(ModAttributes.DIG_SPEED.get());
        if (digSpeedAttr != null) {
            apply(digSpeedAttr, digSpeedID, digSpeedList.get(seq), "DigSpeed");
        }
    }
}