package net.swimmingtuna.lotm.world.worlddata;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraftforge.common.data.DatapackBuiltinEntriesProvider;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.world.worldgen.ModWorldgenBootstrap;

import java.util.Set;
import java.util.concurrent.CompletableFuture;

public class ModWorldgenData extends DatapackBuiltinEntriesProvider {
    public ModWorldgenData(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries, new RegistrySetBuilder()
                        .add(Registries.CONFIGURED_FEATURE, ModWorldgenBootstrap::bootstrapConfigured)
                        .add(Registries.PLACED_FEATURE, ModWorldgenBootstrap::bootstrapPlaced),
                Set.of(LOTM.MOD_ID));
    }
}
