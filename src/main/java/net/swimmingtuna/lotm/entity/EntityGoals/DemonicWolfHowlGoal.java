package net.swimmingtuna.lotm.entity.EntityGoals;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.swimmingtuna.lotm.entity.Mobs.ShadowlessDemonicWolfEntity;
import net.swimmingtuna.lotm.init.ItemInit;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Apprentice.TrickFreezing;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Apprentice.TrickWind;
import net.swimmingtuna.lotm.item.BeyonderAbilities.SimpleAbilityItem;
import net.swimmingtuna.lotm.util.BeyonderUtil;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

public class DemonicWolfHowlGoal extends Goal {
    private final ShadowlessDemonicWolfEntity wolf;
    private int howlCooldown = 0;
    private int howlDuration = 0;
    private static final int HOWL_COOLDOWN_TIME = 200; // 10 seconds
    private static final int HOWL_DURATION_TIME = 40; // 2 seconds

    public DemonicWolfHowlGoal(ShadowlessDemonicWolfEntity wolf) {
        this.wolf = wolf;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        // Only howl if there's a target and cooldown is finished
        return this.wolf.getTarget() != null && this.howlCooldown <= 0;
    }

    @Override
    public boolean canContinueToUse() {
        return this.howlDuration > 0 && this.wolf.getTarget() != null;
    }

    @Override
    public void start() {
        this.wolf.playHowlAnimation();
        ShadowlessDemonicWolfEntity wolf = this.wolf;
        this.howlDuration = HOWL_DURATION_TIME;
        this.howlCooldown = HOWL_COOLDOWN_TIME;
        LivingEntity target = this.wolf.getTarget();

        if (target != null) {
            List<WeightedAbility> weightedAbilities = new ArrayList<>();
            int currentSpirituality = BeyonderUtil.getSpirituality(wolf);
            float distanceToTarget = wolf.distanceTo(target);
            addAbilityIfConditionMet(weightedAbilities, wolf, target, currentSpirituality, ItemInit.TRICKFREEZING.get(), distanceToTarget <= 18);
            addAbilityIfConditionMet(weightedAbilities, wolf, target, currentSpirituality, ItemInit.TRICKFOG.get(), distanceToTarget <= BeyonderUtil.getDamage(wolf, ItemInit.TRICKFOG.get()) * 1.6);
            addAbilityIfConditionMet(weightedAbilities, wolf, target, currentSpirituality, ItemInit.TRICKFREEZING.get(), distanceToTarget <= BeyonderUtil.getDamage(wolf, ItemInit.TRICKFREEZING.get()) * 0.9, "freezeAura");
            addAbilityIfConditionMet(weightedAbilities, wolf, target, currentSpirituality, ItemInit.TRICKTUMBLE.get(), BeyonderUtil.getPercentHealthInt(wolf) >= BeyonderUtil.getPercentHealthInt(target));

            int projectileCount = 0;
            float trickBurningDamage = BeyonderUtil.getDamage(wolf, ItemInit.TRICKBURNING.get());
            for (Entity entity : BeyonderUtil.getNonAllyEntitiesNearby(wolf, trickBurningDamage)) {
                if (entity instanceof Projectile) {
                    projectileCount++;
                }
            }
            addAbilityIfConditionMet(weightedAbilities, wolf, target, currentSpirituality, ItemInit.TRICKBURNING.get(), projectileCount >= 3);
            float trickWindDamage = BeyonderUtil.getDamage(wolf, ItemInit.TRICKWIND.get());
            if (distanceToTarget <= trickWindDamage * 0.9) {
                if (BeyonderUtil.getPercentHealthInt(wolf) >= BeyonderUtil.getPercentHealthInt(target)) {
                    addAbilityIfConditionMet(weightedAbilities, wolf, target, currentSpirituality, ItemInit.TRICKWIND.get(), true, "pull");
                } else {
                    addAbilityIfConditionMet(weightedAbilities, wolf, target, currentSpirituality, ItemInit.TRICKWIND.get(), true, "push");
                }
            }
            addAbilityIfConditionMet(weightedAbilities, wolf, target, currentSpirituality, ItemInit.TRICKFLASH.get(), distanceToTarget <= 10);
            addAbilityIfConditionMet(weightedAbilities, wolf, target, currentSpirituality, ItemInit.TRICKLOUDNOISE.get(), distanceToTarget <= BeyonderUtil.getDamage(wolf, ItemInit.TRICKLOUDNOISE.get()) * 0.8);
            addAbilityIfConditionMet(weightedAbilities, wolf, target, currentSpirituality, ItemInit.TRICKBLACKCURTAIN.get(), distanceToTarget > BeyonderUtil.getDamage(wolf, ItemInit.TRICKLOUDNOISE.get()) * 0.8);
            List<WeightedAbility> selectedAbilities = selectWeightedAbilities(weightedAbilities, 2);
            for (WeightedAbility weighted : selectedAbilities) {
                useAbilityVariant(wolf, target, weighted);
            }

            this.wolf.getNavigation().stop();
        }
    }

    private void addAbilityIfConditionMet(List<WeightedAbility> weightedAbilities, LivingEntity mob, LivingEntity target, int currentSpirituality, Item abilityItem, boolean condition) {
        addAbilityIfConditionMet(weightedAbilities, mob, target, currentSpirituality, abilityItem, condition, null);
    }

    private void addAbilityIfConditionMet(List<WeightedAbility> weightedAbilities, LivingEntity mob, LivingEntity target, int currentSpirituality, Item abilityItem, boolean condition, String variant) {
        if (!condition) return;

        if (abilityItem instanceof SimpleAbilityItem ability) {
            String cooldownKey = "abilityCooldownFor" + ability.getDescription().getString();
            int currentCooldown = mob.getPersistentData().getInt(cooldownKey);

            if (currentCooldown == 0 && currentSpirituality >= ability.getRequiredSpirituality()) {
                int priority = ability.getPriority(mob, target);
                if (priority > 0) {
                    weightedAbilities.add(new WeightedAbility(ability, priority, variant));
                }
            }
        }
    }

    private List<WeightedAbility> selectWeightedAbilities(List<WeightedAbility> weightedAbilities, int count) {
        if (weightedAbilities.isEmpty()) {
            return new ArrayList<>();
        }

        List<WeightedAbility> selected = new ArrayList<>();
        List<WeightedAbility> available = new ArrayList<>(weightedAbilities);

        for (int i = 0; i < count && !available.isEmpty(); i++) {
            int totalWeight = available.stream().mapToInt(WeightedAbility::priority).sum();
            int randomWeight = wolf.getRandom().nextInt(totalWeight);

            int currentWeight = 0;
            WeightedAbility selectedAbility = null;

            for (WeightedAbility ability : available) {
                currentWeight += ability.priority();
                if (randomWeight < currentWeight) {
                    selectedAbility = ability;
                    break;
                }
            }

            if (selectedAbility != null) {
                selected.add(selectedAbility);
                available.remove(selectedAbility);
            }
        }

        return selected;
    }

    private void useAbilityVariant(Mob mob, LivingEntity target, WeightedAbility weighted) {
        String variant = weighted.variant();
        Item ability = weighted.ability();

        if (variant != null) {
            switch (variant) {
                case "freezeAura":
                    TrickFreezing.freezeAura(mob);
                    break;
                case "pull":
                    TrickWind.pull(mob);
                    break;
                case "push":
                    TrickWind.push(mob);
                    break;
                default:
                    BeyonderUtil.useAbilityAsMob(mob, ability);
            }
        } else if (ability == ItemInit.TRICKFREEZING.get()) {
            TrickFreezing.freezeEntity(mob, target);
        } else {
            BeyonderUtil.useAbilityAsMob(mob, ability);
        }
    }

    private record WeightedAbility(SimpleAbilityItem ability, int priority, String variant) {
        WeightedAbility(SimpleAbilityItem ability, int priority) {
            this(ability, priority, null);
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
        if (this.howlCooldown > 0) {
            this.howlCooldown--;
        }
        if (this.wolf.getTarget() != null) {
            this.wolf.getLookControl().setLookAt(this.wolf.getTarget(), 30.0F, 30.0F);
        }
    }
}