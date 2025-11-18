package net.swimmingtuna.lotm.item.divination.strategy;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import net.swimmingtuna.lotm.item.divination.task.DivinationSearchTask;
import net.swimmingtuna.lotm.entity.testing.TestingPlayerRegistry;
import net.swimmingtuna.lotm.util.PositionUtils;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Entity-based search strategy.
 *
 * This strategy gathers entities in radius (using PositionUtils), filters by
 * exact registry key match against the query targetKey, and consumes budget
 * proportional to entities checked.
 */
public class EntitySearchStrategy implements SearchStrategy {

    @Override
    public SearchStepResult step(ServerLevel level, DivinationSearchTask task, int stepBudget) {
        if (stepBudget <= 0) return new SearchStepResult(0, null);

        ServerPlayer owner = TestingPlayerRegistry.resolve(level, task.ownerId);
        if (owner == null) return new SearchStepResult(0, null);

        // Short forward pass: catch entities along the captured facing vector first
        try {
            var eye = owner.getEyePosition(1.0f);
            Vec3 look = task.initialLookDir;
            double maxCheck = Math.min(32, task.query.radius());
            double step = 0.5;
            int consumed = 0;
            for (double t = 0; t <= maxCheck && consumed < stepBudget; t += step) {
                double cx = eye.x + look.x * t;
                double cy = eye.y + look.y * t;
                double cz = eye.z + look.z * t;
                var aabb = new net.minecraft.world.phys.AABB(cx - 0.5, cy - 0.5, cz - 0.5, cx + 0.5, cy + 0.5, cz + 0.5);
                var found = level.getEntitiesOfClass(Entity.class, aabb);
                consumed++;
                for (Entity e : found) {
                    var key = ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
                    if (key != null) {
                        String targetKey = task.query.targetKey();
                        if (key.toString().equalsIgnoreCase(targetKey) || key.getPath().equalsIgnoreCase(targetKey) || ("minecraft:" + key.getPath()).equalsIgnoreCase(targetKey)) {
                            task.foundEntityId = e.getId();
                            return new SearchStepResult(consumed, e.blockPosition());
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}

        // gather candidates within radius and sort by distance to owner (closest first)
        List<Entity> candidates = PositionUtils.getEntitiesInRadius(level, owner.blockPosition(), Entity.class, task.query.radius());
        candidates.sort((a, b) -> Double.compare(a.position().distanceToSqr(owner.position()), b.position().distanceToSqr(owner.position())));

        int consumed = 0;

        for (Entity e : candidates) {
            if (consumed >= stepBudget) break;
            consumed++;

            EntityType<?> type = e.getType();
            var key = ForgeRegistries.ENTITY_TYPES.getKey(type);
            boolean matches = false;
            if (key != null) {
                String targetKey = task.query.targetKey();
                if (key.toString().equalsIgnoreCase(targetKey)) matches = true;
                else if (key.getPath().equalsIgnoreCase(targetKey)) matches = true;
                else {
                    // try with minecraft: prefix
                    if (("minecraft:" + key.getPath()).equalsIgnoreCase(targetKey)) matches = true;
                }
            }
            if (matches) {
                // found
                BlockPos found = e.blockPosition();
                task.foundEntityId = e.getId();
                return new SearchStepResult(consumed, found);
            }
        }

        return new SearchStepResult(consumed, null);
    }
}
