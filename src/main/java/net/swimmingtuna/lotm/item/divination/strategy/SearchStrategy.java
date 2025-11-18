package net.swimmingtuna.lotm.item.divination.strategy;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.swimmingtuna.lotm.item.divination.task.DivinationSearchTask;

import javax.annotation.Nullable;

/**
 * Strategy used by divination tasks to perform incremental search steps.
 */
public interface SearchStrategy {

	/**
	 * Perform a single step (or a bounded number of work units) of the search.
	 *
	 * @param level the server level where the search runs
	 * @param task the search task carrying state
	 * @param stepBudget how many work-units the strategy may consume in this call
	 * @return a SearchStepResult describing work consumed and an optional found position
	 */
	SearchStepResult step(ServerLevel level, DivinationSearchTask task, int stepBudget);

	/**
	 * Result of a single search step.
	 *
	 * @param stepsConsumed number of work-units consumed during the step
	 * @param foundPos optional found position (null when nothing found this step)
	 */
	record SearchStepResult(int stepsConsumed, @Nullable BlockPos foundPos) {}
}

