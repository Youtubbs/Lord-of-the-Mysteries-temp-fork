package net.swimmingtuna.lotm.capabilities.potion_recipes_data;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class PotionRecipesProvider implements ICapabilityProvider, INBTSerializable<CompoundTag> {
    public static Capability<IPotionRecipesCapability> POTION_RECIPES = CapabilityManager.get(new CapabilityToken<IPotionRecipesCapability>() {});

    private PotionRecipesCapability potionRecipes = null;
    private final LazyOptional<IPotionRecipesCapability> optional = LazyOptional.of(this::createPotionRecipes);

    private PotionRecipesCapability createPotionRecipes(){
        if(this.potionRecipes == null){
            this.potionRecipes = new PotionRecipesCapability();
        }
        return this.potionRecipes;
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction direction) {
        if(cap == POTION_RECIPES){
            return optional.cast();
        }
        return LazyOptional.empty();
    }

    @Override
    public CompoundTag serializeNBT() {
        return createPotionRecipes().serializeNBT();
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        createPotionRecipes().deserializeNBT(tag);
    }
}