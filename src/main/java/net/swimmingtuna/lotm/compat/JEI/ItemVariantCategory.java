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
import net.minecraft.world.item.Items;
import net.swimmingtuna.lotm.LOTM;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class ItemVariantCategory implements IRecipeCategory<ItemStack> {
    public static final ResourceLocation UID = new ResourceLocation(LOTM.MOD_ID, "item_variants");
    public static final RecipeType<ItemStack> TYPE = new RecipeType<>(UID, ItemStack.class);

    private final IDrawable background;
    private final IDrawable icon;

    public ItemVariantCategory(IGuiHelper guiHelper) {
        // Tiny blank background (could use any texture)
        this.background = guiHelper.createBlankDrawable(100, 40);
        this.icon = guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(Items.ITEM_FRAME));
    }

    @Override
    public @NotNull RecipeType<ItemStack> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.literal("Item Variants");
    }

    @SuppressWarnings("removal")
    @Override
    public @Nullable IDrawable getBackground() {
        return background;
    }

    @Override
    public @Nullable IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(@NotNull IRecipeLayoutBuilder builder, @NotNull ItemStack stack, @NotNull IFocusGroup focuses) {
        // Just show the item as the "output"
        builder.addSlot(RecipeIngredientRole.OUTPUT, 42, 12)
                .addItemStack(stack);
    }
}