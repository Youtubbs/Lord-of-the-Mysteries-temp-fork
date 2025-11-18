package net.swimmingtuna.lotm.item.divination.strategy;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.swimmingtuna.lotm.item.divination.task.DivinationSearchTask;
import net.swimmingtuna.lotm.entity.testing.TestingPlayerRegistry;
import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Ring-based biome search inspired by Nature's Compass.
 *
 * Expands radius incrementally and samples points around each ring. Work is
 * budgeted per tick via the provided stepBudget parameter.
 */
public class BiomeSearchStrategy implements SearchStrategy {

	private int currentRadius = 0; // in blocks
	private int ringIndex = 0; // position index within current ring
	private final int radiusStep = 8; // how much the radius increases per ring

	@Override
	public SearchStepResult step(ServerLevel level, DivinationSearchTask task, int stepBudget) {
		if (stepBudget <= 0) return new SearchStepResult(0, null);

		String targetKey = task.query.targetKey();
		if (targetKey == null || targetKey.isEmpty()) return new SearchStepResult(0, null);

		ServerPlayer owner = TestingPlayerRegistry.resolve(level, task.ownerId);
		if (owner == null) return new SearchStepResult(0, null);

		int consumed = 0;
		int centerX = owner.getBlockX();
		int centerZ = owner.getBlockZ();

		// If radius is zero, check center first
		if (currentRadius == 0) {
			if (consumed < stepBudget) {
				int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, centerX, centerZ);
				BlockPos pos = applyPlaceholderHeight(level, new BlockPos(centerX, y, centerZ));
				var biomeKey = level.getBiome(pos).unwrapKey().orElse(null);
				consumed++;
				if (biomeKey != null && biomeKey.location().toString().equals(targetKey)) {
					return new SearchStepResult(consumed, pos);
				}
			}
			// advance to first ring
			currentRadius = radiusStep;
			ringIndex = 0;
		}

		// Sample rings until budget exhausted
		while (consumed < stepBudget) {
			int r = currentRadius;
			// approximate number of samples around ring (density ~ one sample per 8 blocks)
			int points = Math.max(8, (int) (2 * Math.PI * r / 8.0));

			if (points <= 0) points = 8;

			// iterate ring positions starting at ringIndex
			while (ringIndex < points && consumed < stepBudget) {
				double angle = (2 * Math.PI * ringIndex) / points;
				int x = centerX + (int) Math.round(r * Math.cos(angle));
				int z = centerZ + (int) Math.round(r * Math.sin(angle));

				int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
				BlockPos pos = applyPlaceholderHeight(level, new BlockPos(x, y, z));
				var biomeKey = level.getBiome(pos).unwrapKey().orElse(null);
				consumed++;
				ringIndex++;

				if (biomeKey != null && biomeKey.location().toString().equals(targetKey)) {
					return new SearchStepResult(consumed, pos);
				}
			}

			// finished this ring; expand
			if (ringIndex >= points) {
				currentRadius += radiusStep + ThreadLocalRandom.current().nextInt(radiusStep); // small jitter
				ringIndex = 0;
			}

			// safety: stop if radius exceeds query.radius
			if (currentRadius > Math.max(1, task.query.radius())) {
				// exhausted search area
				return new SearchStepResult(consumed, null);
			}
		}

		return new SearchStepResult(consumed, null);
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

