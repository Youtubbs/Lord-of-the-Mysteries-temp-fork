package net.swimmingtuna.lotm.item.divination.strategy;

import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.item.divination.task.DivinationSearchTask;
import net.swimmingtuna.lotm.entity.testing.TestingPlayerRegistry;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Structure search strategy: uses ServerLevel.findNearestMapStructure to locate
 * a structure matching the provided resource key. This is a coarse, relatively
 * expensive operation so the strategy consumes the provided budget and returns
 * a found position when available.
 */
public class StructureSearchStrategy implements SearchStrategy {

    @Override
    public SearchStepResult step(ServerLevel level, DivinationSearchTask task, int stepBudget) {
        if (stepBudget <= 0) return new SearchStepResult(0, null);

        String key = task.query.targetKey();
        ResourceLocation rl;
        try {
            rl = new ResourceLocation(key);
        } catch (Exception e) {
            return new SearchStepResult(0, null);
        }

        Registry<Structure> registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        HolderSet<Structure> searchSet = resolveSearchSet(key, rl, registry);
        if (searchSet == null || searchSet.size() == 0) {
            LOTM.LOGGER.debug("Divination locate STRUCTURE [{}]: no matching registry entries", key);
            return new SearchStepResult(task.remainingBudget, null);
        }

        ServerPlayer owner = TestingPlayerRegistry.resolve(level, task.ownerId);
        if (owner == null) {
            return new SearchStepResult(1, null);
        }
        BlockPos origin = owner.blockPosition();

        int radius = Math.max(1, task.query.radius());
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        BlockPos found = null;
        try {
            Pair<BlockPos, Holder<Structure>> located = generator.findNearestMapStructure(level, searchSet, origin, radius, false);
            if (located != null) {
                found = located.getFirst();
            }
        } catch (Exception ex) {
            LOTM.LOGGER.warn("Divination locate STRUCTURE [{}]: generator lookup failed", key, ex);
        }

        if (found != null) {
            found = applyPlaceholderHeight(level, found);
            LOTM.LOGGER.debug("Divination locate STRUCTURE [{}]: generator returned {} (radius={})", key, found, radius);
        } else {
            LOTM.LOGGER.debug("Divination locate STRUCTURE [{}]: generator returned no result within radius {}", key, radius);
        }
        return new SearchStepResult(Math.max(stepBudget, task.remainingBudget), found);
    }

    private BlockPos applyPlaceholderHeight(ServerLevel level, BlockPos pos) {
        int placeholderThreshold = level.getMinBuildHeight() + 1;
        int y = pos.getY();
        if (y > placeholderThreshold && y != 0) {
            return pos;
        }
        int baseline = Math.max(100, level.getSeaLevel() + 20);
        int clamped = Mth.clamp(baseline, level.getMinBuildHeight() + 8, level.getMaxBuildHeight() - 4);
        return new BlockPos(pos.getX(), clamped, pos.getZ());
    }

    @Nullable
    private HolderSet<Structure> resolveSearchSet(String key, ResourceLocation rl, Registry<Structure> registry) {
        if (key.startsWith("#")) {
            try {
                ResourceLocation tagLocation = new ResourceLocation(key.substring(1));
                TagKey<Structure> tagKey = TagKey.create(Registries.STRUCTURE, tagLocation);
                return registry.getTag(tagKey).orElse(null);
            } catch (Exception e) {
                return null;
            }
        }

        ResourceKey<Structure> structureKey = ResourceKey.create(Registries.STRUCTURE, rl);
        Optional<Holder.Reference<Structure>> direct = registry.getHolder(structureKey);
        if (direct.isPresent()) {
            return HolderSet.direct(direct.get());
        }

        List<Holder.Reference<Structure>> matches = new ArrayList<>();
        for (Holder.Reference<Structure> holder : registry.holders().toList()) {
            holder.unwrapKey().ifPresent(candidateKey -> {
                if (candidateKey.location().getPath().equalsIgnoreCase(rl.getPath())) {
                    matches.add(holder);
                }
            });
        }
        if (!matches.isEmpty()) {
            return HolderSet.direct(matches);
        }

        TagKey<Structure> fallbackTag = TagKey.create(Registries.STRUCTURE, rl);
        return registry.getTag(fallbackTag).orElse(null);
    }
}
