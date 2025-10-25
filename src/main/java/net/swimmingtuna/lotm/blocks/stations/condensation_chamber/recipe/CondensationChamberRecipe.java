package net.swimmingtuna.lotm.blocks.stations.condensation_chamber.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.swimmingtuna.lotm.LOTM;
import org.jetbrains.annotations.Nullable;

public class CondensationChamberRecipe implements Recipe<SimpleContainer> {
    private final NonNullList<Ingredient> inputItems;
    private final ItemStack output;
    private final ItemStack liquidOutput;
    private final int duration;
    private final ResourceLocation id;

    public CondensationChamberRecipe(NonNullList<Ingredient> inputItems, ItemStack output, ItemStack liquidOutput, int duration, ResourceLocation id) {
        this.inputItems = inputItems;
        this.output = output;
        this.liquidOutput = liquidOutput;
        this.duration = duration;
        this.id = id;
    }

    @Override
    public boolean matches(SimpleContainer pContainer, Level pLevel) {
        if(pLevel.isClientSide()){
            return false;
        }
        Ingredient first = inputItems.get(0);
        boolean firstMatch = first.isEmpty() ? pContainer.getItem(0).isEmpty()
                : first.test(pContainer.getItem(0));

        return firstMatch &&
                inputItems.get(1).test(pContainer.getItem(1)) &&
                inputItems.get(2).test(pContainer.getItem(2));
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return inputItems;
    }

    @Override
    public ItemStack assemble(SimpleContainer pContainer, RegistryAccess pRegistryAccess) {
        return output.copy();
    }

    @Override
    public boolean canCraftInDimensions(int pWidth, int pHeight) {
        return true;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess pRegistryAccess) {
        return output.copy();
    }

    public ItemStack getLiquidOutput(RegistryAccess pRegistryAccess) {
        return liquidOutput.copy();
    }

    public int getDuration(){
        return duration;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Serializer.INSTANCE;
    }

    @Override
    public RecipeType<?> getType() {
        return Type.INSTANCE;
    }

    public static class Type implements RecipeType<CondensationChamberRecipe>{
        public static final Type INSTANCE = new Type();
        public static final String ID = "condensation_chamber";
    }

    public static class Serializer implements RecipeSerializer<CondensationChamberRecipe>{
        public static final Serializer INSTANCE = new Serializer();
        public static final ResourceLocation ID = new ResourceLocation(LOTM.MOD_ID, "condensation_chamber");

        @Override
        public CondensationChamberRecipe fromJson(ResourceLocation pRecipeId, JsonObject pSerializedRecipe) {
            ItemStack output = ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(pSerializedRecipe, "output"));
            ItemStack liquidOutput = ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(pSerializedRecipe, "liquid_output"));

            JsonArray ingredients = GsonHelper.getAsJsonArray(pSerializedRecipe, "ingredients");
            NonNullList<Ingredient> inputs = NonNullList.withSize(3, Ingredient.EMPTY);

            for (int i = 0; i < inputs.size(); i++) {
                JsonObject ingJson = ingredients.get(i).getAsJsonObject();

                if (ingJson.has("empty") && ingJson.get("empty").getAsBoolean()) {
                    inputs.set(i, Ingredient.EMPTY);
                } else {
                    inputs.set(i, Ingredient.fromJson(ingJson));
                }
            }

            int duration = GsonHelper.getAsInt(pSerializedRecipe, "duration", 80);

            return new CondensationChamberRecipe(inputs, output, liquidOutput, duration, pRecipeId);
        }

        @Override
        public @Nullable CondensationChamberRecipe fromNetwork(ResourceLocation pRecipeId, FriendlyByteBuf pBuffer) {
            NonNullList<Ingredient> inputs = NonNullList.withSize(pBuffer.readInt(), Ingredient.EMPTY);

            for(int i = 0; i < inputs.size(); i++){
                inputs.set(i, Ingredient.fromNetwork(pBuffer));
            }

            ItemStack output = pBuffer.readItem();
            ItemStack liquidOutput = pBuffer.readItem();

            int duration = pBuffer.readInt();

            return new CondensationChamberRecipe(inputs, output, liquidOutput, duration, pRecipeId);
        }

        @Override
        public void toNetwork(FriendlyByteBuf pBuffer, CondensationChamberRecipe pRecipe) {
            pBuffer.writeInt(pRecipe.inputItems.size());

            for(Ingredient ingredient : pRecipe.getIngredients()){
                ingredient.toNetwork(pBuffer);
            }

            pBuffer.writeItemStack(pRecipe.getResultItem(null), false);
            pBuffer.writeItemStack(pRecipe.getLiquidOutput(null), false);
            pBuffer.writeInt(pRecipe.getDuration());
        }
    }
}
