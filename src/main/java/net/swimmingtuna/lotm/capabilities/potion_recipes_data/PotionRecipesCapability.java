package net.swimmingtuna.lotm.capabilities.potion_recipes_data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.util.INBTSerializable;
import net.swimmingtuna.lotm.beyonder.api.BeyonderClass;
import net.swimmingtuna.lotm.init.BeyonderClassInit;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

public class PotionRecipesCapability implements IPotionRecipesCapability, INBTSerializable<CompoundTag> {
    private HashMap<BeyonderClass, HashSet<Integer>> recipes = new HashMap<>();


    @Override
    public HashMap<BeyonderClass, HashSet<Integer>> recipes() {
        return recipes;
    }

    @Override
    public void giveRecipe(BeyonderClass pathway, int sequence) {
        recipes.computeIfAbsent(pathway, k -> new HashSet<>()).add(sequence);
    }

    @Override
    public void removeRecipe(BeyonderClass pathway, int sequence) {
        if (recipes.containsKey(pathway)) {
            recipes.get(pathway).remove(sequence);
            if (recipes.get(pathway).isEmpty()) {
                recipes.remove(pathway);
            }
        }
    }

    @Override
    public void removeAllRecipes() {
        recipes.clear();
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        ListTag pathwaysList = new ListTag();

        for (Map.Entry<BeyonderClass, HashSet<Integer>> entry : recipes.entrySet()) {
            BeyonderClass pathway = entry.getKey();
            ResourceLocation id = BeyonderClassInit.getRegistry().getKey(pathway);

            if (id == null) continue;

            CompoundTag pathwayTag = new CompoundTag();
            pathwayTag.putString("Pathway", id.toString());

            ListTag sequencesList = new ListTag();
            for (Integer seq : entry.getValue()) {
                sequencesList.add(IntTag.valueOf(seq));
            }

            pathwayTag.put("Sequences", sequencesList);
            pathwaysList.add(pathwayTag);
        }

        tag.put("Recipes", pathwaysList);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag nbt) {
        recipes.clear();

        if (nbt.contains("Recipes")) {
            ListTag pathwaysList = nbt.getList("Recipes", 10);

            for (int i = 0; i < pathwaysList.size(); i++) {
                CompoundTag pathwayTag = pathwaysList.getCompound(i);
                ResourceLocation id = new ResourceLocation(pathwayTag.getString("Pathway"));
                BeyonderClass pathway = BeyonderClassInit.getRegistry().getValue(id);

                if (pathway == null) continue;

                ListTag sequencesList = pathwayTag.getList("Sequences", 3);
                HashSet<Integer> sequences = new HashSet<>();

                for (int j = 0; j < sequencesList.size(); j++) {
                    sequences.add(sequencesList.getInt(j));
                }

                recipes.put(pathway, sequences);
            }
        }
    }

    public void copyFrom(PotionRecipesCapability other) {
        this.recipes.clear();
        for (Map.Entry<BeyonderClass, HashSet<Integer>> entry : other.recipes.entrySet()) {
            this.recipes.put(entry.getKey(), new HashSet<>(entry.getValue()));
        }
    }
}
