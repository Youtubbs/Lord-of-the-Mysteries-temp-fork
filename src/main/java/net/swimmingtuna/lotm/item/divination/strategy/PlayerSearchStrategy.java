package net.swimmingtuna.lotm.item.divination.strategy;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import net.swimmingtuna.lotm.util.PositionUtils;
import net.swimmingtuna.lotm.entity.testing.TestingPlayerRegistry;
import net.swimmingtuna.lotm.item.divination.task.DivinationSearchTask;
import net.swimmingtuna.lotm.item.divination.task.DivinationTaskManager;

import java.util.List;

/**
 * Player-targeted divination strategy.
 *
 * Looks for online players whose name (case-insensitive) or UUID string matches
 * the query.targetKey(). Applies concealment and anti-divination checks borrowed
 * from Astrolabe.handlePlayerDivination.
 */
public class PlayerSearchStrategy implements SearchStrategy {

    @Override
    public SearchStepResult step(ServerLevel level, DivinationSearchTask task, int stepBudget) {
        if (stepBudget <= 0) return new SearchStepResult(0, null);

        ServerPlayer owner = TestingPlayerRegistry.resolve(level, task.ownerId);
        if (owner == null) return new SearchStepResult(0, null);

        MinecraftServer server = level.getServer();
        if (server == null) return new SearchStepResult(0, null);

        List<ServerPlayer> players = server.getPlayerList().getPlayers();

        String targetKey = task.query.targetKey();
        if (targetKey == null) return new SearchStepResult(0, null);

        String targetKeyLower = targetKey.toLowerCase();

        int consumed = 0;

        for (ServerPlayer target : players) {
            if (consumed >= stepBudget) break;
            consumed++;

            // Name match (case-insensitive) or UUID exact match
            String name = target.getGameProfile().getName();
            boolean nameMatches = name != null && name.equalsIgnoreCase(targetKey);
            boolean uuidMatches = target.getUUID().toString().equals(targetKey);

            if (!nameMatches && !uuidMatches) continue;

            // Respect concealment
            if (BeyonderUtil.isConcealed(target)) {
                continue;
            }

            // Distance and anti-div checks (mirror Astrolabe logic)
            double distance = PositionUtils.getDistance(owner.blockPosition(), target.blockPosition());
            if (distance > task.query.radius() * 10) {
                continue;
            }

            Vec3 impact = Vec3.atCenterOf(target.blockPosition());
            boolean allowed = DivinationTaskManager.instance().handleDirectPlayerDivination(task, owner, target, impact);
            if (!allowed) {
                return new SearchStepResult(consumed, null);
            }

            // Allowed: set found entity id and return their position
            task.foundEntityId = target.getId();
            BlockPos pos = target.blockPosition();
            return new SearchStepResult(consumed, pos);
        }

        return new SearchStepResult(consumed, null);
    }
}
