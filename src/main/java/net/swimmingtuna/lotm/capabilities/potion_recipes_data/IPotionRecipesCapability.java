package net.swimmingtuna.lotm.capabilities.potion_recipes_data;

import net.swimmingtuna.lotm.beyonder.api.BeyonderClass;

import java.util.HashMap;
import java.util.HashSet;

public interface IPotionRecipesCapability {
    HashMap<BeyonderClass, HashSet<Integer>> recipes();                                 //<Pathway, HashSet of all sequences>


    void giveRecipe(BeyonderClass pathway, int sequence);                               //Gives a recipe to a player
    void removeRecipe(BeyonderClass pathway, int sequence);                             //Removes a recipe from a player
    void removeAllRecipes();                                                            //Removes all recipes from a player
}
