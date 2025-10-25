package net.swimmingtuna.lotm.capabilities.potion_recipes_data;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.swimmingtuna.lotm.beyonder.api.BeyonderClass;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.init.ItemInit;
import net.swimmingtuna.lotm.item.BeyonderPotions.BeyonderPotion;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Optional;

public class PotionRecipesUtil {
    public static Optional<IPotionRecipesCapability> getPotionRecipesData(LivingEntity entity){
        return entity.getCapability(PotionRecipesProvider.POTION_RECIPES).resolve();
    }

    public static HashMap<BeyonderClass, HashSet<Integer>> getRecipes(LivingEntity entity){
        return getPotionRecipesData(entity).map(IPotionRecipesCapability::recipes).orElse(new HashMap<>());
    }

    public static boolean haveRecipe(LivingEntity entity, BeyonderClass pathway, int sequence){
        HashMap<BeyonderClass, HashSet<Integer>> recipes = getRecipes(entity);
        if(!recipes.containsKey(pathway)) return false;
        HashSet<Integer> sequences = recipes.get(pathway);
        return sequences.contains(sequence);
    }

    public static boolean haveRecipe(LivingEntity entity, String pathwayName, int sequence){
        HashMap<BeyonderClass, HashSet<Integer>> recipes = getRecipes(entity);
        Optional<BeyonderClass> optional = BeyonderClassInit.getBeyonderClassByName(pathwayName);
        BeyonderClass pathway = optional.orElse(null);
        if(!recipes.containsKey(pathway)) return false;
        HashSet<Integer> sequences = recipes.get(pathway);
        return sequences.contains(sequence);
    }

    public static boolean haveRecipe(LivingEntity entity, ItemStack stack){
        if(stack.is(ItemInit.POTION.get())){
            BeyonderClass pathway = BeyonderPotion.getPathway(stack);
            int sequence = BeyonderPotion.getSequence(stack);
            HashMap<BeyonderClass, HashSet<Integer>> recipes = getRecipes(entity);
            if(!recipes.containsKey(pathway)) return false;
            HashSet<Integer> sequences = recipes.get(pathway);
            return sequences.contains(sequence);
        }
        return false;
    }

    public static void giveRecipe(LivingEntity entity, BeyonderClass pathway, int sequence){
        entity.getCapability(PotionRecipesProvider.POTION_RECIPES).ifPresent(data -> {
            data.giveRecipe(pathway, sequence);
        });
    }

    public static void removeRecipe(LivingEntity entity, BeyonderClass pathway, int sequence){
        entity.getCapability(PotionRecipesProvider.POTION_RECIPES).ifPresent(data -> {
            data.removeRecipe(pathway, sequence);
        });
    }

    public static void giveAllRecipes(LivingEntity entity){
        entity.getCapability(PotionRecipesProvider.POTION_RECIPES).ifPresent(data -> {
            for(BeyonderClass pathway : BeyonderClassInit.getRegistry()) {
                for(int sequence = 0; sequence <= 9; sequence++){
                    data.giveRecipe(pathway, sequence);
                }
            }
        });
    }

    public static void removeAllRecipes(LivingEntity entity){
        entity.getCapability(PotionRecipesProvider.POTION_RECIPES).ifPresent(IPotionRecipesCapability::removeAllRecipes);
    }

    public static void giveAllRecipesFromPathway(LivingEntity entity, BeyonderClass pathway){
        entity.getCapability(PotionRecipesProvider.POTION_RECIPES).ifPresent(data -> {
            for(int sequence = 0; sequence <= 9; sequence++){
                data.giveRecipe(pathway, sequence);
            }
        });
    }

    public static void removeAllRecipesFromPathway(LivingEntity entity, BeyonderClass pathway){
        entity.getCapability(PotionRecipesProvider.POTION_RECIPES).ifPresent(data -> {
            for(int sequence = 0; sequence <= 9; sequence++){
                data.removeRecipe(pathway, sequence);
            }
        });
    }
}
