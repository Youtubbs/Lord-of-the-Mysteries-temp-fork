package net.swimmingtuna.lotm.world.worldgen;

import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.placement.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockMatchTest;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.init.BlockInit;

import java.util.List;

public class ModWorldgenBootstrap {
    public static final ResourceKey<ConfiguredFeature<?, ?>> ILLUSION_CRYSTAL_CONFIGURED =
            ResourceKey.create(Registries.CONFIGURED_FEATURE,
                    new ResourceLocation(LOTM.MOD_ID, "illusion_crystal_placer"));

    public static final ResourceKey<PlacedFeature> ILLUSION_CRYSTAL_PLACED =
            ResourceKey.create(Registries.PLACED_FEATURE,
                    new ResourceLocation(LOTM.MOD_ID, "illusion_crystal_placer_placed"));

    // Register configured feature
    public static void bootstrapConfigured(BootstapContext<ConfiguredFeature<?, ?>> context) {
        var target = OreConfiguration.target(
                new BlockMatchTest(Blocks.DEEPSLATE_DIAMOND_ORE),
                BlockInit.ILLUSION_CRYSTAL_ORE.get().defaultBlockState()
        );

        var config = new OreConfiguration(List.of(target), 16);
        context.register(ILLUSION_CRYSTAL_CONFIGURED,
                new ConfiguredFeature<>(Feature.ORE, config));
    }

    // Register placed feature
    public static void bootstrapPlaced(BootstapContext<PlacedFeature> context) {
        HolderGetter<ConfiguredFeature<?, ?>> configured = context.lookup(Registries.CONFIGURED_FEATURE);

        context.register(ILLUSION_CRYSTAL_PLACED, new PlacedFeature(
                configured.getOrThrow(ILLUSION_CRYSTAL_CONFIGURED),
                List.of(
                        CountPlacement.of(20),
                        InSquarePlacement.spread(),
                        HeightRangePlacement.uniform(VerticalAnchor.absolute(-64), VerticalAnchor.absolute(32)),
                        BiomeFilter.biome()
                )
        ));
    }
}
