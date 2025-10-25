package net.swimmingtuna.lotm.init;

import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.blocks.stations.condensation_chamber.recipe.CondensationChamberRecipe;
import net.swimmingtuna.lotm.blocks.stations.potion_cauldron.recipe.PotionCauldronRecipe;

public class RecipeInit {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, LOTM.MOD_ID);

    public static final RegistryObject<RecipeSerializer<CondensationChamberRecipe>> CONDENSATION_CHAMBER_SERIALIZER =
            SERIALIZERS.register("condensation_chamber", () -> CondensationChamberRecipe.Serializer.INSTANCE);
    public static final RegistryObject<RecipeSerializer<PotionCauldronRecipe>> POTION_CAULDRON_SERIALIZER =
            SERIALIZERS.register("potion_cauldron", () -> PotionCauldronRecipe.Serializer.INSTANCE);

    public static void register(IEventBus eventBus){
        SERIALIZERS.register(eventBus);
    }
}
