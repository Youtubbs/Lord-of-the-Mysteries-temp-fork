package net.swimmingtuna.lotm.client;

import net.minecraft.core.BlockPos;

import net.swimmingtuna.lotm.item.divination.DivinationConfig;

import java.util.UUID;

/**
 * Client-side storage for the latest divination result for brief UI feedback.
 */
public class DivinationResultClient {

    private static volatile LastResult lastResult = null;

    public static class LastResult {
        public final UUID taskId;
        public final BlockPos foundPos;
        public final int outlineEntityId;
        public final boolean announceCoords;
        public int ttl;

        public LastResult(UUID taskId, BlockPos foundPos, int outlineEntityId, boolean announceCoords, int ttl) {
            this.taskId = taskId;
            this.foundPos = foundPos;
            this.outlineEntityId = outlineEntityId;
            this.announceCoords = announceCoords;
            this.ttl = ttl;
        }
    }

    public static void setLastResult(UUID taskId, BlockPos foundPos, int outlineEntityId, boolean announceCoords) {
    // Keep result visible for a short time (configurable duration)
    lastResult = new LastResult(taskId, foundPos, outlineEntityId, announceCoords, DivinationConfig.RESULT_TTL);
    }

    public static LastResult getLastResult() {
        return lastResult;
    }

    public static void tick() {
        if (lastResult != null) {
            lastResult.ttl--;
            if (lastResult.ttl <= 0) lastResult = null;
        }
    }
}
