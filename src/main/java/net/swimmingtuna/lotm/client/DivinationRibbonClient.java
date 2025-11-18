package net.swimmingtuna.lotm.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.item.divination.DivinationConfig;
import net.swimmingtuna.lotm.networking.packet.DivinationPathUpdateS2C;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Simple client-side holder for divination ribbon data. The overlay renderer
 * can pull from this and call tick() each frame/tick to decrement TTLs.
 */
public class DivinationRibbonClient {

    public static final Map<UUID, Ribbon> RIBBONS = new HashMap<>();
    private static final Map<UUID, DivinationPathUpdateS2C.OwnerTelemetry> OWNER_TELEMETRY = new HashMap<>();
    private static long lastSummaryLogMs = 0L;
    private static final double TICK_SECONDS = 1.0 / 20.0;

    public static class Ribbon {
        public final UUID ribbonId;
        public final UUID taskId;
        public final int color;
    public final List<Vec3> polyline;
    public final List<Vec3> controlPoints;
    public final List<Vec3> targetControlPoints;
    private static final Vec3[] DETOUR_OFFSETS = createDetourOffsets();
    public int ttl;
    private float baseAlpha;
    private float skillFactor;
    private final boolean decoy;
    private float targetThickness;
    private double noiseMagnitude;
    private double randomnessScale;
    private float thickness;
    private float phase;
    private float alpha;
    private final Vec3 offsetAxisA;
    private final Vec3 offsetAxisB;
    private final List<SwayPoint> swayPoints;
    private final Random swayRandom;

        public Ribbon(UUID ribbonId, UUID taskId, int color, List<Vec3> polyline, int ttl, float baseAlpha, float skillFactor, boolean decoy, float thickness, double noiseMagnitude, long noiseSeed, double randomnessScale, float phaseSeed) {
            this.ribbonId = ribbonId;
            this.taskId = taskId;
            this.color = color;
            this.ttl = ttl;
            this.baseAlpha = Mth.clamp(baseAlpha, 0.05f, 1.0f);
            this.skillFactor = Mth.clamp(skillFactor, 0.0f, 1.0f);
            this.decoy = decoy;
            this.targetThickness = Math.max(0.2f, thickness);
            this.noiseMagnitude = Math.max(0.0, noiseMagnitude);
            this.randomnessScale = Math.max(0.0, randomnessScale);
            List<Vec3> sanitized = sanitizePolyline(polyline);
            List<Vec3> adjusted = adjustPolylineForObstacles(sanitized);
            this.controlPoints = new ArrayList<>(adjusted);
            this.polyline = new ArrayList<>(adjusted);
            this.targetControlPoints = new ArrayList<>(adjusted);
            this.phase = phaseSeed;
            this.alpha = this.baseAlpha;
            this.thickness = Math.max(0.05f, this.targetThickness);

            Random random = new Random(ribbonId.getMostSignificantBits() ^ ribbonId.getLeastSignificantBits());
            Vec3 axisA = randomUnit(random);
            Vec3 axisB = randomUnit(random);
            if (axisB.cross(axisA).lengthSqr() < 1.0e-3) {
                axisB = randomUnit(random);
            }
            this.offsetAxisA = axisA.normalize();
            Vec3 orthogonal = axisB.cross(this.offsetAxisA);
            if (orthogonal.lengthSqr() < 1.0e-4) {
                orthogonal = this.offsetAxisA.cross(new Vec3(1.0, 0.0, 0.0));
            }
            if (orthogonal.lengthSqr() < 1.0e-4) {
                orthogonal = this.offsetAxisA.cross(new Vec3(0.0, 0.0, 1.0));
            }
            if (orthogonal.lengthSqr() < 1.0e-4) {
                orthogonal = new Vec3(0.0, 1.0, 0.0);
            }
            this.offsetAxisB = orthogonal.normalize();
            long baseSeed = ribbonId.getMostSignificantBits() ^ ribbonId.getLeastSignificantBits();
            long swaySeed = noiseSeed != 0L ? noiseSeed ^ baseSeed : baseSeed;
            this.swayRandom = new Random(swaySeed);
            this.swayPoints = new ArrayList<>(this.controlPoints.size());
            initializeSway();
        }

        public float getAlpha() {
            return alpha;
        }

        public float getPhase() {
            return phase;
        }

        public Vec3 getOffsetAxisA() {
            return offsetAxisA;
        }

        public Vec3 getOffsetAxisB() {
            return offsetAxisB;
        }

        public float getJitterScale() {
            float thicknessBonus = Math.max(0.0f, getThickness() - 1.0f) * 0.1f;
            return (float) (0.18 + randomnessScale * 0.4 + thicknessBonus);
        }

        public boolean isDecoy() {
            return decoy;
        }

        public float getThickness() {
            return Math.max(0.05f, thickness);
        }

        public float getSkillFactor() {
            return Mth.clamp(skillFactor, 0.0f, 1.0f);
        }

        public double getRandomnessScale() {
            return randomnessScale;
        }

        public double getNoiseMagnitude() {
            return noiseMagnitude;
        }

        public Vec3 sampleNoise(double progress, double variation) {
            return Vec3.ZERO;
        }

        private void advancePulse() {
            float randomness = (float) Mth.clamp(randomnessScale, 0.0, 4.0);
            float phaseSpeed = 0.07f + randomness * 0.06f;
            float phaseVariance = 0.55f + (1.0f - skillFactor) * 0.65f;
            phase += phaseSpeed * phaseVariance;
            alpha = Mth.clamp(Mth.lerp(0.18f, alpha, baseAlpha), 0.04f, 1.0f);
            thickness = Mth.clamp(Mth.lerp(0.22f, thickness, targetThickness), 0.05f, 6.0f);
        }

        private void initializeSway() {
            double randomnessRange = Math.max(0.0, randomnessScale);
            double swayMagnitude = Math.max(0.05, DivinationConfig.getSwayMagnitude(skillFactor));
            double speed = swaySpeedFromMagnitude(swayMagnitude);
            swayPoints.clear();
            if (targetControlPoints.size() != controlPoints.size()) {
                targetControlPoints.clear();
                targetControlPoints.addAll(controlPoints);
            }
            for (int i = 0; i < controlPoints.size(); i++) {
                Vec3 base = controlPoints.get(i);
                SwayPoint point = new SwayPoint();
                point.currentOffset = Vec3.ZERO;
                point.startOffset = Vec3.ZERO;
                point.targetOffset = scaledRandomOffset(randomnessRange, i);
                point.durationSeconds = nextPhaseDuration(speed);
                point.elapsedSeconds = swayRandom.nextDouble() * point.durationSeconds;
                swayPoints.add(point);
                Vec3 animated = applyOffset(base, point);
                polyline.set(i, animated);
            }
        }

        private void updateBasePositions() {
            if (controlPoints.isEmpty() || targetControlPoints.isEmpty()) {
                return;
            }
            double normalizedSkill = Mth.clamp(skillFactor, 0.0f, 1.0f);
            double baseSpeed = 4.0 + 14.0 * normalizedSkill;
            double maxStep = baseSpeed * TICK_SECONDS;
            for (int i = 0; i < controlPoints.size(); i++) {
                Vec3 current = controlPoints.get(i);
                Vec3 target = targetControlPoints.get(i);
                Vec3 updated = moveTowards(current, target, maxStep);
                controlPoints.set(i, updated);
            }
        }

        private Vec3 moveTowards(Vec3 current, Vec3 target, double maxStep) {
            Vec3 delta = target.subtract(current);
            double distance = delta.length();
            if (distance <= 1.0e-4 || distance <= maxStep) {
                return target;
            }
            Vec3 step = delta.scale(maxStep / distance);
            return current.add(step);
        }

        public void updateFromServer(List<Vec3> newPolyline, int ttl, float baseAlpha, float skillFactor, float thickness, double noiseMagnitude, double randomnessScale) {
            this.ttl = Math.max(this.ttl, ttl);
            this.baseAlpha = Mth.clamp(baseAlpha, 0.05f, 1.0f);
            this.skillFactor = Mth.clamp(skillFactor, 0.0f, 1.0f);
            this.targetThickness = Math.max(0.2f, thickness);
            this.noiseMagnitude = Math.max(0.0, noiseMagnitude);
            this.randomnessScale = Math.max(0.0, randomnessScale);

            if (newPolyline == null || newPolyline.isEmpty()) {
                return;
            }

            List<Vec3> sanitized = sanitizePolyline(newPolyline);
            List<Vec3> adjusted = adjustPolylineForObstacles(sanitized);

            if (adjusted.size() != controlPoints.size()) {
                rebuildWithPolyline(adjusted);
                return;
            }

            for (int i = 0; i < adjusted.size(); i++) {
                targetControlPoints.set(i, adjusted.get(i));
            }
        }

        private void rebuildWithPolyline(List<Vec3> newPolyline) {
            List<Vec3> sanitized = sanitizePolyline(newPolyline);
            controlPoints.clear();
            controlPoints.addAll(sanitized);
            targetControlPoints.clear();
            targetControlPoints.addAll(sanitized);
            polyline.clear();
            polyline.addAll(sanitized);
            initializeSway();
        }

        private List<Vec3> sanitizePolyline(List<Vec3> points) {
            if (points == null || points.isEmpty()) {
                ArrayList<Vec3> fallback = new ArrayList<>(2);
                fallback.add(Vec3.ZERO);
                fallback.add(Vec3.ZERO);
                return fallback;
            }
            ArrayList<Vec3> sanitized = new ArrayList<>(points.size());
            for (Vec3 point : points) {
                if (point == null) {
                    continue;
                }
                if (!Double.isFinite(point.x) || !Double.isFinite(point.y) || !Double.isFinite(point.z)) {
                    continue;
                }
                sanitized.add(point);
            }
            if (sanitized.isEmpty()) {
                sanitized.add(Vec3.ZERO);
            }
            if (sanitized.size() == 1) {
                sanitized.add(sanitized.get(0));
            }
            return sanitized;
        }

        private List<Vec3> adjustPolylineForObstacles(List<Vec3> basePoints) {
            if (basePoints.size() < 2) {
                return new ArrayList<>(basePoints);
            }
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft == null) {
                return new ArrayList<>(basePoints);
            }
            Level level = minecraft.level;
            if (level == null) {
                return new ArrayList<>(basePoints);
            }
            Entity ignore = minecraft.cameraEntity;
            ArrayList<Vec3> adjusted = new ArrayList<>(basePoints.size() + 4);
            Vec3 current = basePoints.get(0);
            adjusted.add(current);
            for (int i = 1; i < basePoints.size(); i++) {
                Vec3 target = basePoints.get(i);
                List<Vec3> segment = resolveSegment(level, current, target, ignore);
                for (Vec3 point : segment) {
                    if (adjusted.isEmpty() || !almostSame(adjusted.get(adjusted.size() - 1), point)) {
                        adjusted.add(point);
                    }
                }
                current = adjusted.get(adjusted.size() - 1);
            }
            if (adjusted.size() < 2) {
                adjusted.add(basePoints.get(basePoints.size() - 1));
            }
            return adjusted;
        }

        private List<Vec3> resolveSegment(Level level, Vec3 from, Vec3 target, Entity ignore) {
            if (isSegmentClear(level, from, target, ignore)) {
                return Collections.singletonList(target);
            }
            List<Vec3> candidates = collectDetourCandidates(level, from, target);
            for (Vec3 candidate : candidates) {
                if (!isPointNavigable(level, candidate)) {
                    continue;
                }
                if (isSegmentClear(level, from, candidate, ignore) && isSegmentClear(level, candidate, target, ignore)) {
                    logDetour("candidate", from, target, candidate);
                    return Arrays.asList(candidate, target);
                }
            }
            Vec3 apex = buildTerrainApex(level, from, target);
            if (apex != null && isPointNavigable(level, apex) &&
                isSegmentClear(level, from, apex, ignore) && isSegmentClear(level, apex, target, ignore)) {
                logDetour("apex", from, target, apex);
                return Arrays.asList(apex, target);
            }
            return Collections.singletonList(target);
        }

        private List<Vec3> collectDetourCandidates(Level level, Vec3 from, Vec3 target) {
            ArrayList<Vec3> candidates = new ArrayList<>();
            Vec3 midpoint = from.add(target).scale(0.5);
            Vec3 direction = target.subtract(from);
            Vec3 horizontal = new Vec3(direction.x, 0.0, direction.z);
            Vec3 forward = horizontal.lengthSqr() < 1.0e-4 ? new Vec3(0.0, 0.0, 1.0) : horizontal.normalize();
            Vec3 right = forward.cross(new Vec3(0.0, 1.0, 0.0));
            if (right.lengthSqr() < 1.0e-4) {
                right = new Vec3(1.0, 0.0, 0.0);
            } else {
                right = right.normalize();
            }
            double distance = Math.max(1.0, direction.length());
            double along = Math.min(6.0, distance * 0.5);
            double[] heights = new double[]{4.0, 8.0, 12.0, 16.0, 22.0};
            double[] lateral = new double[]{0.0, 3.0, -3.0, 6.0, -6.0};
            double baseHeight = Math.max(from.y, target.y);
            for (double h : heights) {
                candidates.add(ensureAboveTerrain(level, new Vec3(midpoint.x, baseHeight + h, midpoint.z), 2.5));
                for (double lat : lateral) {
                    Vec3 side = right.scale(lat);
                    candidates.add(ensureAboveTerrain(level, new Vec3(midpoint.x + side.x, baseHeight + h, midpoint.z + side.z), 2.5));
                }
            }
            for (double h : heights) {
                Vec3 near = ensureAboveTerrain(level, from.add(forward.scale(along)).add(0.0, h, 0.0), 2.0);
                Vec3 far = ensureAboveTerrain(level, target.subtract(forward.scale(along)).add(0.0, h, 0.0), 2.0);
                candidates.add(near);
                candidates.add(far);
            }
            double[] forwardSteps = new double[]{distance * 0.25, distance * 0.5, distance * 0.75};
            for (double forwardStep : forwardSteps) {
                Vec3 base = from.add(forward.scale(Math.min(forwardStep, distance - 1.0)));
                candidates.add(ensureAboveTerrain(level, base.add(0.0, 6.0, 0.0), 3.0));
                candidates.add(ensureAboveTerrain(level, base.add(right.scale(4.0)).add(0.0, 6.0, 0.0), 3.0));
                candidates.add(ensureAboveTerrain(level, base.add(right.scale(-4.0)).add(0.0, 6.0, 0.0), 3.0));
            }
            for (Vec3 offset : DETOUR_OFFSETS) {
                candidates.add(ensureAboveTerrain(level, target.add(offset), 1.5));
                candidates.add(ensureAboveTerrain(level, target.add(offset.scale(1.6)), 1.5));
            }
            return candidates;
        }

        private boolean almostSame(Vec3 a, Vec3 b) {
            return a.distanceToSqr(b) <= 1.0e-4;
        }

        private boolean isPointNavigable(Level level, Vec3 candidate) {
            BlockPos pos = BlockPos.containing(candidate);
            if (!level.isLoaded(pos)) {
                return false;
            }
            BlockState state = level.getBlockState(pos);
            if (!state.getCollisionShape(level, pos).isEmpty()) {
                return false;
            }
            BlockPos above = pos.above();
            if (!level.isLoaded(above)) {
                return false;
            }
            BlockState aboveState = level.getBlockState(above);
            return aboveState.getCollisionShape(level, above).isEmpty();
        }

        private boolean isSegmentClear(Level level, Vec3 from, Vec3 to, Entity ignore) {
            if (from.distanceToSqr(to) <= 1.0e-4) {
                return true;
            }
            ClipContext context = new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, ignore);
            HitResult result = level.clip(context);
            if (result instanceof BlockHitResult) {
                return false;
            }
            if (hasEntityCollision(level, from, to, ignore)) {
                return false;
            }
            double distance = from.distanceTo(to);
            int samples = Mth.clamp((int) Math.round(distance * 1.5), 3, 32);
            for (int i = 1; i < samples; i++) {
                double t = i / (double) samples;
                Vec3 sample = new Vec3(
                        Mth.lerp(t, from.x, to.x),
                        Mth.lerp(t, from.y, to.y),
                        Mth.lerp(t, from.z, to.z)
                );
                if (!isPointNavigable(level, sample)) {
                    return false;
                }
            }
            return true;
        }

        private boolean hasEntityCollision(Level level, Vec3 from, Vec3 to, Entity ignore) {
            AABB box = new AABB(from, to).inflate(0.2);
            return !level.getEntities(ignore, box, entity -> entity.isPickable() && entity.isAlive()).isEmpty();
        }

        private static Vec3[] createDetourOffsets() {
            return new Vec3[]{
                    new Vec3(0.0, 1.2, 0.0),
                    new Vec3(0.0, -1.2, 0.0),
                    new Vec3(0.9, 0.0, 0.0),
                    new Vec3(-0.9, 0.0, 0.0),
                    new Vec3(0.0, 0.0, 0.9),
                    new Vec3(0.0, 0.0, -0.9),
                    new Vec3(0.9, 0.0, 0.9),
                    new Vec3(-0.9, 0.0, 0.9),
                    new Vec3(0.9, 0.0, -0.9),
                    new Vec3(-0.9, 0.0, -0.9),
                    new Vec3(0.9, 0.9, 0.0),
                    new Vec3(-0.9, 0.9, 0.0),
                    new Vec3(0.0, 0.9, 0.9),
                    new Vec3(0.0, 0.9, -0.9)
            };
        }

        private Vec3 ensureAboveTerrain(Level level, Vec3 point, double padding) {
            if (level == null) {
                return point;
            }
            int terrain = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(point.x), Mth.floor(point.z));
            double desiredY = Math.max(point.y, terrain + padding);
            double clamped = Mth.clamp(desiredY, level.getMinBuildHeight() + 1, level.getMaxBuildHeight() - 1);
            return new Vec3(point.x, clamped, point.z);
        }

        private Vec3 buildTerrainApex(Level level, Vec3 from, Vec3 target) {
            if (level == null) {
                return null;
            }
            double highest = sampleHighestTerrain(level, from, target);
            double targetY = highest + 4.0;
            double currentMax = Math.max(from.y, target.y);
            if (targetY <= currentMax + 1.0) {
                return null;
            }
            Vec3 midpoint = from.add(target).scale(0.5);
            double clamped = Mth.clamp(targetY, level.getMinBuildHeight() + 4, level.getMaxBuildHeight() - 2);
            return new Vec3(midpoint.x, clamped, midpoint.z);
        }

        private double sampleHighestTerrain(Level level, Vec3 from, Vec3 target) {
            if (level == null) {
                return Math.max(from.y, target.y);
            }
            double distance = from.distanceTo(target);
            int samples = Mth.clamp((int) Math.ceil(distance), 8, 64);
            double maxHeight = Math.max(from.y, target.y);
            for (int i = 0; i <= samples; i++) {
                double t = i / (double) samples;
                double x = Mth.lerp(t, from.x, target.x);
                double z = Mth.lerp(t, from.z, target.z);
                int terrain = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
                maxHeight = Math.max(maxHeight, terrain);
            }
            return maxHeight;
        }

        private void logDetour(String reason, Vec3 from, Vec3 target, Vec3 via) {
            if (!LOTM.LOGGER.isDebugEnabled()) {
                return;
            }
            LOTM.LOGGER.debug("[Ribbon][Obstacle] {} detour inserted via {} between {} -> {}", reason, formatVec3(via), formatVec3(from), formatVec3(target));
        }

        private void updateSway() {
            if (controlPoints.isEmpty()) {
                return;
            }
            double randomnessRange = Math.max(0.0, randomnessScale);
            double swayMagnitude = Math.max(0.05, DivinationConfig.getSwayMagnitude(skillFactor));
            double speed = swaySpeedFromMagnitude(swayMagnitude);
            for (int i = 0; i < swayPoints.size(); i++) {
                SwayPoint point = swayPoints.get(i);
                if (point.durationSeconds <= 1.0e-4) {
                    point.durationSeconds = nextPhaseDuration(speed);
                }
                point.elapsedSeconds = Math.min(point.elapsedSeconds + TICK_SECONDS, point.durationSeconds);
                double t = point.durationSeconds <= 1.0e-4 ? 1.0 : Mth.clamp(point.elapsedSeconds / point.durationSeconds, 0.0, 1.0);
                double eased = t * t * (3.0 - 2.0 * t);
                Vec3 interpolated = lerp(point.startOffset, point.targetOffset, eased);
                point.currentOffset = interpolated;
                Vec3 base = controlPoints.get(i);
                polyline.set(i, base.add(interpolated));
                if (point.elapsedSeconds + 1.0e-4 >= point.durationSeconds) {
                    point.startOffset = point.targetOffset;
                    point.targetOffset = scaledRandomOffset(randomnessRange, i);
                    point.durationSeconds = nextPhaseDuration(speed);
                    point.elapsedSeconds = 0.0;
                }
            }
        }

        private double swaySpeedFromMagnitude(double swayMagnitude) {
            return 0.35 + swayMagnitude * 0.55;
        }

        private double nextPhaseDuration(double speed) {
            double jitter = 0.6 + swayRandom.nextDouble() * 0.9;
            double duration = jitter / Math.max(0.1, speed);
            return Mth.clamp(duration, 0.18, 2.6);
        }

        private Vec3 scaledRandomOffset(double radius, int index) {
            if (radius <= 1.0e-4) {
                return Vec3.ZERO;
            }
            double normalizedIndex = controlPoints.size() <= 1 ? 0.0 : (double) index / (double) (controlPoints.size() - 1);
            double horizontalRadius = radius * (0.6 + 0.4 * swayRandom.nextDouble());
            double verticalRadius = radius * 0.4;
            double angle = swayRandom.nextDouble() * Math.PI * 2.0;
            double magnitude = horizontalRadius * (0.4 + 0.6 * swayRandom.nextDouble());
            double x = Math.cos(angle) * magnitude;
            double z = Math.sin(angle) * magnitude;
            double y = (swayRandom.nextDouble() * 2.0 - 1.0) * verticalRadius * (0.4 + normalizedIndex * 0.6);
            return new Vec3(x, y, z);
        }

        private Vec3 applyOffset(Vec3 base, SwayPoint point) {
            return base.add(point.currentOffset == null ? Vec3.ZERO : point.currentOffset);
        }

        private Vec3 lerp(Vec3 start, Vec3 end, double t) {
            double clamped = Mth.clamp(t, 0.0, 1.0);
            double x = Mth.lerp(clamped, start.x, end.x);
            double y = Mth.lerp(clamped, start.y, end.y);
            double z = Mth.lerp(clamped, start.z, end.z);
            return new Vec3(x, y, z);
        }

        private static final class SwayPoint {
            Vec3 startOffset = Vec3.ZERO;
            Vec3 targetOffset = Vec3.ZERO;
            Vec3 currentOffset = Vec3.ZERO;
            double durationSeconds = 0.6;
            double elapsedSeconds = 0.0;
        }
    }

    private static Vec3 randomUnit(Random random) {
        for (int attempt = 0; attempt < 6; attempt++) {
            double x = random.nextDouble() * 2.0 - 1.0;
            double y = random.nextDouble() * 2.0 - 1.0;
            double z = random.nextDouble() * 2.0 - 1.0;
            Vec3 candidate = new Vec3(x, y, z);
            if (candidate.lengthSqr() > 1.0e-4) {
                return candidate.normalize();
            }
        }
        return new Vec3(0.0, 1.0, 0.0);
    }

    private static String formatVec3(Vec3 vec) {
        if (vec == null) {
            return "null";
        }
        return String.format(Locale.ROOT, "(%.2f, %.2f, %.2f)", vec.x, vec.y, vec.z);
    }

    public static synchronized void addRibbon(UUID ribbonId, UUID taskId, int color, List<Vec3> polyline, int ttl, float baseAlpha, float skillFactor, boolean decoy, float thickness, double noiseMagnitude, long noiseSeed, double randomnessScale) {
        Ribbon previous = RIBBONS.get(ribbonId);
        if (previous != null) {
            previous.updateFromServer(polyline, ttl, baseAlpha, skillFactor, thickness, noiseMagnitude, randomnessScale);
            if (DivinationConfig.DIVINATION_RIBBON_LOGGING) {
                LOTM.LOGGER.info("[DivinationRibbonClient] updateRibbon id={} task={} points={} ttl={} color={} decoy={} thickness={} skillFactor={} randomness={}",
                        ribbonId, taskId, polyline == null ? 0 : polyline.size(), ttl, String.format("0x%06X", color & 0xFFFFFF), decoy, thickness, skillFactor, randomnessScale);
                logSummaryLocked("update");
            }
            return;
        }

        float phase = ThreadLocalRandom.current().nextFloat() * (float) (Math.PI * 2.0);
        Ribbon ribbon = new Ribbon(ribbonId, taskId, color, polyline, ttl, baseAlpha, skillFactor, decoy, thickness, noiseMagnitude, noiseSeed, randomnessScale, phase);
        RIBBONS.put(ribbonId, ribbon);
        if (DivinationConfig.DIVINATION_RIBBON_LOGGING) {
            LOTM.LOGGER.info("[DivinationRibbonClient] addRibbon id={} task={} points={} ttl={} color={} decoy={} thickness={} skillFactor={} randomness={}",
                    ribbonId, taskId, polyline == null ? 0 : polyline.size(), ttl, String.format("0x%06X", color & 0xFFFFFF), decoy, thickness, skillFactor, randomnessScale);
            logSummaryLocked("add");
        }
    }

    public static synchronized void removeRibbon(UUID ribbonId) {
        Ribbon removed = RIBBONS.remove(ribbonId);
        if (removed != null) {
            OWNER_TELEMETRY.remove(removed.taskId);
        }
        if (DivinationConfig.DIVINATION_RIBBON_LOGGING) {
            LOTM.LOGGER.info("[DivinationRibbonClient] removeRibbon id={} existed={} remaining={} reason=explicit", ribbonId, removed != null, RIBBONS.size());
            logSummaryLocked("remove");
        }
    }

    public static synchronized void clearTask(UUID taskId) {
        if (taskId == null) {
            return;
        }
        int removed = 0;
        Iterator<Map.Entry<UUID, Ribbon>> iterator = RIBBONS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Ribbon> entry = iterator.next();
            Ribbon ribbon = entry.getValue();
            if (ribbon != null && taskId.equals(ribbon.taskId)) {
                iterator.remove();
                removed++;
            }
        }
        OWNER_TELEMETRY.remove(taskId);
        if (DivinationConfig.DIVINATION_RIBBON_LOGGING) {
            LOTM.LOGGER.info("[DivinationRibbonClient] clearTask task={} removed={} remaining={}", taskId, removed, RIBBONS.size());
            logSummaryLocked("clearTask");
        }
    }

    public static synchronized Map<UUID, Ribbon> getRibbons() {
        return Collections.unmodifiableMap(new HashMap<>(RIBBONS));
    }

    /** Decrement TTLs and remove expired ribbons. Call from client tick/overlay. */
    public static synchronized void tick() {
        Iterator<Map.Entry<UUID, Ribbon>> it = RIBBONS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Ribbon> e = it.next();
            Ribbon r = e.getValue();
            r.advancePulse();
            r.updateBasePositions();
            r.updateSway();
            r.ttl--;
            if (r.ttl <= 0) {
                it.remove();
                OWNER_TELEMETRY.remove(r.taskId);
                if (DivinationConfig.DIVINATION_RIBBON_LOGGING) {
                    LOTM.LOGGER.info("[DivinationRibbonClient] ribbonExpired id={} task={}", r.ribbonId, r.taskId);
                }
            }
        }
        long now = System.currentTimeMillis();
        if (now - lastSummaryLogMs >= 2000L) {
            lastSummaryLogMs = now;
            if (DivinationConfig.DIVINATION_RIBBON_LOGGING) {
                logSummaryLocked("tick");
            }
        }
    }

    private static void logSummaryLocked(String reason) {
        if (!DivinationConfig.DIVINATION_RIBBON_LOGGING) {
            return;
        }
        if (RIBBONS.isEmpty()) {
            LOTM.LOGGER.info("[DivinationRibbonClient] summary reason={} ribbons=0", reason);
            return;
        }
        Ribbon sample = RIBBONS.values().iterator().next();
        Vec3 start = sample.polyline.isEmpty() ? Vec3.ZERO : sample.polyline.get(0);
        Vec3 end = sample.polyline.isEmpty() ? Vec3.ZERO : sample.polyline.get(sample.polyline.size() - 1);
        LOTM.LOGGER.info(
                "[DivinationRibbonClient] summary reason={} ribbons={} sampleId={} task={} ttl={} pts={} start={} end={} alpha={} thickness={}",
                reason,
                RIBBONS.size(),
                sample.ribbonId,
                sample.taskId,
                sample.ttl,
                sample.polyline.size(),
                start,
                end,
                String.format(Locale.ROOT, "%.3f", sample.getAlpha()),
                String.format(Locale.ROOT, "%.3f", sample.getThickness())
        );
    }

    public static synchronized void handleOwnerTelemetry(UUID taskId, DivinationPathUpdateS2C.OwnerTelemetry telemetry) {
        if (telemetry == null || telemetry.isEmpty()) {
            return;
        }
        OWNER_TELEMETRY.put(taskId, telemetry);
        if (DivinationConfig.DIVINATION_RIBBON_LOGGING) {
            LOTM.LOGGER.info("[DivinationRibbonClient] telemetry task={} drain={} interference={} events={} samples={}", taskId, telemetry.getSpiritualitySpent(), String.format(Locale.ROOT, "%.3f", telemetry.getMaxInterferenceNoise()), telemetry.getInterferenceEvents(), telemetry.getSampleTicks());
        }
    }

    public static synchronized Optional<DivinationPathUpdateS2C.OwnerTelemetry> getOwnerTelemetry(UUID taskId) {
        return Optional.ofNullable(OWNER_TELEMETRY.get(taskId));
    }
}
