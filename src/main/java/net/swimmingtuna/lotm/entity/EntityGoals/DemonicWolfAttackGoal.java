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
    private static final int ABILITY_TRIGGER_TICK = 10;
    private static final int MAX_ABILITIES_PER_HOWL = 2;
    private boolean abilitiesTriggered = false;

    public DemonicWolfAttackGoal(ShadowlessDemonicWolfEntity wolf) {
        this.wolf = wolf;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return this.wolf.getTarget() != null && this.wolf.getAttackCooldown() <= 0;
    }

    @Override
    public boolean canContinueToUse() {
        return this.howlDuration > 0 && this.wolf.getTarget() != null;
    }

    @Override
    public void start() {
        LivingEntity target = this.wolf.getTarget();
        if (target != null) {
            float distanceToTarget = wolf.distanceTo(target);

            if (distanceToTarget <= 15) {
                // Trigger howl animation for close targets
                this.wolf.triggerHowl();
                this.howlDuration = HOWL_DURATION_TIME;
                this.abilitiesTriggered = false;
                this.wolf.getNavigation().stop();
            } else {
                // Trigger lunge for distant targets
                this.wolf.triggerLunge();
            }

            this.wolf.setAttackCooldown(100);
        }
    }

    @Override
    public void stop() {
        this.howlDuration = 0;
        this.abilitiesTriggered = false;
    }

    @Override
    public void tick() {
        if (this.howlDuration > 0) {
            // Trigger abilities at the specific tick
            if (this.howlDuration == ABILITY_TRIGGER_TICK && !this.abilitiesTriggered) {
                this.abilitiesTriggered = true;
                executeAbilities();
            }

            this.howlDuration--;
        }
    }

    private void executeAbilities() {
        LivingEntity target = this.wolf.getTarget();
        if (target == null) return;

        float distanceToTarget = wolf.distanceTo(target);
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
            if (randomChance <= 45 && !SimpleAbilityItem.isOnCooldown(wolf, ItemInit.TRICKFREEZING.get())) {
                BeyonderUtil.useSpirituality(wolf, 70);
                TrickFreezing.freezeEntity(wolf, target);
                SimpleAbilityItem.addCooldown(wolf, ItemInit.TRICKFREEZING.get(), 300);
                abilitiesUsed++;
            }
        }

        if (distanceToTarget <= trickFogDamage * 1.6) {
            float randomChance = BeyonderUtil.getPositiveRandomInRange(100);
            if (randomChance <= 35 && !SimpleAbilityItem.isOnCooldown(wolf, ItemInit.TRICKFOG.get())) {
                BeyonderUtil.useAbilityAsMob(wolf, ItemInit.TRICKFOG.get());
                abilitiesUsed++;
            }
        }

        if (abilitiesUsed < MAX_ABILITIES_PER_HOWL && distanceToTarget <= trickFreezingDamage * 0.9) {
            float randomChance = BeyonderUtil.getPositiveRandomInRange(100);
            if (randomChance <= 30 && !SimpleAbilityItem.isOnCooldown(wolf, ItemInit.TRICKFREEZING.get())) {
                TrickFreezing.freezeAura(wolf);
                BeyonderUtil.useSpirituality(wolf, 70);
                SimpleAbilityItem.addCooldown(wolf, ItemInit.TRICKFREEZING.get(), 300);
                abilitiesUsed++;
            }
        }

        if (abilitiesUsed < MAX_ABILITIES_PER_HOWL && BeyonderUtil.getPercentHealthInt(wolf) >= BeyonderUtil.getPercentHealthInt(target)) {
            float randomChance = BeyonderUtil.getPositiveRandomInRange(100);
            if (randomChance <= 20 && !SimpleAbilityItem.isOnCooldown(wolf, ItemInit.TRICKTUMBLE.get())) {
                BeyonderUtil.useAbilityAsMob(wolf, ItemInit.TRICKTUMBLE.get());
                abilitiesUsed++;
            }
        }

        if (abilitiesUsed < MAX_ABILITIES_PER_HOWL && projectileCount >= 3) {
            float randomChance = BeyonderUtil.getPositiveRandomInRange(100);
            if (randomChance <= 40 && !SimpleAbilityItem.isOnCooldown(wolf, ItemInit.TRICKBURNING.get())) {
                BeyonderUtil.useAbilityAsMob(wolf, ItemInit.TRICKBURNING.get());
                abilitiesUsed++;
            }
        }

        if (abilitiesUsed < MAX_ABILITIES_PER_HOWL && distanceToTarget <= trickWindDamage * 0.9) {
            float randomChance = BeyonderUtil.getPositiveRandomInRange(100);
            if (randomChance <= 70 && !SimpleAbilityItem.isOnCooldown(wolf, ItemInit.TRICKWIND.get())) {
                BeyonderUtil.useSpirituality(wolf, 40);
                if (BeyonderUtil.getPercentHealthInt(wolf) >= BeyonderUtil.getPercentHealthInt(target)) {
                    TrickWind.pull(wolf);
                } else {
                    TrickWind.push(wolf);
                }
                SimpleAbilityItem.addCooldown(wolf, ItemInit.TRICKWIND.get(), 300);
                abilitiesUsed++;
            }
        }

        if (abilitiesUsed < MAX_ABILITIES_PER_HOWL && distanceToTarget <= 10) {
            float randomChance = BeyonderUtil.getPositiveRandomInRange(100);
            if (randomChance <= 30 && !SimpleAbilityItem.isOnCooldown(wolf, ItemInit.TRICKFLASH.get())) {
                BeyonderUtil.useAbilityAsMob(wolf, ItemInit.TRICKFLASH.get());
                abilitiesUsed++;
            }
        }

        if (abilitiesUsed < MAX_ABILITIES_PER_HOWL && distanceToTarget <= trickLoudNoiseDamage * 0.8) {
            float randomChance = BeyonderUtil.getPositiveRandomInRange(100);
            if (randomChance <= 50 && !SimpleAbilityItem.isOnCooldown(wolf, ItemInit.TRICKLOUDNOISE.get())) {
                BeyonderUtil.useAbilityAsMob(wolf, ItemInit.TRICKLOUDNOISE.get());
                abilitiesUsed++;
            }
        }

        if (abilitiesUsed < MAX_ABILITIES_PER_HOWL && !SimpleAbilityItem.isOnCooldown(wolf, ItemInit.TRICKBLACKCURTAIN.get())) {
            BeyonderUtil.useAbilityAsMob(wolf, ItemInit.TRICKBLACKCURTAIN.get());
        }

        useCopiedAbility();
    }

    private void useCopiedAbility() {
        CompoundTag copiedAbilities = wolf.getPersistentData().getCompound("copiedAbilities");
        List<String> validKeys = new ArrayList<>();

        for (String key : copiedAbilities.getAllKeys()) {
            int count = copiedAbilities.getInt(key);
            if (count <= 0) continue;

            ResourceLocation rl = new ResourceLocation(LOTM.MOD_ID, key);
            Item item = ForgeRegistries.ITEMS.getValue(rl);
            if (item instanceof SimpleAbilityItem && !SimpleAbilityItem.isOnCooldown(wolf, item)) {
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
    }
}