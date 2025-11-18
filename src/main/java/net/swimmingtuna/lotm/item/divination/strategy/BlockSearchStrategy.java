package net.swimmingtuna.lotm.item.divination.strategy;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import net.swimmingtuna.lotm.item.divination.task.DivinationTaskManager;
import net.swimmingtuna.lotm.item.divination.task.DivinationSearchTask;
import net.swimmingtuna.lotm.item.divination.DivinationConfig;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import net.swimmingtuna.lotm.networking.LOTMNetworkHandler;
import net.swimmingtuna.lotm.networking.packet.DivinationPathUpdateS2C;
import java.util.UUID;

/**
 * Searches for a specific block by sweeping a rectangular prism projected from the
 * diviner's position along their current look direction.
 * Strategy notes:
 * - Only evaluates blocks inside the prism footprint (square side = ceil(divination level / 3), clamped by optional overrides).
 * - Respects loaded chunks and step budgets; avoids loading additional chunks.
 * - Emits a temporary redstone wireframe to show the inspection bounds once per search.
 */
public class BlockSearchStrategy implements SearchStrategy {

    private static final Vec3 WORLD_UP = new Vec3(0.0, 1.0, 0.0);
    private static final double PRISM_START_OFFSET = 1.0;

    private Vec3 initialLookDir;
    private Vec3 rightDir;
    private Vec3 upDir;
    private Vec3 startAnchor;

    private boolean capturedLook = false;
    private boolean chunkLimitHit = false;
    private long lastProjectionTick = Long.MIN_VALUE;
    private long searchStartTick = Long.MIN_VALUE;
    private double smoothedDepth = 0.0;
    private double lastProjectionDepth = -1.0;
    private long lastProjectionSendTick = Long.MIN_VALUE;
    private int lastProjectionLayer = -1;

    private double maxDistance;
    private int squareSide;
    private double squareOffsetCenter;
    private int maxStepCount;
    private int scanStep;
    private int lateralIndex;
    private int verticalIndex;
    private int squareArea = 1;

    @Override
    public SearchStepResult step(ServerLevel level, DivinationSearchTask task, int stepBudget) {
        if (stepBudget <= 0) return new SearchStepResult(0, null);

        // Resolve target block from query
        String key = task.query.targetKey();
        ResourceLocation rl = null;
        Block target = null;
        try {
            rl = new ResourceLocation(key);
            target = ForgeRegistries.BLOCKS.getValue(rl);
        } catch (Exception ignored) {}

        // Try common fallback: assume minecraft namespace if none supplied
        if (target == null) {
            try {
                rl = new ResourceLocation("minecraft", key);
                target = ForgeRegistries.BLOCKS.getValue(rl);
            } catch (Exception ignored) {}
        }

        // Final fallback: try matching by path (e.g. 'oak_log') ignoring namespace
        if (target == null) {
            for (Block b : ForgeRegistries.BLOCKS) {
                var k = ForgeRegistries.BLOCKS.getKey(b);
                if (k != null && k.getPath().equalsIgnoreCase(key)) {
                    target = b;
                    break;
                }
            }
        }
        if (target == null) {
            return new SearchStepResult(0, null);
        }

        var ownerId = task.ownerId;
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(ownerId);
        if (owner == null) return new SearchStepResult(0, null);

        ensureInitialization(level, owner, task);
        showProjection(level, owner, task);

        int consumed = 0;

        // Direct line-of-sight check using ray tracing from the player's view
        try {
            HitResult hitResult = owner.pick(8.0d, 1.0f, false);
            if (hitResult.getType() == HitResult.Type.BLOCK && hitResult instanceof BlockHitResult blockHit) {
                BlockPos hitPos = blockHit.getBlockPos();
                BlockState hitState = level.getBlockState(hitPos);
                if (hitState != null && hitState.getBlock() == target) {
                    return new SearchStepResult(1, hitPos);
                }
            }
        } catch (Throwable ignored) {}

        if (chunkLimitHit) {
            return new SearchStepResult(consumed, null);
        }

        int layerLimit = computeLayerLimit(level, owner);

        while (consumed < stepBudget && scanStep <= maxStepCount) {
            if (scanStep >= layerLimit) {
                break;
            }
            Vec3 baseCenter = startAnchor.add(initialLookDir.scale(PRISM_START_OFFSET + scanStep));
            double lateralOffset = lateralIndex - squareOffsetCenter;
            double verticalOffset = verticalIndex - squareOffsetCenter;
            Vec3 sampleVec = baseCenter
                .add(rightDir.scale(lateralOffset))
                .add(upDir.scale(verticalOffset));

            BlockPos pos = new BlockPos(Mth.floor(sampleVec.x), Mth.floor(sampleVec.y), Mth.floor(sampleVec.z));
            if (!level.hasChunkAt(pos)) {
                chunkLimitHit = true;
                break;
            }

            if (pos.getY() < level.getMinBuildHeight() || pos.getY() >= level.getMaxBuildHeight()) {
                advanceIndices();
                continue;
            }

            double forwardDistance = sampleVec.subtract(startAnchor).dot(initialLookDir);
            if (forwardDistance < PRISM_START_OFFSET - 0.5 || forwardDistance > maxDistance + 0.5) {
                advanceIndices();
                continue;
            }

            consumed++;
            BlockState state = level.getBlockState(pos);
            if (state != null && state.getBlock() == target) {
                advanceIndices();
                return new SearchStepResult(consumed, pos);
            }

            advanceIndices();
        }

        return new SearchStepResult(consumed, null);
    }

    private void ensureInitialization(ServerLevel level, ServerPlayer owner, DivinationSearchTask task) {
        if (capturedLook) return;

        Vec3 look = task.initialLookDir;
        if (look == null || !Double.isFinite(look.lengthSqr()) || look.lengthSqr() < 1.0e-4) {
            look = owner.getViewVector(1.0f);
        }
        if (look == null || !Double.isFinite(look.lengthSqr()) || look.lengthSqr() < 1.0e-4) {
            look = new Vec3(0.0, 0.0, 1.0);
        }
        initialLookDir = look.normalize();

        Vec3 referenceUp = WORLD_UP;
        double alignment = Math.abs(initialLookDir.dot(referenceUp));
        if (alignment > 0.975) {
            referenceUp = new Vec3(0.0, 0.0, 1.0);
        }

        rightDir = initialLookDir.cross(referenceUp);
        if (!Double.isFinite(rightDir.lengthSqr()) || rightDir.lengthSqr() < 1.0e-4) {
            rightDir = initialLookDir.cross(new Vec3(1.0, 0.0, 0.0));
        }
        if (!Double.isFinite(rightDir.lengthSqr()) || rightDir.lengthSqr() < 1.0e-4) {
            rightDir = new Vec3(1.0, 0.0, 0.0);
        }
        rightDir = rightDir.normalize();

        upDir = rightDir.cross(initialLookDir);
        if (!Double.isFinite(upDir.lengthSqr()) || upDir.lengthSqr() < 1.0e-4) {
            upDir = WORLD_UP;
        }
        upDir = upDir.normalize();

        Vec3 anchor = task.anchorPos;
        if (anchor == null || !Double.isFinite(anchor.lengthSqr())) {
            anchor = owner.position();
        }
        startAnchor = anchor.add(0.0, owner.getBbHeight() * 0.5, 0.0);

        float divination = BeyonderUtil.getDivination(owner);
        int maxSquare = Math.max(1, Mth.ceil(divination / 2.5f));
        var override = DivinationTaskManager.get().getScanBoxOverride(owner.getUUID());
        int chosenSquare = override.isPresent() ? Mth.clamp(override.getAsInt(), 1, maxSquare) : maxSquare;
        squareSide = Math.max(1, chosenSquare);
        squareOffsetCenter = (squareSide - 1) * 0.5;

        double skillRadius = 10.0 * Math.pow(Math.max(0.0f, divination), 1.25);
        double cappedDistance = Math.min(task.query.radius(), skillRadius);
        maxDistance = Math.max(PRISM_START_OFFSET, cappedDistance);
        maxStepCount = Math.max(0, (int) Math.floor(maxDistance - PRISM_START_OFFSET));

        scanStep = 0;
        lateralIndex = 0;
        verticalIndex = 0;
        chunkLimitHit = false;
        squareArea = Math.max(1, squareSide * squareSide);
        searchStartTick = level.getGameTime();
        smoothedDepth = 0.0;
        lastProjectionDepth = -1.0;
        lastProjectionLayer = -1;
        lastProjectionSendTick = Long.MIN_VALUE;

        capturedLook = true;
    }

    private static final int PRISM_EDGE_COLOR = 0xFF3333;

    private void showProjection(ServerLevel level, ServerPlayer owner, DivinationSearchTask task) {
        if (maxDistance < PRISM_START_OFFSET) return;
        long tickNow = level.getGameTime();
        if (tickNow == lastProjectionTick) return;
        lastProjectionTick = tickNow;

        double halfExtent = squareOffsetCenter + 0.5;
        Vec3 rightSpan = rightDir.scale(halfExtent);
        Vec3 upSpan = upDir.scale(halfExtent);

        Vec3 nearCenter = startAnchor.add(initialLookDir.scale(PRISM_START_OFFSET));
        double sampledDepth = currentScanDepth();
        smoothedDepth = Mth.lerp(0.35, smoothedDepth, sampledDepth);
        double depth = Mth.clamp(smoothedDepth, 0.0, Math.max(0.0, maxDistance - PRISM_START_OFFSET));
        int currentLayer = scanStep;
        if (lastProjectionLayer == currentLayer) {
            double delta = Math.abs(depth - lastProjectionDepth);
            if (delta < 0.1 && tickNow - lastProjectionSendTick <= 2) {
                return;
            }
        }
        double farDistance = Math.max(PRISM_START_OFFSET, Math.min(maxDistance, PRISM_START_OFFSET + depth));
        Vec3 farCenter = startAnchor.add(initialLookDir.scale(farDistance));

        Vec3[] nearCorners = new Vec3[]{
            nearCenter.add(rightSpan).add(upSpan),
            nearCenter.add(rightSpan).subtract(upSpan),
            nearCenter.subtract(rightSpan).subtract(upSpan),
            nearCenter.subtract(rightSpan).add(upSpan)
        };

        Vec3[] farCorners = new Vec3[]{
            farCenter.add(rightSpan).add(upSpan),
            farCenter.add(rightSpan).subtract(upSpan),
            farCenter.subtract(rightSpan).subtract(upSpan),
            farCenter.subtract(rightSpan).add(upSpan)
        };

        dispatchPrismRibbons(owner, task, nearCorners, farCorners, nearCenter, farCenter);
        lastProjectionDepth = depth;
        lastProjectionLayer = currentLayer;
        lastProjectionSendTick = tickNow;
    }

    private void dispatchPrismRibbons(ServerPlayer owner, DivinationSearchTask task, Vec3[] nearCorners, Vec3[] farCorners, Vec3 nearCenter, Vec3 farCenter) {
        float divination = BeyonderUtil.getDivination(owner);
        float max = Math.max(1.0f, DivinationConfig.MAX_DIVINATION_LEVEL);
        float skillFactor = Mth.clamp(divination / max, 0.0f, 1.0f);
        float baseAlpha = Mth.clamp(0.35f + skillFactor * 0.35f, 0.2f, 0.8f);
        float thickness = 0.55f;
        int ttl = 5;

        sendPolyline(owner, task, 0, loopCorners(nearCorners), ttl, baseAlpha, skillFactor, thickness);
        sendPolyline(owner, task, 1, loopCorners(farCorners), ttl, baseAlpha, skillFactor, thickness);
        for (int i = 0; i < 4; i++) {
            sendPolyline(owner, task, 2 + i, java.util.Arrays.asList(nearCorners[i], farCorners[i]), ttl, baseAlpha, skillFactor, thickness * 0.85f);
        }

        Vec3 midCenter = nearCenter.add(farCenter).scale(0.5);
        Vec3[] midCorners = new Vec3[]{
                midCenter.add(nearCorners[0].subtract(nearCenter)),
                midCenter.add(nearCorners[1].subtract(nearCenter)),
                midCenter.add(nearCorners[2].subtract(nearCenter)),
                midCenter.add(nearCorners[3].subtract(nearCenter))
        };
        sendPolyline(owner, task, 6, loopCorners(midCorners), ttl, baseAlpha * 0.8f, skillFactor, thickness * 0.75f);
    }

    private void sendPolyline(ServerPlayer owner, DivinationSearchTask task, int offset, java.util.List<Vec3> points, int ttl, float alpha, float skillFactor, float thickness) {
        if (points.size() < 2) return;
        UUID id = derivePrismId(task.taskId, offset);
        double normalizedSkill = Mth.clamp(skillFactor, 0.0f, 1.0f);
        double baseRandomness = DivinationConfig.getRandomnessMagnitude(normalizedSkill);
        double baseSway = DivinationConfig.getSwayMagnitude(normalizedSkill);
        double randomnessScale = Math.min(0.02, Math.max(0.0, baseRandomness * 0.05));
        double noiseMagnitude = Math.min(0.015, Math.max(0.0, baseSway * 0.03));
        long noiseSeed = id.getLeastSignificantBits() ^ task.taskId.getMostSignificantBits();
        DivinationPathUpdateS2C packet = new DivinationPathUpdateS2C(id, task.taskId, PRISM_EDGE_COLOR, points, ttl, alpha, skillFactor, true, thickness, noiseMagnitude, noiseSeed, randomnessScale);
        LOTMNetworkHandler.sendToPlayer(packet, owner);
    }

    private java.util.List<Vec3> loopCorners(Vec3[] corners) {
        java.util.ArrayList<Vec3> pts = new java.util.ArrayList<>(corners.length + 1);
        for (Vec3 corner : corners) {
            pts.add(corner);
        }
        pts.add(corners[0]);
        return pts;
    }

    private UUID derivePrismId(UUID base, int offset) {
        long salt = 0x9E3779B97F4A7C15L * (long) (offset + 1);
        long msb = base.getMostSignificantBits() ^ 0xC53DFE2D71A4E5B1L;
        long lsb = base.getLeastSignificantBits() ^ salt;
        return new UUID(msb, lsb);
    }

    private void advanceIndices() {
        verticalIndex++;
        if (verticalIndex >= squareSide) {
            verticalIndex = 0;
            lateralIndex++;
            if (lateralIndex >= squareSide) {
                lateralIndex = 0;
                scanStep++;
            }
        }
    }

            private int computeLayerLimit(ServerLevel level, ServerPlayer owner) {
                if (maxStepCount <= 0) {
                    return 1;
                }
                if (searchStartTick == Long.MIN_VALUE) {
                    searchStartTick = level.getGameTime();
                }

                float divination = BeyonderUtil.getDivination(owner);
                float max = Math.max(1.0f, DivinationConfig.MAX_DIVINATION_LEVEL);
                float normalized = Mth.clamp(divination / max, 0.0f, 1.0f);

                if (normalized >= 0.999f || DivinationConfig.BLOCK_PRISM_MAX_LAYERS_PER_SECOND <= 0.0) {
                    return maxStepCount;
                }

                double minRate = Math.max(1.0, DivinationConfig.BLOCK_PRISM_MIN_LAYERS_PER_SECOND);
                double maxRate = Math.max(minRate, DivinationConfig.BLOCK_PRISM_MAX_LAYERS_PER_SECOND);
                double rate = Mth.lerp(normalized, minRate, maxRate);

                long elapsedTicks = Math.max(0L, level.getGameTime() - searchStartTick);
                double elapsedSeconds = elapsedTicks / 20.0;
                double allowedLayers = elapsedSeconds * rate;
                int cap = (int) Math.floor(allowedLayers) + 1;
                return Mth.clamp(cap, 1, maxStepCount);
            }

            private double currentScanDepth() {
                if (maxStepCount <= 0) {
                    return 0.0;
                }
                double processed = scanStep;
                if (squareArea > 0) {
                    double perLayer = squareArea;
                    double samplesDone = lateralIndex * squareSide + verticalIndex;
                    processed += Mth.clamp(samplesDone / Math.max(1.0, perLayer), 0.0, 1.0);
                }
                double maxDepth = maxDistance - PRISM_START_OFFSET;
                return Mth.clamp(processed, 0.0, Math.max(0.0, maxDepth));
            }
}
