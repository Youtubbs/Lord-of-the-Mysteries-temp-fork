package net.swimmingtuna.lotm.entity.EntityGoals;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.ForgeRegistries;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.entity.Mobs.ShadowlessDemonicWolfEntity;
import net.swimmingtuna.lotm.init.ItemInit;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Apprentice.TrickFreezing;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Apprentice.TrickWind;
import net.swimmingtuna.lotm.item.BeyonderAbilities.SimpleAbilityItem;
import net.swimmingtuna.lotm.util.BeyonderUtil;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

public class DemonicWolfAttackGoal extends Goal {
    private final ShadowlessDemonicWolfEntity wolf;
    private int howlDuration = 0;
    private static final int HOWL_DURATION_TIME = 40;
    private static final int MAX_ABILITIES_PER_HOWL = 2;

    public DemonicWolfAttackGoal(ShadowlessDemonicWolfEntity wolf) {
        this.wolf = wolf;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        // Only howl if there's a target and cooldown is finished
        return this.wolf.getTarget() != null && this.wolf.getAttackCooldown() <= 0;
    }

    @Override
    public boolean canContinueToUse() {
        return this.howlDuration > 0 && this.wolf.getTarget() != null;
    }

    @Override
    public void start() {
        this.wolf.triggerHowl();
        ShadowlessDemonicWolfEntity wolf = this.wolf;
        this.howlDuration = HOWL_DURATION_TIME;
        LivingEntity target = this.wolf.getTarget();

        if (target != null) {
            float distanceToTarget = wolf.distanceTo(target);
            if (distanceToTarget <= 15) {
                int abilitiesUsed = 0;
                int projectileCount = 0;
                float trickBurningDamage = BeyonderUtil.getDamage(wolf, ItemInit.TRICKBURNING.get());
                float trickFreezingDamage = BeyonderUtil.getDamage(wolf, ItemInit.TRICKFREEZING.get());
                float trickWindDamage = BeyonderUtil.getDamage(wolf, ItemInit.TRICKWIND.get());
                float trickFogDamage = BeyonderUtil.getDamage(wolf, ItemInit.TRICKFOG.get());
                float trickLoudNoiseDamage = BeyonderUtil.getDamage(wolf, ItemInit.TRICKLOUDNOISE.get());
                for (Entity pProjectile : BeyonderUtil.getNonAllyEntitiesNearby(wolf, trickBurningDamage)) {
                    if (pProjectile instanceof Projectile) {
                        projectileCount++;
                    }
                }

                {
                    float randomChance = BeyonderUtil.getPositiveRandomInRange(100);
                    if (randomChance <= 45) {
                        BeyonderUtil.useSpirituality(wolf, 70);
                        TrickFreezing.freezeEntity(wolf, target);
                        abilitiesUsed++;
                    }
                }

                if (distanceToTarget <= trickFogDamage * 1.6) {
                    float randomChance = BeyonderUtil.getPositiveRandomInRange(100);
                    if (randomChance <= 35) {
                        BeyonderUtil.useAbilityAsMob(wolf, ItemInit.TRICKFOG.get());
                        abilitiesUsed++;
                    }
                }

                // Freeze Aura - 30% chance
                if (abilitiesUsed < MAX_ABILITIES_PER_HOWL && distanceToTarget <= trickFreezingDamage * 0.9) {
                    float randomChance = BeyonderUtil.getPositiveRandomInRange(100);
                    if (randomChance <= 30) {
                        TrickFreezing.freezeAura(wolf);
                        BeyonderUtil.useSpirituality(wolf, 70);
                        abilitiesUsed++;
                    }
                }

                // Trick Tumble - 20% chance
                if (abilitiesUsed < MAX_ABILITIES_PER_HOWL && BeyonderUtil.getPercentHealthInt(wolf) >= BeyonderUtil.getPercentHealthInt(target)) {
                    float randomChance = BeyonderUtil.getPositiveRandomInRange(100);
                    if (randomChance <= 20) {
                        BeyonderUtil.useAbilityAsMob(wolf, ItemInit.TRICKTUMBLE.get());
                        abilitiesUsed++;
                    }
                }

                // Trick Burning - 40% chance (when projectiles >= 3)
                if (abilitiesUsed < MAX_ABILITIES_PER_HOWL && projectileCount >= 3) {
                    float randomChance = BeyonderUtil.getPositiveRandomInRange(100);
                    if (randomChance <= 40) {
                        BeyonderUtil.useAbilityAsMob(wolf, ItemInit.TRICKBURNING.get());
                        abilitiesUsed++;
                    }
                }

                // Trick Wind (Pull/Push) - 70% chance
                if (abilitiesUsed < MAX_ABILITIES_PER_HOWL && distanceToTarget <= trickWindDamage * 0.9) {
                    float randomChance = BeyonderUtil.getPositiveRandomInRange(100);
                    if (randomChance <= 70) {
                        BeyonderUtil.useSpirituality(wolf, 40);
                        if (BeyonderUtil.getPercentHealthInt(wolf) >= BeyonderUtil.getPercentHealthInt(target)) {
                            TrickWind.pull(wolf);
                        } else {
                            TrickWind.push(wolf);
                        }
                        abilitiesUsed++;
                    }
                }

                // Trick Flash - 30% chance
                if (abilitiesUsed < MAX_ABILITIES_PER_HOWL && distanceToTarget <= 10) {
                    float randomChance = BeyonderUtil.getPositiveRandomInRange(100);
                    if (randomChance <= 30) {
                        BeyonderUtil.useAbilityAsMob(wolf, ItemInit.TRICKFLASH.get());
                        abilitiesUsed++;
                    }
                }

                // Trick Loud Noise - 50% chance
                if (abilitiesUsed < MAX_ABILITIES_PER_HOWL && distanceToTarget <= trickLoudNoiseDamage * 0.8) {
                    float randomChance = BeyonderUtil.getPositiveRandomInRange(100);
                    if (randomChance <= 50) {
                        BeyonderUtil.useAbilityAsMob(wolf, ItemInit.TRICKLOUDNOISE.get());
                        abilitiesUsed++;
                    }
                }
                if (abilitiesUsed < MAX_ABILITIES_PER_HOWL) {
                    BeyonderUtil.useAbilityAsMob(wolf, ItemInit.TRICKBLACKCURTAIN.get());
                }

                this.wolf.getNavigation().stop();
                CompoundTag copiedAbilities = wolf.getPersistentData().getCompound("copiedAbilities");
                List<String> validKeys = new ArrayList<>();
                for (String key : copiedAbilities.getAllKeys()) {
                    int count = copiedAbilities.getInt(key);
                    if (count <= 0) continue;
                    ResourceLocation rl = new ResourceLocation(LOTM.MOD_ID, key);
                    Item item = ForgeRegistries.ITEMS.getValue(rl);
                    if (item instanceof SimpleAbilityItem) {
                        validKeys.add(key);
                    }
                }
                if (!validKeys.isEmpty()) {
                    String chosenKey = validKeys.get((int) BeyonderUtil.getPositiveRandomInRange(validKeys.size()));
                    ResourceLocation rl = new ResourceLocation(LOTM.MOD_ID, chosenKey);
                    Item item = ForgeRegistries.ITEMS.getValue(rl);
                    if (item instanceof SimpleAbilityItem chosenAbility) {
                        BeyonderUtil.useAbilityAsMob(wolf, chosenAbility);
                        int currentCount = copiedAbilities.getInt(chosenKey);
                        copiedAbilities.putInt(chosenKey, currentCount - 1);
                    }
                }

            } else {
                this.wolf.triggerLunge();
            }
            this.wolf.setAttackCooldown(100);
        }
    }

    @Override
    public void stop() {
        this.howlDuration = 0;
    }

    @Override
    public void tick() {
        if (this.howlDuration > 0) {
            this.howlDuration--;
        }
    }
}