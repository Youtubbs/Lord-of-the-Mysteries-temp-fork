package net.swimmingtuna.lotm.item.divination.task;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.swimmingtuna.lotm.item.divination.DivinationChannelMode;
import net.swimmingtuna.lotm.item.divination.DivinationQuery;
import net.swimmingtuna.lotm.item.divination.strategy.SearchStrategy;
import net.swimmingtuna.lotm.item.divination.strategy.SearchStrategy.SearchStepResult;
import net.swimmingtuna.lotm.entity.testing.TestingPlayerRegistry;
import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Represents an in-progress divination search. The task holds mutable state and
 * is advanced via {@link #tick(ServerLevel)} calls made by the manager.
 *
 * This class intentionally contains no networking code - it only updates local
 * state. The task manager is responsible for sending packets when the state
 * changes.
 */
public class DivinationSearchTask {

	public enum State {
		CHANNELING,
		SEARCHING,
		STOPPED_BY_INTERFERENCE,
		SUCCESS,
		FAIL,
		CANCELLED
	}

	public final UUID ownerId;
	public final UUID taskId;
	public final DivinationQuery query;
	public final Vec3 anchorPos;
	public final Vec3 initialLookDir;
	public final DivinationChannelMode channelMode;

	public int remainingBudget;
	public final int perTickBudget;
	public int channelTicksLeft;

	@Nullable
	public BlockPos foundPos;
	@Nullable
	public Integer foundEntityId;

	public final List<Vec3> waypoints = new ArrayList<>();

	public State state;

	public final SearchStrategy strategy;

	public DivinationSearchTask(UUID ownerId, UUID taskId, DivinationQuery query,
			Vec3 anchorPos, Vec3 initialLookDir,
			int remainingBudget, int perTickBudget, int channelTicksLeft,
			DivinationChannelMode channelMode, SearchStrategy strategy) {
		this.ownerId = Objects.requireNonNull(ownerId);
		this.taskId = Objects.requireNonNull(taskId);
		this.query = Objects.requireNonNull(query);
		this.anchorPos = Objects.requireNonNull(anchorPos);
		this.initialLookDir = Objects.requireNonNull(initialLookDir);
		this.remainingBudget = remainingBudget;
		this.perTickBudget = perTickBudget;
		this.channelTicksLeft = channelTicksLeft;
		this.channelMode = Objects.requireNonNull(channelMode);
		this.strategy = Objects.requireNonNull(strategy);
		this.state = State.CHANNELING;
	}

	/**
	 * Advance the task by one server tick. Returns the new state when a state
	 * transition occurred during this tick, or null when the state remains the
	 * same (but internal progress such as waypoints may still be appended).
	 */
	@Nullable
	public State tick(ServerLevel level) {
		if (state == State.CHANNELING) {
			channelTicksLeft = Math.max(0, channelTicksLeft - 1);
			if (channelTicksLeft <= 0) {
				state = State.SEARCHING;
				return State.SEARCHING;
			}
			return null;
		}

		if (state == State.SEARCHING) {
			// perform work according to strategy
			SearchStepResult result = strategy.step(level, this, perTickBudget);
			if (state != State.SEARCHING) {
				return state;
			}
			int consumed = Math.max(0, result.stepsConsumed());
			remainingBudget -= consumed;

			// append an intermediate waypoint to give the client a sense of progress
			if (consumed > 0) {
				ServerPlayer owner = TestingPlayerRegistry.resolve(level, ownerId);
				if (owner != null) {
					Vec3 pos = owner.position();
					if (waypoints.isEmpty() || waypoints.get(waypoints.size() - 1).distanceToSqr(pos) > 0.04) {
						waypoints.add(pos);
					}
				}
			}

			if (result.foundPos() != null) {
				this.foundPos = result.foundPos();
				waypoints.add(Vec3.atCenterOf(this.foundPos));
				state = State.SUCCESS;
				return State.SUCCESS;
			}

			if (remainingBudget <= 0) {
				state = State.FAIL;
				return State.FAIL;
			}

			return null;
		}

		// Other terminal states: nothing to do on tick
		return null;
	}

	public void cancel() {
		this.state = State.CANCELLED;
	}

	public void succeed(BlockPos pos) {
		this.foundPos = pos;
		this.state = State.SUCCESS;
	}

	public void fail() {
		this.state = State.FAIL;
	}

	public void stoppedByInterference() {
		this.state = State.STOPPED_BY_INTERFERENCE;
	}
}

