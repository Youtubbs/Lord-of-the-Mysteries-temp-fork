package net.swimmingtuna.lotm.compat.JEI;

import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.blocks.stations.potion_cauldron.recipe.PotionCauldronRecipe;
import net.swimmingtuna.lotm.init.BlockInit;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class PotionCraftingCategory implements IRecipeCategory<PotionCauldronRecipe> {
    public static final ResourceLocation UID = new ResourceLocation(LOTM.MOD_ID, "potion_crafting");
    public static final ResourceLocation TEXTURE = new ResourceLocation(LOTM.MOD_ID,"textures/gui/potion_cauldron_station.png");
    public static final RecipeType<PotionCauldronRecipe> POTION_CRAFTING_TYPE = new RecipeType<>(UID, PotionCauldronRecipe.class);
    private final IDrawable background;
    private final IDrawable icon;

    public PotionCraftingCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createDrawable(TEXTURE, 15, 26, 146, 146);
        this.icon = guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(BlockInit.POTION_CAULDRON.get()));
    }


    @Override
    public @NotNull RecipeType<PotionCauldronRecipe> getRecipeType() {
        return POTION_CRAFTING_TYPE;
    }


    @Override
    public Component getTitle() {
        return Component.translatable("block.lotm.potion_cauldron");
    }

    @Override
    public @Nullable IDrawable getIcon() {
        return icon;
    }

    @SuppressWarnings("removal")
    @Override
    public @Nullable IDrawable getBackground() {
        return background;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, PotionCauldronRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 36, 29).addIngredients(recipe.getMainIngredients().get(0));
        builder.addSlot(RecipeIngredientRole.INPUT, 94, 29).addIngredients(recipe.getMainIngredients().get(1));
        builder.addSlot(RecipeIngredientRole.INPUT, 25, 77).addIngredients(recipe.getSupplementaryIngredients().get(0));
        builder.addSlot(RecipeIngredientRole.INPUT, 65, 114).addIngredients(recipe.getSupplementaryIngredients().get(1));
        builder.addSlot(RecipeIngredientRole.INPUT, 105, 77).addIngredients(recipe.getSupplementaryIngredients().get(2));
        builder.addSlot(RecipeIngredientRole.INPUT, 65, 89).addItemStack(recipe.getFlask());
        builder.addSlot(RecipeIngredientRole.OUTPUT, 65, 66).addItemStack(recipe.getResultItem(null));

    }

}
