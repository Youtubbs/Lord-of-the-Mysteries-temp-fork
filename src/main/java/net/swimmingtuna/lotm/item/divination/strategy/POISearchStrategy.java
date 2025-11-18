package net.swimmingtuna.lotm.item.divination.strategy;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.item.divination.task.DivinationSearchTask;
import net.swimmingtuna.lotm.entity.testing.TestingPlayerRegistry;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * POI search strategy: finds the nearest point-of-interest of the requested
 * type using the world's PoiManager. This is a relatively cheap lookup and
 * returns a found BlockPos when available.
 */
public class POISearchStrategy implements SearchStrategy {

    @Override
    public SearchStepResult step(ServerLevel level, DivinationSearchTask task, int stepBudget) {
        if (stepBudget <= 0) return new SearchStepResult(0, null);

        String key = task.query.targetKey();
        if (key == null || key.isEmpty()) return new SearchStepResult(0, null);

        ResourceLocation rl;
        try {
            rl = new ResourceLocation(key);
        } catch (Exception e) {
            return new SearchStepResult(0, null);
        }

        Registry<PoiType> registry = level.registryAccess().registryOrThrow(Registries.POINT_OF_INTEREST_TYPE);
        ResourceKey<PoiType> poiKey = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, rl);
        Optional<Holder.Reference<PoiType>> holder = registry.getHolder(poiKey);
        if (holder.isEmpty()) {
            // allow fallback by path (handles ids given without namespace)
            holder = registry.holders().filter(h -> h.unwrapKey().map(k -> k.location().getPath().equalsIgnoreCase(rl.getPath())).orElse(false)).findFirst();
            if (holder.isEmpty()) {
                LOTM.LOGGER.debug("Divination locate POI [{}]: no matching registry entries", key);
                return new SearchStepResult(0, null);
            }
        }
        ResourceKey<PoiType> resolvedKey = holder.flatMap(Holder::unwrapKey).orElse(poiKey);

        PoiManager poi = level.getPoiManager();
        ServerPlayer owner = TestingPlayerRegistry.resolve(level, task.ownerId);
        if (owner == null) return new SearchStepResult(0, null);

        BlockPos center = owner.blockPosition();
        int maxRadius = Math.max(32, task.query.radius());
        java.util.function.Predicate<Holder<PoiType>> predicate = holderObj -> holderObj.unwrapKey().map(resolvedKey::equals).orElse(false);

        List<Integer> searchSteps = new ArrayList<>();
        int step = 32;
        while (step < maxRadius) {
            searchSteps.add(step);
            step *= 2;
        }
        searchSteps.add(maxRadius);

        Optional<BlockPos> found = Optional.empty();
        for (int searchRadius : searchSteps) {
            found = poi.findClosest(predicate, center, searchRadius, PoiManager.Occupancy.ANY);
            if (found.isPresent()) {
                BlockPos adjusted = applyPlaceholderHeight(level, found.get());
                found = Optional.of(adjusted);
                LOTM.LOGGER.debug("Divination locate POI [{}]: PoiManager returned {} within radius {}", key, adjusted, searchRadius);
                break;
            }
        }
        if (found.isEmpty()) {
            LOTM.LOGGER.debug("Divination locate POI [{}]: no result within radius {}", key, maxRadius);
        }
        return new SearchStepResult(stepBudget, found.orElse(null));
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
}
