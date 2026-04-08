package net.swimmingtuna.lotm.capabilities.passive_inventory;

import net.minecraft.world.entity.LivingEntity;
import net.swimmingtuna.lotm.item.passive.PassiveStat;

public final class PassiveInventoryUtil {
    private PassiveInventoryUtil() {
    }

    public static double getStatBonus(LivingEntity livingEntity, PassiveStat stat) {
        return 0.0d;
    }
}