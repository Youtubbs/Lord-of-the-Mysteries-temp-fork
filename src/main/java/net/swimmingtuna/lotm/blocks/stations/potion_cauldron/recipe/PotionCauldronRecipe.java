package net.swimmingtuna.lotm.blocks.stations.potion_cauldron.recipe;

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
import net.swimmingtuna.lotm.beyonder.api.BeyonderClass;
import net.swimmingtuna.lotm.init.ItemInit;
import net.swimmingtuna.lotm.item.BeyonderPotions.BeyonderCharacteristic;
import net.swimmingtuna.lotm.item.BeyonderPotions.BeyonderPotion;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class PotionCauldronRecipe implements Recipe<SimpleContainer> {
    private final NonNullList<Ingredient> mainIngredients;
    private final NonNullList<Ingredient> supplementaryIngredients;
    private final ItemStack flask;
    private final ItemStack output;
    private final ResourceLocation id;

    public PotionCauldronRecipe(NonNullList<Ingredient> mainIngredients, NonNullList<Ingredient> supplementaryIngredients, ItemStack flask, ItemStack output, ResourceLocation id) {
        this.mainIngredients = mainIngredients;
        this.supplementaryIngredients = supplementaryIngredients;
        this.flask = flask;
        this.output = output;
        this.id = id;
    }

    @Override
    public boolean matches(SimpleContainer container, Level level) {
        if (level.isClientSide()) return false;

        ItemStack slot0 = container.getItem(0);
        ItemStack slot1 = container.getItem(1);

        boolean hasMatchingCharacteristic = false;

        BeyonderClass recipePathway = BeyonderPotion.getPathway(output);
        int recipeSequence = BeyonderPotion.getSequence(output);

        if (!slot0.isEmpty() && slot0.getItem() == ItemInit.BEYONDER_CHARACTERISTIC.get()) {
            BeyonderCharacteristic characteristicItem = (BeyonderCharacteristic) slot0.getItem();
            BeyonderClass charPath = characteristicItem.getPathway(slot0);
            int charSeq = characteristicItem.getSequence(slot0);

            if (charPath != null && charPath.equals(recipePathway) && charSeq == recipeSequence) {
                hasMatchingCharacteristic = true;
            }
        }

        if (!hasMatchingCharacteristic && !slot1.isEmpty() && slot1.getItem() == ItemInit.BEYONDER_CHARACTERISTIC.get()) {
            BeyonderCharacteristic characteristicItem = (BeyonderCharacteristic) slot1.getItem();
            BeyonderClass charPath = characteristicItem.getPathway(slot1);
            int charSeq = characteristicItem.getSequence(slot1);

            if (charPath != null && charPath.equals(recipePathway) && charSeq == recipeSequence) {
                hasMatchingCharacteristic = true;
            }
        }

        if (hasMatchingCharacteristic) {
            List<ItemStack> suppInputs = new ArrayList<>();
            for (int i = 2; i <= 4; i++) {
                ItemStack stack = container.getItem(i);
                if (!stack.isEmpty()) suppInputs.add(stack.copy());
            }

            for (Ingredient ingredient : supplementaryIngredients) {
                boolean matched = false;
                for (Iterator<ItemStack> it = suppInputs.iterator(); it.hasNext();) {
                    ItemStack input = it.next();
                    if (ingredient.test(input)) {
                        it.remove();
                        matched = true;
                        break;
                    }
                }
                if (!matched) return false;
            }

            return ItemStack.isSameItemSameTags(container.getItem(5), flask);
        }

        List<ItemStack> mainInputs = new ArrayList<>();
        for (int i = 0; i <= 1; i++) {
            ItemStack stack = container.getItem(i);
            if (!stack.isEmpty()) mainInputs.add(stack.copy());
        }

        for (Ingredient ingredient : mainIngredients) {
            boolean matched = false;
            for (Iterator<ItemStack> it = mainInputs.iterator(); it.hasNext();) {
                ItemStack input = it.next();
                if (ingredient.test(input)) {
                    it.remove();
                    matched = true;
                    break;
                }
            }
            if (!matched) return false;
        }

        List<ItemStack> suppInputs = new ArrayList<>();
        for (int i = 2; i <= 4; i++) {
            ItemStack stack = container.getItem(i);
            if (!stack.isEmpty()) suppInputs.add(stack.copy());
        }

        for (Ingredient ingredient : supplementaryIngredients) {
            boolean matched = false;
            for (Iterator<ItemStack> it = suppInputs.iterator(); it.hasNext();) {
                ItemStack input = it.next();
                if (ingredient.test(input)) {
                    it.remove();
                    matched = true;
                    break;
                }
            }
            if (!matched) return false;
        }

        return ItemStack.isSameItemSameTags(container.getItem(5), flask);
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

    public ItemStack getFlask() {
        return flask.copy();
    }

    public NonNullList<Ingredient> getMainIngredients() {
        return mainIngredients;
    }

    public NonNullList<Ingredient> getSupplementaryIngredients() {
        return supplementaryIngredients;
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

    public static class Type implements RecipeType<PotionCauldronRecipe>{
        public static final Type INSTANCE = new Type();
        public static final String ID = "potion_cauldron";
    }

    public static class Serializer implements RecipeSerializer<PotionCauldronRecipe>{
        public static final Serializer INSTANCE = new Serializer();
        public static final ResourceLocation ID = new ResourceLocation(LOTM.MOD_ID, "potion_cauldron");

        @Override
        public PotionCauldronRecipe fromJson(ResourceLocation pRecipeId, JsonObject pSerializedRecipe) {
            String pathway = GsonHelper.getAsString(pSerializedRecipe, "pathway");
            int sequence = GsonHelper.getAsInt(pSerializedRecipe, "sequence");

            BeyonderClass beyonderClass = BeyonderUtil.getPathwayFromName(pathway);
            if (beyonderClass == null) {
                throw new IllegalStateException("Invalid pathway name in recipe " + pRecipeId + ": " + pathway);
            }

            ItemStack output = BeyonderPotion.createPotion(beyonderClass, sequence);
            ItemStack flask = ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(pSerializedRecipe, "flask"));

            JsonArray mainIngredients = GsonHelper.getAsJsonArray(pSerializedRecipe, "main");
            JsonArray supplementaryIngredients = GsonHelper.getAsJsonArray(pSerializedRecipe, "supplementary");

            NonNullList<Ingredient> mainInput = NonNullList.create();
            NonNullList<Ingredient> supplementaryInput = NonNullList.create();

            for(int i = 0; i < mainIngredients.size(); i++) {
                mainInput.add(Ingredient.fromJson(mainIngredients.get(i)));
            }
            for(int i = 0; i < supplementaryIngredients.size(); i++){
                supplementaryInput.add(Ingredient.fromJson(supplementaryIngredients.get(i)));
            }

            return new PotionCauldronRecipe(mainInput, supplementaryInput, flask, output, pRecipeId);
        }

        @Override
        public @Nullable PotionCauldronRecipe fromNetwork(ResourceLocation pRecipeId, FriendlyByteBuf pBuffer) {
            NonNullList<Ingredient> mainInputs = NonNullList.withSize(pBuffer.readInt(), Ingredient.EMPTY);
            NonNullList<Ingredient> supplementaryInputs = NonNullList.withSize(pBuffer.readInt(), Ingredient.EMPTY);

            for(int i = 0; i < mainInputs.size(); i++){
                mainInputs.set(i, Ingredient.fromNetwork(pBuffer));
            }
            for(int i = 0; i < supplementaryInputs.size(); i++){
                supplementaryInputs.set(i, Ingredient.fromNetwork(pBuffer));
            }

            ItemStack flask = pBuffer.readItem();
            ItemStack output = pBuffer.readItem();
            return new PotionCauldronRecipe(mainInputs, supplementaryInputs, flask, output, pRecipeId);
        }

        @Override
        public void toNetwork(FriendlyByteBuf pBuffer, PotionCauldronRecipe pRecipe) {
            pBuffer.writeInt(pRecipe.mainIngredients.size());
            pBuffer.writeInt(pRecipe.supplementaryIngredients.size());

            for(Ingredient ingredient : pRecipe.mainIngredients){
                ingredient.toNetwork(pBuffer);
            }
            for(Ingredient ingredient : pRecipe.supplementaryIngredients){
                ingredient.toNetwork(pBuffer);
            }

            pBuffer.writeItemStack(pRecipe.getFlask(), false);
            pBuffer.writeItemStack(pRecipe.getResultItem(null), false);
        }
    }
}
