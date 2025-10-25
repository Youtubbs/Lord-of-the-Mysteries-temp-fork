package net.swimmingtuna.lotm.compat.JEI;

import com.mojang.logging.LogUtils;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.ingredients.subtypes.IIngredientSubtypeInterpreter;
import mezz.jei.api.registration.*;
import mezz.jei.api.runtime.IIngredientManager;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.beyonder.api.BeyonderClass;
import net.swimmingtuna.lotm.blocks.stations.condensation_chamber.gui.CondensationChamberScreen;
import net.swimmingtuna.lotm.blocks.stations.condensation_chamber.recipe.CondensationChamberRecipe;
import net.swimmingtuna.lotm.blocks.stations.potion_cauldron.recipe.PotionCauldronRecipe;
import net.swimmingtuna.lotm.capabilities.potion_recipes_data.PotionRecipesUtil;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.init.BlockInit;
import net.swimmingtuna.lotm.blocks.stations.potion_cauldron.gui.PotionCauldronScreen;
import net.swimmingtuna.lotm.init.ItemInit;
import net.swimmingtuna.lotm.item.BeyonderPotions.BeyonderPotion;

import java.util.ArrayList;
import java.util.List;

@JeiPlugin
public class JEILordOfTheMysteries implements IModPlugin {

    private static IJeiRuntime jeiRuntime;

    @Override
    public ResourceLocation getPluginUid() {
        return new ResourceLocation(LOTM.MOD_ID, "jei_lotm");
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        jeiRuntime = runtime;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new PotionCraftingCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new CondensationChamberCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new ItemVariantCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        RecipeManager recipeManager = Minecraft.getInstance().level.getRecipeManager();

        List<CondensationChamberRecipe> condensationChamberRecipes = recipeManager.getAllRecipesFor(CondensationChamberRecipe.Type.INSTANCE);
        registration.addRecipes(CondensationChamberCategory.CONDENSATION_CHAMBER_TYPE, condensationChamberRecipes);

        List<PotionCauldronRecipe> potionCraftingRecipes = recipeManager.getAllRecipesFor(PotionCauldronRecipe.Type.INSTANCE);
        registration.addRecipes(PotionCraftingCategory.POTION_CRAFTING_TYPE, potionCraftingRecipes);

        registerPotions(registration);
    }

    private void registerPotions(IRecipeRegistration registration) {
        Player player = Minecraft.getInstance().player;

        if (player == null) {
            LogUtils.getLogger().warn("Player is null during JEI potion registration");
            return;
        }

        String[] pathways = {"spectator", "warrior", "apprentice", "sailor", "monster"};
        List<ItemStack> potions = new ArrayList<>();

        for (String pathway : pathways) {
            for (int sequence = 9; sequence > 0; sequence--) {
                ItemStack potion = BeyonderPotion.createPotion(pathway, sequence);
                if(PotionRecipesUtil.haveRecipe(player, potion)){
                    potions.add(potion);
                }
            }
        }

        registration.addRecipes(ItemVariantCategory.TYPE, potions);
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addRecipeClickArea(PotionCauldronScreen.class, 82, 109, 12, 5,
                PotionCraftingCategory.POTION_CRAFTING_TYPE);
        registration.addRecipeClickArea(CondensationChamberScreen.class, 72, 33, 22, 15,
                CondensationChamberCategory.CONDENSATION_CHAMBER_TYPE);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(BlockInit.CONDENSATION_CHAMBER.get()), CondensationChamberCategory.CONDENSATION_CHAMBER_TYPE);
        registration.addRecipeCatalyst(new ItemStack(BlockInit.POTION_CAULDRON.get()), PotionCraftingCategory.POTION_CRAFTING_TYPE);
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        registration.registerSubtypeInterpreter(ItemInit.POTION.get(), (stack, context) -> {
            if (!stack.hasTag()) return "";
            CompoundTag tag = stack.getTag();
            String element = tag.getString("pathway");
            int form = tag.getInt("sequence");
            return element + "-" + form;
        });
    }
}