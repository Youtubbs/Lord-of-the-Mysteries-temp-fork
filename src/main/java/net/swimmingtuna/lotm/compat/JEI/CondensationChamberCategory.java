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
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.blocks.stations.condensation_chamber.recipe.CondensationChamberRecipe;
import net.swimmingtuna.lotm.init.BlockInit;
import org.jetbrains.annotations.Nullable;

public class CondensationChamberCategory implements IRecipeCategory<CondensationChamberRecipe> {
    public static final ResourceLocation UID = new ResourceLocation(LOTM.MOD_ID, "condensation_chamber");
    public static final ResourceLocation TEXTURE = new ResourceLocation(LOTM.MOD_ID, "textures/gui/condensation_chamber_gui.png");
    public static final RecipeType<CondensationChamberRecipe> CONDENSATION_CHAMBER_TYPE = new RecipeType<>(UID, CondensationChamberRecipe.class);
    private final IDrawable background;
    private final IDrawable icon;

    public CondensationChamberCategory(IGuiHelper helper) {
        this.background = helper.createDrawable(TEXTURE, 18, 12, 113, 58);
        this.icon = helper.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(BlockInit.CONDENSATION_CHAMBER.get()));
    }

    @Override
    public RecipeType<CondensationChamberRecipe> getRecipeType() {
        return CONDENSATION_CHAMBER_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("block.lotm.condensation_chamber");
    }

    @SuppressWarnings("removal")
    @Override
    public @Nullable IDrawable getBackground() {
        return this.background;
    }

    @Override
    public @Nullable IDrawable getIcon() {
        return this.icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, CondensationChamberRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 30, 3).addIngredients(recipe.getIngredients().get(0));
        builder.addSlot(RecipeIngredientRole.INPUT, 3, 21).addIngredients(recipe.getIngredients().get(1));
        builder.addSlot(RecipeIngredientRole.INPUT, 90, 34).addIngredients(recipe.getIngredients().get(2));
        builder.addSlot(RecipeIngredientRole.INPUT, 30, 39).addItemStack(ItemStack.EMPTY);
        builder.addSlot(RecipeIngredientRole.OUTPUT, 90, 12).addItemStack(recipe.getResultItem(null));
    }


}
