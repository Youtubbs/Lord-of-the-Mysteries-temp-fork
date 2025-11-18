package net.swimmingtuna.lotm.item.divination.task;

import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import net.minecraft.core.particles.DustParticleOptions;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.init.DamageTypeInit;
import net.swimmingtuna.lotm.item.divination.DivinationChannelMode;
import net.swimmingtuna.lotm.item.divination.DivinationQuery;
import net.swimmingtuna.lotm.item.divination.DivinationItemBase;
import net.swimmingtuna.lotm.item.divination.DivinationTargetType;
import net.swimmingtuna.lotm.item.divination.strategy.BlockSearchStrategy;
import net.swimmingtuna.lotm.item.divination.strategy.BiomeSearchStrategy;
import net.swimmingtuna.lotm.item.divination.strategy.EntitySearchStrategy;
import net.swimmingtuna.lotm.item.divination.strategy.PlayerSearchStrategy;
import net.swimmingtuna.lotm.item.divination.strategy.POISearchStrategy;
import net.swimmingtuna.lotm.item.divination.strategy.SearchStrategy;
import net.swimmingtuna.lotm.networking.LOTMNetworkHandler;
import net.swimmingtuna.lotm.networking.packet.DivinationPathUpdateS2C;
import net.swimmingtuna.lotm.networking.packet.DivinationResultS2C;
import net.swimmingtuna.lotm.networking.packet.DivinationRibbonCleanupS2C;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.ChatFormatting;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import net.swimmingtuna.lotm.item.divination.DivinationConfig;
import net.swimmingtuna.lotm.entity.testing.TestingPlayerRegistry;
import org.joml.Vector3f;
import net.swimmingtuna.lotm.util.SpiritVisionHelper;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.*;
import java.util.function.Supplier;

/**
 * Singleton manager for active divination tasks.
 */
public class DivinationTaskManager {

	private static final DivinationTaskManager INSTANCE = new DivinationTaskManager();
	/** Maximum divination level used for scaling noise and accuracy messages. */
	public static final int DIVINATION_MAX = net.swimmingtuna.lotm.item.divination.DivinationUtils.DIVINATION_MAX;
	private static final int GUIDANCE_RIBBON_COLOR = 0xFF2222;
	private static final int DEBUG_DIVINATION_COLOR = 0x5AD5FF;
	private static final double THREAD_ALPHA_FACTOR = 0.4;
	private static final double THREAD_SCALE_FACTOR = 0.9;
	private static final int LEAD_LIGHTNING_INTERVAL_TICKS = 10;
	private static final int OWNER_ACTIVITY_WINDOW_TICKS = 40;

	private static final class RibbonPayload {
		final UUID ribbonId;
		final UUID taskId;
		final int color;
		final List<Vec3> path;
		final int ttl;
		final float baseAlpha;
		final float skillFactor;
		final boolean decoy;
		final float thickness;
		final double noiseMagnitude;
		final long noiseSeed;
		final double randomnessScale;

		RibbonPayload(UUID ribbonId, UUID taskId, int color, List<Vec3> path, int ttl, float baseAlpha, float skillFactor, boolean decoy, float thickness, double noiseMagnitude, long noiseSeed, double randomnessScale) {
			this.ribbonId = ribbonId;
			this.taskId = taskId;
			this.color = color;
			this.path = path;
			this.ttl = ttl;
			this.baseAlpha = baseAlpha;
			this.skillFactor = skillFactor;
			this.decoy = decoy;
			this.thickness = thickness;
			this.noiseMagnitude = noiseMagnitude;
			this.noiseSeed = noiseSeed;
			this.randomnessScale = randomnessScale;
		}

		DivinationPathUpdateS2C toPacket(List<Vec3> points) {
			return new DivinationPathUpdateS2C(ribbonId, taskId, color, points, ttl, baseAlpha, skillFactor, decoy, thickness, noiseMagnitude, noiseSeed, randomnessScale);
		}
	}

	private enum ObserverBand {
		OWNER,
		HIGH_DIVINER,
		SPIRIT_VISION;

		boolean allowLod() {
			return this != OWNER;
		}
	}

	private static final class ObserverRibbonCache {
		int lastPointCount = -1;
		long lastTailHash = Long.MIN_VALUE;
		long lastSentTick = Long.MIN_VALUE;

		boolean hasChanged(List<Vec3> points) {
			long tailHash = computeTailHash(points);
			return lastPointCount != points.size() || lastTailHash != tailHash;
		}

		void record(List<Vec3> points, long tick) {
			lastPointCount = points.size();
			lastTailHash = computeTailHash(points);
			lastSentTick = tick;
		}
	}

	private static final class RibbonDeliveryState {
		final ObserverRibbonCache ownerCache = new ObserverRibbonCache();
		final Map<UUID, ObserverRibbonCache> observerCaches = new HashMap<>();

		ObserverRibbonCache getCache(UUID observerId) {
			return observerCaches.computeIfAbsent(observerId, id -> new ObserverRibbonCache());
		}
	}

	private static final class LineTestCache {
		long lastLineTestTick = Long.MIN_VALUE;
		boolean lastResult = false;
		long lineSessionExpiresTick = Long.MIN_VALUE;
		Vec3 lastObserverPos = null;
		Vec3 lastRibbonAnchor = null;
	}

	private static final class OwnerIdleAccumulator {
		int spiritualitySpent;
		double maxInterferenceNoise;
		int interferenceEvents;
		int sampleTicks;

		void recordSpirituality(int amount) {
			if (amount <= 0) return;
			spiritualitySpent += amount;
			sampleTicks++;
		}

		void recordInterference(double rawDiff, double interferenceNoise) {
			if (rawDiff <= 0.0) return;
			interferenceEvents++;
			double noise = Math.max(0.0, interferenceNoise);
			if (noise > maxInterferenceNoise) {
				maxInterferenceNoise = noise;
			}
			sampleTicks++;
		}

		boolean hasData() {
			return spiritualitySpent > 0 || interferenceEvents > 0 || maxInterferenceNoise > 0.0;
		}

		void reset() {
			spiritualitySpent = 0;
			maxInterferenceNoise = 0.0;
			interferenceEvents = 0;
			sampleTicks = 0;
		}

		DivinationPathUpdateS2C.OwnerTelemetry toTelemetry() {
			return new DivinationPathUpdateS2C.OwnerTelemetry(spiritualitySpent, maxInterferenceNoise, interferenceEvents, sampleTicks);
		}
	}

	private static final class OwnerIdleState {
		long lastOwnerRequestTick = Long.MIN_VALUE;
		long lastOwnerPacketTick = Long.MIN_VALUE;
		boolean idleModeActive = false;
		boolean forceFlush = false;
	}

	private static final class BubbleThreat {
		final ServerPlayer defender;
		final AntiDivinationBubbleManager.BubbleSnapshot snapshot;

		BubbleThreat(ServerPlayer defender, AntiDivinationBubbleManager.BubbleSnapshot snapshot) {
			this.defender = defender;
			this.snapshot = snapshot;
		}
	}

	private record PenetrationSample(double ratio, @Nullable Vec3 contact) {}

	private enum DefenseMedium {
		BUBBLE,
		DIRECT_PLAYER
	}

	private enum DefenseGate {
		TOTAL_FAILURE(1.0, true, true),
		PARTIAL_FAILURE(0.5, true, true),
		SUCCESS_BLOODY(0.5, false, false),
		SUCCESS_NOTICE(0.0, false, false),
		SUCCESS_REVEAL(0.0, false, false);

		final double damageFactor;
		final boolean cancelTask;
		final boolean notifyDefender;

		DefenseGate(double damageFactor, boolean cancelTask, boolean notifyDefender) {
			this.damageFactor = damageFactor;
			this.cancelTask = cancelTask;
			this.notifyDefender = notifyDefender;
		}
	}

	private record SequenceMitigation(double damageFactor, @Nullable MutableComponent flavorLine) {}

	private static final class RetaliationDoT {
		final UUID defenderId;
		final UUID attackerId;
		final float damagePerTick;
		final double corruptionPerTick;
		final int effectInterval;
		int ticksRemaining;
		long lastEffectPulseTick = Long.MIN_VALUE;

		RetaliationDoT(UUID defenderId, UUID attackerId, float damagePerTick, double corruptionPerTick, int ticksRemaining, int effectInterval) {
			this.defenderId = defenderId;
			this.attackerId = attackerId;
			this.damagePerTick = damagePerTick;
			this.corruptionPerTick = corruptionPerTick;
			this.ticksRemaining = ticksRemaining;
			this.effectInterval = effectInterval;
		}
	}

	private static final class DefenseMessageStamp {
		final UUID defenderId;
		final DefenseMedium medium;
		final DefenseGate gate;
		final long tick;

		DefenseMessageStamp(UUID defenderId, DefenseMedium medium, DefenseGate gate, long tick) {
			this.defenderId = defenderId;
			this.medium = medium;
			this.gate = gate;
			this.tick = tick;
		}
	}

	private static final class SequenceMessageStamp {
		final String key;
		final long tick;

		SequenceMessageStamp(String key, long tick) {
			this.key = key;
			this.tick = tick;
		}
	}

	private static final class BreachMessageStamp {
		final UUID defenderId;
		final BlockPos pos;
		final long tick;

		BreachMessageStamp(UUID defenderId, BlockPos pos, long tick) {
			this.defenderId = defenderId;
			this.pos = pos;
			this.tick = tick;
		}
	}

	private static final class LateEntryBubbleContext {
		final UUID defenderId;
		final Vec3 center;
		final double radius;
		final ResourceKey<Level> dimension;
		final long expiresTick;
		boolean wasInsideLastTick = false;
		long lastTriggerTick = Long.MIN_VALUE;

		LateEntryBubbleContext(UUID defenderId, Vec3 center, double radius, ResourceKey<Level> dimension, long expiresTick) {
			this.defenderId = defenderId;
			this.center = center;
			this.radius = radius;
			this.dimension = dimension;
			this.expiresTick = expiresTick;
		}
	}

	private record BubbleContactKey(UUID casterId, UUID defenderId) {}

	private static final class DebugDivinationState {
		long lastSentTick = Long.MIN_VALUE;
		Vec3 lastAnchor = null;
		ResourceKey<Level> dimension = Level.OVERWORLD;
	}

	private static final class CachedRibbonPath {
		List<Vec3> points = Collections.emptyList();
		int waypointCount = -1;
		BlockPos lastFoundPos = null;
		Vec3 lastAnchor = Vec3.ZERO;
		Vec3 lastLookDir = Vec3.ZERO;
		long pathSignature = Long.MIN_VALUE;
		long decoySignature = Long.MIN_VALUE;
		List<RibbonPayload> cachedDecoys = Collections.emptyList();

		void update(List<Vec3> newPoints, int waypointCount, @Nullable BlockPos foundPos, Vec3 anchor, Vec3 lookDir, long signature) {
			this.points = new ArrayList<>(newPoints);
			this.waypointCount = waypointCount;
			this.lastFoundPos = foundPos == null ? null : foundPos.immutable();
			this.lastAnchor = new Vec3(anchor.x, anchor.y, anchor.z);
			this.lastLookDir = new Vec3(lookDir.x, lookDir.y, lookDir.z);
			this.pathSignature = signature;
		}

		boolean matches(long signature, Vec3 anchor, Vec3 lookDir, int waypointCount, @Nullable BlockPos foundPos) {
			if (signature != this.pathSignature) return false;
			if (this.waypointCount != waypointCount) return false;
			if (!Objects.equals(this.lastFoundPos, foundPos)) return false;
			if (!areVectorsClose(this.lastAnchor, anchor, 1.0e-3)) return false;
			if (!directionClose(this.lastLookDir, lookDir)) return false;
			return !points.isEmpty();
		}

		List<Vec3> snapshot() {
			return points.isEmpty() ? Collections.emptyList() : new ArrayList<>(points);
		}

		List<RibbonPayload> getOrBuildDecoys(long signature, Supplier<List<RibbonPayload>> generator) {
			if (this.decoySignature != signature) {
				this.cachedDecoys = generator.get();
				this.decoySignature = signature;
			}
			return this.cachedDecoys;
		}
	}

	private static final class RibbonPathCacheResult {
		final List<Vec3> points;
		final boolean changed;
		final CachedRibbonPath cache;
		final long signature;

		RibbonPathCacheResult(List<Vec3> points, boolean changed, CachedRibbonPath cache, long signature) {
			this.points = points;
			this.changed = changed;
			this.cache = cache;
			this.signature = signature;
		}
	}

	private static final class RibbonBurstState {
		long lastComputedTick = Long.MIN_VALUE;
		long ownerBurstExpiresTick = Long.MIN_VALUE;
		final Map<UUID, Long> observerBurstExpirations = new HashMap<>();

		void prune(long gameTime) {
			if (ownerBurstExpiresTick < gameTime) {
				ownerBurstExpiresTick = Long.MIN_VALUE;
			}
			observerBurstExpirations.entrySet().removeIf(entry -> entry.getValue() < gameTime);
		}

		boolean hasActiveBurst(long gameTime) {
			if (ownerBurstExpiresTick >= gameTime) {
				return true;
			}
			for (long expiry : observerBurstExpirations.values()) {
				if (expiry >= gameTime) {
					return true;
				}
			}
			return false;
		}

		boolean hasActiveObserverBurst(long gameTime) {
			for (long expiry : observerBurstExpirations.values()) {
				if (expiry >= gameTime) {
					return true;
				}
			}
			return false;
		}

		boolean isObserverBurstActive(UUID observerId, long gameTime) {
			Long expiry = observerBurstExpirations.get(observerId);
			return expiry != null && expiry >= gameTime;
		}

		void activateOwner(long gameTime, long duration) {
			ownerBurstExpiresTick = Math.max(ownerBurstExpiresTick, gameTime + duration);
		}

		void activateObserver(UUID observerId, long gameTime, long duration) {
			if (observerId == null) return;
			long expiry = gameTime + duration;
			observerBurstExpirations.merge(observerId, expiry, Math::max);
		}
	}

	public static DivinationTaskManager instance() {
		return INSTANCE;
	}

	private static final int DEFENSE_MESSAGE_COOLDOWN_TICKS = 40;
	private static final int SEQUENCE_MESSAGE_COOLDOWN_TICKS = 80;
	private static final int BREACH_MESSAGE_COOLDOWN_TICKS = 120;
	private static final int LATE_ENTRY_RETALIATION_TTL_TICKS = 20 * 60;

	private List<RibbonPayload> generateDecoyRibbons(ServerLevel level, ServerPlayer player, DivinationSearchTask task, float ownerSkill, float ownerAlpha, double ownerNoiseMagnitude, List<Vec3> basePath, long pathSignature) {
		if (basePath.isEmpty()) {
			return Collections.emptyList();
		}
		float ownerDiv = BeyonderUtil.getDivination(player);
		if (ownerDiv >= DivinationConfig.DECOY_PURGE_LEVEL) {
			return Collections.emptyList();
		}
		long salt = task.taskId.getLeastSignificantBits() ^ pathSignature ^ (long) (basePath.size() * 31L);
		Random random = new Random(salt);
		FocusTier focusTier = resolveFocusTier(player);
		int maxDecoys = focusTier.hasTrueFocus ? 2 : 5;
		if (maxDecoys <= 0) {
			return Collections.emptyList();
		}
		int decoyRollBound = Math.max(1, maxDecoys);
		int decoyCount = Math.min(maxDecoys, 1 + random.nextInt(decoyRollBound));
		double randomnessScale = computeRandomnessScale(ownerSkill);
		List<RibbonPayload> payloads = new ArrayList<>(decoyCount);
		for (int i = 0; i < decoyCount; i++) {
			double skillPenalty = Math.max(0.5, DivinationConfig.COORD_FULL_PRECISION_LEVEL - ownerDiv);
			double magnitude = ownerNoiseMagnitude + 4.0 + random.nextDouble() * (3.0 + skillPenalty * 0.9);
			long noiseSeed = task.taskId.getMostSignificantBits() ^ random.nextLong() ^ ((long) i * 0x9E3779B97F4A7C15L);
			UUID decoyId = deriveDecoyId(task.taskId, i);
			float alpha = Mth.clamp(ownerAlpha * 0.55f, 0.12f, 0.6f);
			List<Vec3> decoyPath = new ArrayList<>(basePath);
			if (decoyPath.isEmpty()) {
				continue;
			}
			applyDecoyEndpointOffset(level, decoyPath, random);
			double decoyRandomness = Math.min(3.0, randomnessScale * (1.0 + random.nextDouble() * 0.1));
			payloads.add(new RibbonPayload(decoyId, task.taskId, 0xB93A5B, decoyPath, DivinationConfig.PATH_RIBBON_TTL, alpha, ownerSkill, true, 0.7f, magnitude, noiseSeed, decoyRandomness));
		}
		return payloads;
	}

	private void applyDecoyEndpointOffset(ServerLevel level, List<Vec3> path, Random random) {
		if (path.size() < 2) {
			return;
		}
		Vec3 start = path.get(0);
		Vec3 end = path.get(path.size() - 1);
		double horizontalMagnitude = 6.0 + random.nextDouble() * Math.max(8.0, start.distanceTo(end) * 0.35);
		double angle = random.nextDouble() * Math.PI * 2.0;
		double dx = Math.cos(angle) * horizontalMagnitude;
		double dz = Math.sin(angle) * horizontalMagnitude;
		double dy = -2.0 + random.nextDouble() * 8.0;
		double clampedY = Mth.clamp(end.y + dy, level.getMinBuildHeight() + 4, level.getMaxBuildHeight() - 4);
		Vec3 shifted = new Vec3(end.x + dx, clampedY, end.z + dz);
		path.set(path.size() - 1, shifted);
	}

	private static UUID deriveDecoyId(UUID baseId, int index) {
		long msb = baseId.getMostSignificantBits() ^ 0x5EC0DEC0A15E00L ^ ((long) index * 0x9E3779B97F4A7C15L);
		long lsb = baseId.getLeastSignificantBits() ^ 0xC0FEBABEF00DL ^ ((long) (index + 1) * 0x632BE59BD97A4C15L);
		return new UUID(msb, lsb);
	}

	private void broadcastRibbonCleanup(@Nullable UUID taskId) {
		if (taskId == null) {
			return;
		}
		LOTMNetworkHandler.sendToAllPlayers(new DivinationRibbonCleanupS2C(taskId));
	}

	public boolean stopTask(ServerPlayer player) {
		if (player == null) return false;
		UUID ownerId = player.getUUID();
		DivinationSearchTask task = tasksByOwner.get(ownerId);
		if (task == null) {
			return false;
		}

		task.cancel();
		player.sendSystemMessage(Component.literal("You release your grip on the augury, and the guiding threads unravel.").withStyle(ChatFormatting.GRAY));
		clearTaskState(ownerId, task, true, true);
		return true;
	}

	private static String formatVec3(@Nullable Vec3 vec) {
		if (vec == null) return "null";
		return String.format(Locale.ROOT, "%.1f,%.1f,%.1f", vec.x, vec.y, vec.z);
	}

	/** Backwards-compatible alias used by older call sites. */
	public static DivinationTaskManager get() {
		return INSTANCE;
	}

	/** Tick all tasks across every server level. */
	public void tickAll() {
		if (tasksByOwner.isEmpty() && activeGuidance.isEmpty()) return;
		var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
		if (server == null) return;
		for (ServerLevel level : server.getAllLevels()) {
			tickAll(level);
		}
	}

	/** Run anti-divination interference scan only. This can be invoked less frequently to reduce cost. */
	public void runInterferenceScan(ServerLevel level) {
		if (tasksByOwner.isEmpty()) return;

		double interferenceRadiusSq = DivinationConfig.INTERFERENCE_RADIUS_BLOCKS * DivinationConfig.INTERFERENCE_RADIUS_BLOCKS;

		for (var entry : tasksByOwner.object2ObjectEntrySet()) {
			UUID ownerId = entry.getKey();
			DivinationSearchTask task = entry.getValue();
			if (task.state != DivinationSearchTask.State.SEARCHING) continue;
			ServerPlayer owner = resolveOwner(level, ownerId);
			if (owner == null) continue;
			float ownerDiv = BeyonderUtil.getDivination(owner);
			List<Vec3> points = snapshotPathSamples(task, owner);
			if (handleBubbleInterference(level, owner, task, points)) {
				continue;
			}

			for (Vec3 p : points) {
				for (ServerPlayer other : gatherActivePlayers(level)) {
					if (other.getUUID().equals(ownerId)) continue;
					// Allies do not cause interference
					if (BeyonderUtil.areAllies(owner, other)) continue;
					double dx = other.getX() - p.x;
					double dy = other.getY() - p.y;
					double dz = other.getZ() - p.z;
					double dist2 = dx * dx + dy * dy + dz * dz;
					if (dist2 <= interferenceRadiusSq) {
						float anti = BeyonderUtil.getAntiDivination(other);
						if (anti > ownerDiv) {
							task.stoppedByInterference();
							break;
						}
					}
				}
				if (task.state == DivinationSearchTask.State.STOPPED_BY_INTERFERENCE) break;
			}
		}
	}

	private final Object2ObjectOpenHashMap<UUID, DivinationSearchTask> tasksByOwner = new Object2ObjectOpenHashMap<>();
	private final Map<UUID, Integer> lastWaypointCounts = new HashMap<>();
	private final Map<UUID, GuidanceState> activeGuidance = new HashMap<>();
	private final Set<UUID> channelingAnnounced = new HashSet<>();
	private final Map<UUID, Integer> channelingRibbonHeartbeat = new HashMap<>();
	private final Map<UUID, Integer> scanBoxOverrides = new HashMap<>();
	private final ObjectOpenHashSet<UUID> spiritVisionSubscribers = new ObjectOpenHashSet<>();
	private final Map<UUID, RibbonDeliveryState> ribbonDeliveryStates = new HashMap<>();
	private final Map<UUID, RibbonBurstState> ribbonBurstStates = new HashMap<>();
	private final Map<UUID, Map<UUID, LineTestCache>> lineTestCaches = new HashMap<>();
	private final Map<UUID, OwnerIdleAccumulator> ownerIdleAccumulators = new HashMap<>();
	private final Map<UUID, OwnerIdleState> ownerIdleStates = new HashMap<>();
	private final Map<UUID, CachedRibbonPath> ownerRibbonPaths = new HashMap<>();
	private final Map<UUID, DebugDivinationState> debugDivinationStates = new HashMap<>();
	private final Map<UUID, TaskResultSummary> recentResults = new Object2ObjectOpenHashMap<>();
	private final Map<UUID, RetaliationDoT> retaliationDots = new Object2ObjectOpenHashMap<>();
	private final Set<BubbleContactKey> activeBubbleContacts = new ObjectOpenHashSet<>();
	private final Map<UUID, LateEntryBubbleContext> pendingLateEntryBubbles = new Object2ObjectOpenHashMap<>();
	private final Map<UUID, DefenseMessageStamp> lastDefenseMessages = new Object2ObjectOpenHashMap<>();
	private final Map<UUID, SequenceMessageStamp> lastSequenceMessages = new Object2ObjectOpenHashMap<>();
	private final Map<UUID, BreachMessageStamp> lastBreachMessages = new Object2ObjectOpenHashMap<>();

	private DivinationTaskManager() {}

	public OptionalInt getScanBoxOverride(UUID playerId) {
		Integer size = scanBoxOverrides.get(playerId);
		return size == null ? OptionalInt.empty() : OptionalInt.of(size);
	}

	public void setScanBoxOverride(UUID playerId, int sideLength) {
		if (sideLength <= 0) {
			scanBoxOverrides.remove(playerId);
		} else {
			scanBoxOverrides.put(playerId, sideLength);
		}
	}

	public void clearScanBoxOverride(UUID playerId) {
		scanBoxOverrides.remove(playerId);
	}

	/**
	 * Start a new divination task for a player. If a task already exists for the
	 * same owner it will be cancelled and replaced.
	 */
	public DivinationSearchTask start(ServerPlayer player, DivinationQuery query) {
		return start(player, query, DivinationChannelMode.FROZEN);
	}

	public boolean hasActiveTask(UUID ownerId) {
		return ownerId != null && tasksByOwner.containsKey(ownerId);
	}

	public DivinationSearchTask start(ServerPlayer player, DivinationQuery query, DivinationChannelMode channelMode) {
		Objects.requireNonNull(player);
		Objects.requireNonNull(query);
		DivinationChannelMode mode = channelMode == null ? DivinationChannelMode.FROZEN : channelMode;

		// choose strategy
		var type = query.type();
		var strategy = switch (type) {
			case BLOCK -> new BlockSearchStrategy();
			case BIOME -> new BiomeSearchStrategy();
			case ENTITY -> new EntitySearchStrategy();
			case PLAYER -> new PlayerSearchStrategy();
			case POI -> new POISearchStrategy();
			case STRUCTURE -> new net.swimmingtuna.lotm.item.divination.strategy.StructureSearchStrategy();
			default -> null;
		};

		if (strategy == null) throw new IllegalArgumentException("Unsupported divination type: " + type);

		UUID ownerId = player.getUUID();
		UUID taskId = UUID.randomUUID();

		int remainingBudget = Math.max(0, query.searchPoints());
		int perTickBudget = Math.max(1, query.perTickBudget());
		int channelTicks = Math.max(0, query.minChannelTicks());

		Vec3 anchorPos = player.position();
		Vec3 initialLook = player.getViewVector(1.0f);
		if (!Double.isFinite(initialLook.lengthSqr()) || initialLook.lengthSqr() < 1.0e-4) {
			initialLook = new Vec3(0.0, 0.0, 1.0);
		}
		initialLook = initialLook.normalize();

		DivinationSearchTask task = new DivinationSearchTask(ownerId, taskId, query,
			anchorPos, initialLook,
			remainingBudget, perTickBudget, channelTicks,
			mode, strategy);

		DivinationSearchTask previous = tasksByOwner.put(ownerId, task);
		if (previous != null) {
			previous.cancel();
			broadcastRibbonCleanup(previous.taskId);
		}
		activeGuidance.remove(ownerId);
		channelingAnnounced.remove(ownerId);
		channelingRibbonHeartbeat.remove(ownerId);
		recentResults.remove(ownerId);

		lastWaypointCounts.put(ownerId, 0);
		return task;
	}

	/**
	 * Tick all active tasks. Sends path updates and results to the owning player
	 * using the network handler. Tasks that reach a terminal state are removed.
	 */
	public void tickAll(ServerLevel level) {
		tickRetaliationDots(level);
		tickLateEntryBubbleContexts(level);
		if (tasksByOwner.isEmpty()) {
			tickGuidance(level);
			tickDebugDivination(level);
			return;
		}

		List<UUID> toRemove = new ArrayList<>();
		boolean clientOnlyMode = DivinationConfig.CLIENTSIDE_ONLY;
		double interferenceRadiusSq = clientOnlyMode ? 0.0 : DivinationConfig.INTERFERENCE_RADIUS_BLOCKS * DivinationConfig.INTERFERENCE_RADIUS_BLOCKS;

		for (var entry : tasksByOwner.object2ObjectEntrySet()) {
			UUID ownerId = entry.getKey();
			DivinationSearchTask task = entry.getValue();
			ServerPlayer owner = resolveOwner(level, ownerId);
			if (owner == null) {
				ServerPlayer proxy = TestingPlayerRegistry.get(ownerId);
				if (proxy != null && proxy.serverLevel() != level) {
					continue;
				}
				ServerPlayer anyLevelOwner = level.getServer().getPlayerList().getPlayer(ownerId);
				if (proxy == null && anyLevelOwner == null) {
					toRemove.add(ownerId);
				}
				continue;
			}
				OwnerIdleState idleState = getOwnerIdleState(ownerId, level.getGameTime());
				updateOwnerIdleMode(ownerId, idleState, level.getGameTime());

			double movementToleranceSq = 0.04;
			boolean enforceNoMove = task.channelMode == DivinationChannelMode.FROZEN;
			if (enforceNoMove
					&& (task.state == DivinationSearchTask.State.CHANNELING || task.state == DivinationSearchTask.State.SEARCHING)
					&& owner.position().distanceToSqr(task.anchorPos) > movementToleranceSq) {
				owner.sendSystemMessage(Component.literal("You shift your footing and the vision slips away.").withStyle(ChatFormatting.RED));
				task.cancel();
			}

			FocusTier focusTier = resolveFocusTier(owner);

			boolean activeFocus = (task.state == DivinationSearchTask.State.CHANNELING || task.state == DivinationSearchTask.State.SEARCHING);
			if (activeFocus && task.state != DivinationSearchTask.State.CANCELLED) {
				handleActiveFocusTick(level, owner, task, focusTier);
			}

			Vec3 pointerTarget = null;
			if (task.foundPos != null) {
				pointerTarget = Vec3.atCenterOf(task.foundPos);
			} else if (!task.waypoints.isEmpty()) {
				pointerTarget = task.waypoints.get(task.waypoints.size() - 1);
			}
			Vec3 pointerDirection = task.initialLookDir;
			if ((task.state == DivinationSearchTask.State.CHANNELING || task.state == DivinationSearchTask.State.SEARCHING)
					&& task.state != DivinationSearchTask.State.CANCELLED) {
				boolean resolved = task.foundPos != null;
				if (DivinationConfig.SPIRIT_VISION_CHANNEL_PARTICLES) {
					spawnChannelingThreads(level, owner, pointerTarget, pointerDirection, task.initialLookDir, resolved, focusTier);
				}
			}

			DivinationSearchTask.State transition = null;
			if (task.state != DivinationSearchTask.State.CANCELLED) {
				transition = task.tick(level);
			}

			if (!clientOnlyMode && task.state == DivinationSearchTask.State.SEARCHING) {
				List<Vec3> points = snapshotPathSamples(task, owner);
				if (handleBubbleInterference(level, owner, task, points)) {
					transition = DivinationSearchTask.State.STOPPED_BY_INTERFERENCE;
				} else {
					float ownerDiv = BeyonderUtil.getDivination(owner);
					List<ServerPlayer> activePlayers = gatherActivePlayers(level);
					for (Vec3 p : points) {
						for (ServerPlayer other : activePlayers) {
							if (other.getUUID().equals(ownerId)) continue;
							if (BeyonderUtil.areAllies(owner, other)) continue;
							double dx = other.getX() - p.x;
							double dy = other.getY() - p.y;
							double dz = other.getZ() - p.z;
							double dist2 = dx * dx + dy * dy + dz * dz;
							if (dist2 <= interferenceRadiusSq) {
								float anti = BeyonderUtil.getAntiDivination(other);
								if (anti > ownerDiv) {
									task.stoppedByInterference();
									transition = DivinationSearchTask.State.STOPPED_BY_INTERFERENCE;
									break;
								}
							}
						}
						if (task.state == DivinationSearchTask.State.STOPPED_BY_INTERFERENCE) break;
					}
				}
			}

			if (!clientOnlyMode
				&& transition == DivinationSearchTask.State.SUCCESS
				&& task.foundPos != null
				&& task.query.type() != DivinationTargetType.PLAYER) {
				Vec3 targetCenter = Vec3.atCenterOf(task.foundPos);
				boolean allowed = handleTargetBubbleOccupation(level, owner, task, targetCenter);
				if (!allowed) {
					transition = DivinationSearchTask.State.STOPPED_BY_INTERFERENCE;
				}
			}

			if (!clientOnlyMode && transition == DivinationSearchTask.State.SUCCESS) {
				handleOwnerBubbleEntryAfterSuccess(level, owner, task);
			}

			if (task.state == DivinationSearchTask.State.SEARCHING) {
				sendPathUpdate(level, ownerId, task);
			} else {
				lastWaypointCounts.put(ownerId, task.waypoints.size());
			}

			if (transition == DivinationSearchTask.State.SUCCESS
					|| transition == DivinationSearchTask.State.FAIL
					|| transition == DivinationSearchTask.State.STOPPED_BY_INTERFERENCE
					|| task.state == DivinationSearchTask.State.CANCELLED) {
				sendResult(level, ownerId, task);
				toRemove.add(ownerId);
			}
		}

		for (UUID uuid : toRemove) {
			DivinationSearchTask removed = tasksByOwner.get(uuid);
			clearTaskState(uuid, removed, false, false);
		}

		tickGuidance(level);
		tickDebugDivination(level);
	}

	private void tickRetaliationDots(ServerLevel level) {
		if (retaliationDots.isEmpty()) {
			return;
		}
		long gameTime = level.getGameTime();
		Iterator<Map.Entry<UUID, RetaliationDoT>> iterator = retaliationDots.entrySet().iterator();
		while (iterator.hasNext()) {
			Map.Entry<UUID, RetaliationDoT> entry = iterator.next();
			RetaliationDoT dot = entry.getValue();
			ServerPlayer caster = level.getServer().getPlayerList().getPlayer(entry.getKey());
			if (caster == null || !caster.isAlive()) {
				iterator.remove();
				continue;
			}
			if (!caster.serverLevel().dimension().equals(level.dimension())) {
				continue;
			}
			if (dot.damagePerTick > 0.0f) {
				caster.hurt(createBacklashDamageSource(caster, dot.defenderId), dot.damagePerTick);
			}
			if (dot.corruptionPerTick > 0.0) {
				addCorruption(caster, dot.corruptionPerTick);
			}
			int interval = Math.max(1, dot.effectInterval);
			if (dot.lastEffectPulseTick == Long.MIN_VALUE || gameTime - dot.lastEffectPulseTick >= interval) {
				dot.lastEffectPulseTick = gameTime;
				caster.addEffect(new MobEffectInstance(MobEffects.CONFUSION, interval, 0, false, false));
				caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, interval, 0, false, false));
			}
			dot.ticksRemaining--;
			if (dot.ticksRemaining <= 0) {
				iterator.remove();
			}
		}
	}

	private void tickLateEntryBubbleContexts(ServerLevel level) {
		if (pendingLateEntryBubbles.isEmpty()) {
			return;
		}
		long gameTime = level.getGameTime();
		List<UUID> toRemove = null;
		for (Map.Entry<UUID, LateEntryBubbleContext> entry : pendingLateEntryBubbles.entrySet()) {
			UUID casterId = entry.getKey();
			LateEntryBubbleContext context = entry.getValue();
			if (!context.dimension.equals(level.dimension())) {
				context.wasInsideLastTick = false;
				releaseBubbleContact(casterId, context.defenderId);
				continue;
			}
			if (context.expiresTick <= gameTime) {
				if (toRemove == null) {
					toRemove = new ArrayList<>();
				}
				toRemove.add(casterId);
				releaseBubbleContact(casterId, context.defenderId);
				continue;
			}
			ServerPlayer caster = resolveOwner(level, casterId);
			if (caster == null || !caster.isAlive()) {
				if (toRemove == null) {
					toRemove = new ArrayList<>();
				}
				toRemove.add(casterId);
				releaseBubbleContact(casterId, context.defenderId);
				continue;
			}
			ServerPlayer defender = level.getServer().getPlayerList().getPlayer(context.defenderId);
			if (defender == null || !defender.isAlive()) {
				if (toRemove == null) {
					toRemove = new ArrayList<>();
				}
				toRemove.add(casterId);
				releaseBubbleContact(casterId, context.defenderId);
				continue;
			}
			var snapshotOpt = AntiDivinationBubbleManager.get().getActiveBubble(defender);
			if (snapshotOpt.isEmpty() || !snapshotOpt.get().active()) {
				if (toRemove == null) {
					toRemove = new ArrayList<>();
				}
				toRemove.add(casterId);
				releaseBubbleContact(casterId, context.defenderId);
				continue;
			}
			double radius = Math.max(0.0, context.radius);
			if (radius <= 0.0) {
				if (toRemove == null) {
					toRemove = new ArrayList<>();
				}
				toRemove.add(casterId);
				releaseBubbleContact(casterId, context.defenderId);
				continue;
			}
			double distSq = caster.position().distanceToSqr(context.center);
			double radiusSq = radius * radius;
			boolean inside = distSq <= radiusSq;
			if (!inside) {
				context.wasInsideLastTick = false;
				releaseBubbleContact(casterId, context.defenderId);
				continue;
			}
			if (context.wasInsideLastTick) {
				continue;
			}
			double penetrationRatio = computeBubblePenetrationRatio(radius, distSq);
			if (penetrationRatio <= 0.0) {
				continue;
			}
			activateBubbleContact(casterId, context.defenderId);
			applyDivinationDefense(caster, defender, caster.position(), DefenseMedium.BUBBLE, penetrationRatio);
			context.wasInsideLastTick = true;
			context.lastTriggerTick = gameTime;
		}
		if (toRemove != null) {
			// Remove after iteration to avoid fastutil iterator invalidation.
			for (UUID casterId : toRemove) {
				pendingLateEntryBubbles.remove(casterId);
			}
		}
	}

	private void handleActiveFocusTick(ServerLevel level, ServerPlayer owner, DivinationSearchTask task, FocusTier focusTier) {
		UUID ownerId = owner.getUUID();
		if (channelingAnnounced.add(ownerId)) {
			owner.sendSystemMessage(Component.literal("You steady your focus and begin channeling the guiding thread.").withStyle(ChatFormatting.AQUA));
		}

		int cost = computeChannelingCost(owner, task, focusTier);
		if (cost > 0) {
			int available = BeyonderUtil.getSpirituality(owner);
			if (available < cost) {
				task.cancel();
				channelingRibbonHeartbeat.remove(ownerId);
				channelingAnnounced.remove(ownerId);
				return;
			}
			BeyonderUtil.useSpirituality(owner, cost);
			recordOwnerSpiritualitySpend(ownerId, cost);
		}

		int refreshEvery = Math.max(1, DivinationConfig.CHANNELING_RIBBON_REFRESH_TICKS);
		int ticks = channelingRibbonHeartbeat.getOrDefault(ownerId, refreshEvery);
		if (ticks >= refreshEvery) {
			channelingRibbonHeartbeat.put(ownerId, 1);
			refreshChannelingRibbon(level, owner, task, focusTier);
		} else {
			channelingRibbonHeartbeat.put(ownerId, ticks + 1);
		}
	}

	private List<Vec3> snapshotPathSamples(DivinationSearchTask task, ServerPlayer owner) {
		List<Vec3> samples = new ArrayList<>(task.waypoints);
		if (task.foundPos != null) {
			samples.add(Vec3.atCenterOf(task.foundPos));
		}
		if (samples.isEmpty() && owner != null) {
			samples.add(owner.position());
		}
		return samples;
	}

	private ServerPlayer resolveOwner(ServerLevel level, UUID ownerId) {
		return TestingPlayerRegistry.resolve(level, ownerId);
	}

	private List<ServerPlayer> gatherActivePlayers(ServerLevel level) {
		if (level == null) {
			return Collections.emptyList();
		}
		List<ServerPlayer> players = new ArrayList<>(level.players());
		Collection<? extends ServerPlayer> proxies = TestingPlayerRegistry.players(level);
		if (proxies != null && !proxies.isEmpty()) {
			players.addAll(proxies);
		}
		return players;
	}

	private List<BubbleThreat> collectBubbleThreats(ServerLevel level, ServerPlayer owner) {
		List<BubbleThreat> threats = new ArrayList<>();
		for (ServerPlayer other : gatherActivePlayers(level)) {
			if (other == owner) continue;
			if (BeyonderUtil.areAllies(owner, other)) continue;
			var snapshotOpt = AntiDivinationBubbleManager.get().getActiveBubble(other);
			if (snapshotOpt.isEmpty()) continue;
			var snapshot = snapshotOpt.get();
			if (!snapshot.active() || snapshot.radius() <= 0.0) continue;
			if (!snapshot.dimension().equals(level.dimension())) continue;
			threats.add(new BubbleThreat(other, snapshot));
		}
		return threats;
	}

	private boolean handleBubbleInterference(ServerLevel level, ServerPlayer owner, DivinationSearchTask task, List<Vec3> samples) {
		if (DivinationConfig.CLIENTSIDE_ONLY) {
			return false;
		}
		List<BubbleThreat> threats = collectBubbleThreats(level, owner);
		if (threats.isEmpty()) {
			return false;
		}

		List<Vec3> evaluationNodes = new ArrayList<>();
		if (task.anchorPos != null) {
			evaluationNodes.add(task.anchorPos);
		}
		if (samples != null && !samples.isEmpty()) {
			evaluationNodes.addAll(samples);
		}
		evaluationNodes.add(owner.position());

		UUID ownerId = owner.getUUID();
		BubbleThreat chosenThreat = null;
		PenetrationSample chosenSample = new PenetrationSample(0.0, null);
		BubbleContactKey chosenKey = null;

		for (BubbleThreat threat : threats) {
			double radius = Math.max(0.0, threat.snapshot.radius());
			UUID defenderId = threat.defender.getUUID();
			if (radius <= 0.0) {
				releaseBubbleContact(ownerId, defenderId);
				continue;
			}
			PenetrationSample sample = findDeepestPenetration(threat.snapshot.center(), radius, evaluationNodes);
			if (sample.ratio() <= 0.0) {
				releaseBubbleContact(ownerId, defenderId);
				continue;
			}
			if (isBubbleContactActive(ownerId, defenderId)) {
				continue;
			}
			if (sample.ratio() > chosenSample.ratio()) {
				chosenSample = sample;
				chosenThreat = threat;
				chosenKey = new BubbleContactKey(ownerId, defenderId);
			}
		}

		if (chosenThreat != null && chosenSample.ratio() > 0.0) {
			Vec3 impact = chosenSample.contact() != null ? chosenSample.contact() : chosenThreat.snapshot.center();
			if (chosenKey != null) {
				activateBubbleContact(chosenKey.casterId(), chosenKey.defenderId());
			}
			DefenseGate gate = applyDivinationDefense(owner, chosenThreat.defender, impact, DefenseMedium.BUBBLE, chosenSample.ratio());
			if (gate.cancelTask) {
				task.stoppedByInterference();
				return true;
			}
		}
		return false;
	}

	private boolean handleTargetBubbleOccupation(ServerLevel level, ServerPlayer owner, DivinationSearchTask task, Vec3 targetPoint) {
		if (DivinationConfig.CLIENTSIDE_ONLY || level == null || owner == null || targetPoint == null) {
			return true;
		}
		List<BubbleThreat> threats = collectBubbleThreats(level, owner);
		if (threats.isEmpty()) {
			return true;
		}

		BubbleThreat chosenThreat = null;
		double bestRatio = 0.0;
		for (BubbleThreat threat : threats) {
			double radius = Math.max(0.0, threat.snapshot.radius());
			if (radius <= 0.0) continue;
			double ratio = computeBubblePenetrationRatio(radius, threat.snapshot.center().distanceToSqr(targetPoint));
			if (ratio > bestRatio) {
				bestRatio = ratio;
				chosenThreat = threat;
			}
		}

		if (chosenThreat == null || bestRatio <= 0.0) {
			return true;
		}

		DefenseGate gate = applyDivinationDefense(owner, chosenThreat.defender, targetPoint, DefenseMedium.BUBBLE, bestRatio);
		if (gate.cancelTask && task != null) {
			task.stoppedByInterference();
			return false;
		}
		registerLateEntryBubble(owner, chosenThreat, level.getGameTime());
		return true;
	}

	private void registerLateEntryBubble(ServerPlayer owner, BubbleThreat threat, long gameTime) {
		if (owner == null || threat == null) {
			return;
		}
		double radius = Math.max(0.0, threat.snapshot.radius());
		if (radius <= 0.0) {
			return;
		}
		Vec3 center = threat.snapshot.center();
		if (center == null) {
			return;
		}
		pendingLateEntryBubbles.put(owner.getUUID(), new LateEntryBubbleContext(threat.defender.getUUID(), center, radius,
			threat.snapshot.dimension(), gameTime + LATE_ENTRY_RETALIATION_TTL_TICKS));
	}

	private void activateBubbleContact(UUID casterId, UUID defenderId) {
		if (casterId == null || defenderId == null) {
			return;
		}
		activeBubbleContacts.add(new BubbleContactKey(casterId, defenderId));
	}

	private void releaseBubbleContact(UUID casterId, UUID defenderId) {
		if (casterId == null || defenderId == null) {
			return;
		}
		activeBubbleContacts.remove(new BubbleContactKey(casterId, defenderId));
	}

	private boolean isBubbleContactActive(UUID casterId, UUID defenderId) {
		if (casterId == null || defenderId == null) {
			return false;
		}
		return activeBubbleContacts.contains(new BubbleContactKey(casterId, defenderId));
	}

	private void clearBubbleContactsFor(UUID casterId) {
		if (casterId == null) {
			return;
		}
		activeBubbleContacts.removeIf(key -> key.casterId().equals(casterId));
	}

	private void clearTaskState(UUID ownerId, @Nullable DivinationSearchTask knownTask, boolean removeGuidance, boolean dropRecentResult) {
		if (ownerId == null) {
			return;
		}
		DivinationSearchTask removed = knownTask;
		if (removed == null) {
			removed = tasksByOwner.remove(ownerId);
		} else {
			tasksByOwner.remove(ownerId, removed);
		}
		if (removed != null) {
			broadcastRibbonCleanup(removed.taskId);
		}
		lastWaypointCounts.remove(ownerId);
		channelingAnnounced.remove(ownerId);
		channelingRibbonHeartbeat.remove(ownerId);
		ribbonDeliveryStates.remove(ownerId);
		ribbonBurstStates.remove(ownerId);
		lineTestCaches.remove(ownerId);
		ownerIdleAccumulators.remove(ownerId);
		ownerIdleStates.remove(ownerId);
		ownerRibbonPaths.remove(ownerId);
		clearBubbleContactsFor(ownerId);
		if (removeGuidance) {
			activeGuidance.remove(ownerId);
		}
		if (dropRecentResult) {
			recentResults.remove(ownerId);
		}
	}

	private void handleOwnerBubbleEntryAfterSuccess(ServerLevel level, ServerPlayer owner, DivinationSearchTask task) {
		if (DivinationConfig.CLIENTSIDE_ONLY || level == null || owner == null) {
			return;
		}
		List<BubbleThreat> threats = collectBubbleThreats(level, owner);
		if (threats.isEmpty()) {
			return;
		}
		Vec3 ownerPos = owner.position();
		BubbleThreat chosenThreat = null;
		double bestRatio = 0.0;
		for (BubbleThreat threat : threats) {
			double radius = Math.max(0.0, threat.snapshot.radius());
			if (radius <= 0.0) continue;
			double ratio = computeBubblePenetrationRatio(radius, threat.snapshot.center().distanceToSqr(ownerPos));
			if (ratio > bestRatio) {
				bestRatio = ratio;
				chosenThreat = threat;
			}
		}
		if (chosenThreat != null && bestRatio > 0.0) {
			applyDivinationDefense(owner, chosenThreat.defender, ownerPos, DefenseMedium.BUBBLE, bestRatio);
			registerLateEntryBubble(owner, chosenThreat, level.getGameTime());
		}
	}

	private PenetrationSample findDeepestPenetration(Vec3 center, double radius, List<Vec3> nodes) {
		if (nodes == null || nodes.isEmpty()) {
			return new PenetrationSample(0.0, null);
		}
		double bestRatio = 0.0;
		Vec3 bestPoint = null;
		for (Vec3 node : nodes) {
			double ratio = computeBubblePenetrationRatio(radius, center.distanceToSqr(node));
			if (ratio > bestRatio) {
				bestRatio = ratio;
				bestPoint = node;
			}
		}
		for (int i = 0; i < nodes.size() - 1; i++) {
			PenetrationSample segment = evaluateSegmentPenetration(center, nodes.get(i), nodes.get(i + 1), radius);
			if (segment.ratio() > bestRatio) {
				bestRatio = segment.ratio();
				bestPoint = segment.contact();
			}
		}
		return new PenetrationSample(bestRatio, bestPoint);
	}

	private PenetrationSample evaluateSegmentPenetration(Vec3 center, Vec3 start, Vec3 end, double radius) {
		Vec3 delta = end.subtract(start);
		double lengthSq = delta.lengthSqr();
		if (lengthSq <= 1.0e-6) {
			return new PenetrationSample(computeBubblePenetrationRatio(radius, center.distanceToSqr(start)), start);
		}
		Vec3 startToCenter = center.subtract(start);
		double t = startToCenter.dot(delta) / lengthSq;
		t = Mth.clamp(t, 0.0, 1.0);
		Vec3 closest = start.add(delta.scale(t));
		double ratio = computeBubblePenetrationRatio(radius, center.distanceToSqr(closest));
		return new PenetrationSample(ratio, closest);
	}

	public boolean handleDirectPlayerDivination(DivinationSearchTask task, ServerPlayer caster, ServerPlayer defender, Vec3 contactPoint) {
		if (caster == null || defender == null) {
			return true;
		}
		DefenseGate gate = applyDivinationDefense(caster, defender, contactPoint, DefenseMedium.DIRECT_PLAYER, 1.0);
		if (gate.cancelTask && task != null) {
			task.stoppedByInterference();
			return false;
		}
		return true;
	}

	private DefenseGate applyDivinationDefense(ServerPlayer caster, ServerPlayer defender, @Nullable Vec3 impactPoint, DefenseMedium medium, double penetrationRatio) {
		if (caster == null || defender == null) {
			return DefenseGate.SUCCESS_NOTICE;
		}
		Vec3 resolvedImpact = impactPoint != null ? impactPoint : defender.getBoundingBox().getCenter();
		BlockPos impactPos = BlockPos.containing(resolvedImpact);
		double anti = Math.max(0.0, BeyonderUtil.getAntiDivination(defender));
		double div = Math.max(0.0, BeyonderUtil.getDivination(caster));
		double ratio = anti <= 0.0 ? Double.POSITIVE_INFINITY : div / Math.max(0.0001, anti);
		DefenseGate gate = evaluateSkillGate(ratio);
		boolean revealDetails = ratio >= DivinationConfig.DIVINATION_COORD_ANNOUNCE_RATIO;
		int defenderSequenceValue = sanitizeSequence(BeyonderUtil.getSequence(defender));
		SequenceMitigation mitigation = evaluateSequenceMitigation(caster, defender);
		double severity = Mth.clamp(penetrationRatio, 0.0, 1.0);
		if (medium == DefenseMedium.DIRECT_PLAYER) {
			severity = Math.max(0.85, severity);
		}
		double payloadFactor = gate.damageFactor * mitigation.damageFactor();
		double bubbleSequenceScale = medium == DefenseMedium.BUBBLE ? computeBubbleSequenceDamageScale(defenderSequenceValue) : 1.0;
		double baseDamage = medium == DefenseMedium.DIRECT_PLAYER
			? DivinationConfig.DIVINATION_DIRECT_DAMAGE_POTENTIAL
			: DivinationConfig.DIVINATION_BUBBLE_DAMAGE_POTENTIAL * bubbleSequenceScale;
		double baseCorruption = medium == DefenseMedium.DIRECT_PLAYER
			? DivinationConfig.DIVINATION_DIRECT_CORRUPTION_POTENTIAL
			: DivinationConfig.DIVINATION_BUBBLE_CORRUPTION_POTENTIAL * bubbleSequenceScale;
		double damage = baseDamage * severity * payloadFactor;
		if (damage > 0.0) {
			caster.hurt(createBacklashDamageSource(caster, defender.getUUID()), (float) damage);
		}
		double corruption = baseCorruption * severity * payloadFactor;
		if (corruption > 0.0) {
			addCorruption(caster, corruption);
		}
		if (payloadFactor > 0.0) {
			scheduleRetaliationDoT(caster, defender, medium, severity, payloadFactor);
		}
		applyRetaliationEffects(caster, severity, medium, gate, mitigation.damageFactor());
		long currentTick = caster.serverLevel().getGameTime();
		boolean emitMessages = shouldEmitDefenseMessage(caster.getUUID(), defender.getUUID(), medium, gate, currentTick);
		if (emitMessages) {
			caster.sendSystemMessage(buildCasterLine(gate, medium, defender, impactPos, revealDetails));
				if (mitigation.flavorLine() != null) {
					String key = mitigation.flavorLine().getString();
					if (shouldEmitSequenceMessage(caster.getUUID(), key, currentTick)) {
						caster.sendSystemMessage(mitigation.flavorLine());
					}
				}
				if (revealDetails && gate == DefenseGate.SUCCESS_REVEAL && shouldEmitBreachMessage(caster.getUUID(), defender.getUUID(), impactPos, currentTick)) {
					caster.sendSystemMessage(Component.literal("Marked the breach at " + describeImpact(impactPos) + ".").withStyle(ChatFormatting.AQUA));
				}
		}
		if (gate.notifyDefender && defender != null && emitMessages) {
			sendDefenderMessage(defender, medium, impactPos);
		}
		return gate;
	}

	private DefenseGate evaluateSkillGate(double ratio) {
		double failFull = Math.max(0.0, DivinationConfig.DIVINATION_DEFENSE_RATIO_FAIL_FULL);
		double failPartial = Math.max(failFull, DivinationConfig.DIVINATION_DEFENSE_RATIO_FAIL_PARTIAL);
		double success = Math.max(failPartial, DivinationConfig.DIVINATION_DEFENSE_RATIO_SUCCESS);
		double reveal = Math.max(success, DivinationConfig.DIVINATION_DEFENSE_RATIO_REVEAL);
		if (ratio < failFull) {
			return DefenseGate.TOTAL_FAILURE;
		}
		if (ratio < failPartial) {
			return DefenseGate.PARTIAL_FAILURE;
		}
		if (ratio < success) {
			return DefenseGate.SUCCESS_BLOODY;
		}
		if (ratio < reveal) {
			return DefenseGate.SUCCESS_NOTICE;
		}
		return DefenseGate.SUCCESS_REVEAL;
	}

	private SequenceMitigation evaluateSequenceMitigation(ServerPlayer caster, ServerPlayer defender) {
		int casterSequence = sanitizeSequence(BeyonderUtil.getSequence(caster));
		int defenderSequence = sanitizeSequence(BeyonderUtil.getSequence(defender));
		if (casterSequence == Integer.MAX_VALUE || defenderSequence == Integer.MAX_VALUE) {
			return new SequenceMitigation(1.0, null);
		}
		int delta = defenderSequence - casterSequence;
		if (delta <= -1) {
			MutableComponent line = Component.literal("Their superior sequence sunders your protections, the backlash doubles.").withStyle(ChatFormatting.DARK_RED);
			return new SequenceMitigation(2.0, line);
		}
		if (delta == 0) {
			return new SequenceMitigation(0.5, Component.literal("Matching sequence cushions part of the backlash.").withStyle(ChatFormatting.GOLD));
		}
		if (delta == 1) {
			return new SequenceMitigation(1.0 / 4.0, Component.literal("Your higher sequence displaces most of the backlash.").withStyle(ChatFormatting.GOLD));
		}
		return new SequenceMitigation(0.0, Component.literal("Your overwhelming sequence scatters the backlash before it reaches you.").withStyle(ChatFormatting.GOLD));
	}

	private int sanitizeSequence(int sequence) {
		return sequence < 0 ? Integer.MAX_VALUE : sequence;
	}

	private double computeBubbleSequenceDamageScale(int defenderSequence) {
		if (defenderSequence == Integer.MAX_VALUE) {
			return 1.0;
		}
		if (defenderSequence <= 0) {
			return 2.0;
		}
		if (defenderSequence <= 2) {
			return 1.5;
		}
		if (defenderSequence <= 4) {
			return 1.0;
		}
		return 1.0 / 3.0;
	}

	private void applyRetaliationEffects(ServerPlayer caster, double severity, DefenseMedium medium, DefenseGate gate, double sequenceFactor) {
		if (caster == null) {
			return;
		}
		double payloadFactor = gate.damageFactor * sequenceFactor;
		if (payloadFactor <= 0.0) {
			return;
		}
		double baseMental = medium == DefenseMedium.DIRECT_PLAYER
			? DivinationConfig.DIVINATION_DIRECT_MENTAL_DAMAGE
			: DivinationConfig.DIVINATION_BUBBLE_MENTAL_DAMAGE;
		double mentalPayload = baseMental * severity * payloadFactor;
		double effectScalar = Math.min(1.0, mentalPayload / Math.max(1.0, DivinationConfig.DIVINATION_DIRECT_MENTAL_DAMAGE));
		double mediumScalar = medium == DefenseMedium.DIRECT_PLAYER ? 1.15 : 0.9;
		double effectiveSeverity = Mth.clamp(Math.max(severity, effectScalar) * mediumScalar, 0.0, 1.0);
		int confusionTicks = scaledDuration(DivinationConfig.DIVINATION_RETALIATION_CONFUSION_MIN_TICKS, DivinationConfig.DIVINATION_RETALIATION_CONFUSION_MAX_TICKS, effectiveSeverity);
		int slowTicks = scaledDuration(DivinationConfig.DIVINATION_RETALIATION_SLOW_MIN_TICKS, DivinationConfig.DIVINATION_RETALIATION_SLOW_MAX_TICKS, effectiveSeverity);
		int weaknessTicks = scaledDuration(DivinationConfig.DIVINATION_RETALIATION_WEAKNESS_MIN_TICKS, DivinationConfig.DIVINATION_RETALIATION_WEAKNESS_MAX_TICKS, effectiveSeverity);
		int amplifier = effectiveSeverity >= 0.9 ? 2 : (effectiveSeverity >= 0.55 ? 1 : 0);
		caster.addEffect(new MobEffectInstance(MobEffects.CONFUSION, confusionTicks, amplifier, false, false));
		if (effectiveSeverity >= 0.2) {
			caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, slowTicks, Math.max(0, amplifier - 1), false, false));
		}
		if (effectiveSeverity >= 0.4) {
			caster.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, weaknessTicks, Math.max(0, amplifier - 1), false, false));
		}
		if (effectiveSeverity >= 0.7) {
			caster.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, DivinationConfig.DIVINATION_RETALIATION_BLINDNESS_TICKS, 0, false, false));
		}
		if (medium == DefenseMedium.DIRECT_PLAYER) {
			caster.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, slowTicks, amplifier, false, false));
		}
	}

	private void scheduleRetaliationDoT(ServerPlayer caster, ServerPlayer defender, DefenseMedium medium, double severity, double payloadFactor) {
		if (caster == null || defender == null) {
			return;
		}
		int duration = Math.max(20, DivinationConfig.DIVINATION_RETALIATION_DOT_DURATION_TICKS);
		if (duration <= 0) {
			return;
		}
		double severityScale = medium == DefenseMedium.BUBBLE ? 1.0 : Mth.clamp(severity, 0.3, 1.0);
		double payloadScale = medium == DefenseMedium.BUBBLE ? 1.0 : Mth.clamp(payloadFactor, 0.3, 1.0);
		double effectiveScale = severityScale * payloadScale;
		if (effectiveScale <= 1.0e-4) {
			return;
		}
		int attackerSequence = sanitizeSequence(BeyonderUtil.getSequence(caster));
		int defenderSequence = sanitizeSequence(BeyonderUtil.getSequence(defender));
		int diffSequence = 0;
		if (attackerSequence != Integer.MAX_VALUE && defenderSequence != Integer.MAX_VALUE) {
			diffSequence = Math.max(0, attackerSequence - defenderSequence);
		}
		double baseDamage = DivinationConfig.DIVINATION_RETALIATION_DOT_BASE_DAMAGE_PER_TICK
			+ (diffSequence * DivinationConfig.DIVINATION_RETALIATION_DOT_DAMAGE_PER_SEQUENCE);
		baseDamage = Math.min(DivinationConfig.DIVINATION_RETALIATION_DOT_MAX_DAMAGE_PER_TICK, baseDamage);
		baseDamage = Math.max(0.0, baseDamage);
		double directPotential = Math.max(0.0001, DivinationConfig.DIVINATION_DIRECT_DAMAGE_POTENTIAL);
		double mediumPotential = medium == DefenseMedium.BUBBLE
			? DivinationConfig.DIVINATION_BUBBLE_DAMAGE_POTENTIAL
			: DivinationConfig.DIVINATION_DIRECT_DAMAGE_POTENTIAL;
		double mediumRatio = mediumPotential / directPotential;
		double sequenceScale = medium == DefenseMedium.BUBBLE ? computeBubbleSequenceDamageScale(defenderSequence) : 1.0;
		float damagePerTick = (float) (baseDamage * mediumRatio * sequenceScale * effectiveScale);
		double corruptionScale = medium == DefenseMedium.BUBBLE ? sequenceScale : 1.0;
		double corruptionPerTick = Math.max(0.0, DivinationConfig.DIVINATION_RETALIATION_DOT_CORRUPTION_PER_TICK * corruptionScale * effectiveScale);
		if (damagePerTick <= 1.0e-4f && corruptionPerTick <= 1.0e-4) {
			return;
		}
		int effectInterval = Math.max(10, DivinationConfig.DIVINATION_RETALIATION_DOT_CONFUSION_REFRESH_TICKS);
		UUID casterId = caster.getUUID();
		RetaliationDoT existing = retaliationDots.get(casterId);
		RetaliationDoT updated = new RetaliationDoT(defender.getUUID(), casterId, damagePerTick, corruptionPerTick, duration, effectInterval);
		if (existing == null || damagePerTick > existing.damagePerTick + 1.0e-4f) {
			retaliationDots.put(casterId, updated);
		}
	}

	private int scaledDuration(int min, int max, double severity) {
		double clamped = Mth.clamp(severity, 0.0, 1.0);
		return (int) Math.round(Mth.lerp(clamped, min, max));
	}

	private MutableComponent buildCasterLine(DefenseGate gate, DefenseMedium medium, @Nullable ServerPlayer defender, @Nullable BlockPos impactPos, boolean revealDetails) {
		String coords = revealDetails && impactPos != null ? describeImpact(impactPos) : null;
		String guard = medium == DefenseMedium.BUBBLE ? "the anti-divination ward" : "the spiritual bulwark";
		String locus = coords != null ? " at " + coords : "";
		return switch (gate) {
			case TOTAL_FAILURE -> Component.literal("The ritual implodes against " + guard + locus + "; a head-splitting echo lashes back through your mind.").withStyle(ChatFormatting.RED);
			case PARTIAL_FAILURE -> Component.literal("Static-laced shards burst from " + guard + locus + ", leaving a head-splitting echo gnawing at your thoughts.").withStyle(ChatFormatting.RED);
			case SUCCESS_BLOODY -> Component.literal("You carve through " + guard + locus + ", but the head-splitting echo rattles every thread you follow.").withStyle(ChatFormatting.RED);
			case SUCCESS_NOTICE -> Component.literal("You skim along " + guard + locus + "; a shrill echo needles your temples while the sight holds.").withStyle(ChatFormatting.RED);
			case SUCCESS_REVEAL -> Component.literal("You pry open " + guard + locus + ", riding the fading echo just long enough to mark the breach.").withStyle(ChatFormatting.RED);
		};
	}

	private void sendDefenderMessage(ServerPlayer defender, DefenseMedium medium, BlockPos impactPos) {
		String coords = describeImpact(impactPos);
		MutableComponent line = (medium == DefenseMedium.BUBBLE
			? Component.literal("You scatter a hostile divination near " + coords + "!")
			: Component.literal("A hostile divination rebounds near " + coords + ", but your defenses hold."))
			.withStyle(ChatFormatting.GRAY);
		defender.sendSystemMessage(line);
	}

	private String describeImpact(BlockPos pos) {
		return pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
	}

	private DamageSource createBacklashDamageSource(ServerPlayer caster, @Nullable UUID defenderId) {
		if (caster == null) {
			throw new IllegalArgumentException("Caster cannot be null for divination backlash damage");
		}
		ServerPlayer defender = defenderId == null ? null : resolveOwner(caster.serverLevel(), defenderId);
		return DamageTypeInit.source(caster.level(), DamageTypeInit.DIVINATION_BACKLASH, defender, defender);
	}

	private void addCorruption(ServerPlayer caster, double amount) {
		if (caster == null || amount <= 0.0) {
			return;
		}
		var tag = caster.getPersistentData();
		double existing = tag.getDouble("corruption");
		tag.putDouble("corruption", existing + amount);
	}

	private double computeBubblePenetrationRatio(double radius, double distSq) {
		if (radius <= 0.0) {
			return 0.0;
		}
		double distance = Math.sqrt(Math.max(0.0, distSq));
		double penetration = Math.max(0.0, radius - distance);
		return Mth.clamp(penetration / radius, 0.0, 1.0);
	}

	private int computeChannelingCost(ServerPlayer owner, DivinationSearchTask task, FocusTier focusTier) {
		double perBlock = Math.max(0.0, DivinationConfig.CHANNELING_SPIRITUALITY_COST_PER_BLOCK);
		if (perBlock <= 0.0) return 0;
		double radius = Math.max(1.0, Math.min(DivinationConfig.MAX_DIVINATION_DISTANCE, task.query.radius()));
		float divination = BeyonderUtil.getDivination(owner);
		double normalizedSkill = Math.min(1.0, Math.max(0.0, divination / Math.max(1.0f, DivinationConfig.MAX_DIVINATION_LEVEL)));
		double skillModifier = Math.max(0.25, 1.0 - (normalizedSkill * 0.65));
		double raw = radius * perBlock * skillModifier * focusTier.costMultiplier;
		int computed = (int) Math.round(raw);
		int minCost = Math.max(focusTier.channelMinCost, DivinationConfig.CHANNELING_SPIRITUALITY_MIN_COST);
		int maxCost = DivinationConfig.CHANNELING_SPIRITUALITY_MAX_COST <= 0 ? Integer.MAX_VALUE : Math.max(minCost, DivinationConfig.CHANNELING_SPIRITUALITY_MAX_COST);
		if (computed < minCost) computed = minCost;
		if (computed > maxCost) computed = maxCost;
		return computed;
	}

	private void refreshChannelingRibbon(ServerLevel level, ServerPlayer owner, DivinationSearchTask task, FocusTier focusTier) {
		if (task.state == DivinationSearchTask.State.CANCELLED) return;
		List<Vec3> path = buildChannelingPath(level, owner, task, task.initialLookDir);
		if (path.isEmpty()) return;

		float ownerDiv = BeyonderUtil.getDivination(owner);
		float ownerSkill = normalizedDivination(ownerDiv);
		float ownerAlpha = computeRibbonAlpha(ownerSkill, focusTier.visibilityMultiplier);
		float boostedOwnerAlpha = Math.min(1.0f, ownerAlpha + 0.16f);
		double ownerRandomness = computeRandomnessScale(ownerSkill);
		DivinationPathUpdateS2C ownerPkt = new DivinationPathUpdateS2C(task.taskId, task.taskId, GUIDANCE_RIBBON_COLOR, path, DivinationConfig.PATH_RIBBON_TTL, boostedOwnerAlpha, ownerSkill, false, 1.15f, 0.0, 0L, ownerRandomness);
		LOTMNetworkHandler.sendToPlayer(ownerPkt, owner);

		if (!DivinationConfig.CLIENTSIDE_ONLY) {
			for (ServerPlayer other : level.players()) {
				if (other.getUUID().equals(owner.getUUID())) continue;
				if (BeyonderUtil.areAllies(owner, other)) continue;
				float otherDiv = BeyonderUtil.getDivination(other);
				if (otherDiv < ownerDiv * 1.25f) continue;
				double diffRatio = (otherDiv - ownerDiv) / Math.max(1.0, DivinationConfig.MAX_DIVINATION_LEVEL);
				double factor = Mth.clamp(1.0 - diffRatio, 0.0, 1.0);
				double jitter = (1.0 - factor) * 2.0;
				var noisy = net.swimmingtuna.lotm.item.divination.DivinationUtils.applyNoiseToPolyline(path, jitter, task.taskId.getLeastSignificantBits() ^ other.getUUID().getMostSignificantBits());
				float watcherSkill = normalizedDivination(otherDiv);
				float watcherAlpha = computeRibbonAlpha(watcherSkill, 0.75f);
				float boostedWatcherAlpha = Math.min(1.0f, watcherAlpha + 0.08f);
				double watcherRandomness = computeRandomnessScale(watcherSkill);
				DivinationPathUpdateS2C pkt = new DivinationPathUpdateS2C(task.taskId, task.taskId, GUIDANCE_RIBBON_COLOR, noisy, DivinationConfig.PATH_RIBBON_TTL, boostedWatcherAlpha, watcherSkill, false, 1.05f, 0.0, 0L, watcherRandomness);
				LOTMNetworkHandler.sendToPlayer(pkt, other);
			}
		}
	}

	private List<Vec3> buildChannelingPath(ServerLevel level, ServerPlayer owner, DivinationSearchTask task, Vec3 baseForward) {
		Vec3 torsoAnchor = owner.position().add(0.0, owner.getBbHeight() * 0.55, 0.0);
		Vec3 forward = baseForward;
		if (!Double.isFinite(forward.lengthSqr()) || forward.lengthSqr() < 1.0e-4) {
			forward = new Vec3(0.0, 0.0, 1.0);
		}
		forward = forward.normalize();
		if (!Double.isFinite(forward.lengthSqr()) || forward.lengthSqr() < 1.0e-4) {
			forward = new Vec3(0.0, 1.0, 0.0);
		}
		Vec3 worldUp = new Vec3(0.0, 1.0, 0.0);
		Vec3 right = forward.cross(worldUp);
		if (!Double.isFinite(right.lengthSqr()) || right.lengthSqr() < 1.0e-4) {
			right = forward.cross(new Vec3(0.0, 1.0, 0.0));
		}
		if (!Double.isFinite(right.lengthSqr()) || right.lengthSqr() < 1.0e-4) {
			right = new Vec3(1.0, 0.0, 0.0);
		}
		right = right.normalize();
		Vec3 up = right.cross(forward).normalize();

		double maxLength = Math.max(2.5, Math.min(DivinationConfig.CHANNELING_RIBBON_MAX_LENGTH,
				task.query.radius() * DivinationConfig.CHANNELING_RIBBON_RANGE_FACTOR));
		Vec3 start = torsoAnchor.add(forward.scale(0.7));
		int segments = 8;
		double time = (level.getGameTime() * 0.07) + owner.getUUID().getLeastSignificantBits() * 0.0005;
		List<Vec3> points = new ArrayList<>(segments + 1);
		for (int i = 0; i <= segments; i++) {
			double progress = i / (double) segments;
			Vec3 along = forward.scale(maxLength * progress);
			double sway = Math.sin(time + progress * Math.PI * 1.6) * (1.0 - progress) * (maxLength * 0.18);
			double lift = Math.cos(time * 1.2 + progress * Math.PI) * (1.0 - progress) * (maxLength * 0.08);
			Vec3 offset = right.scale(sway).add(up.scale(lift));
			points.add(start.add(along).add(offset));
		}
		return points;
	}

	private float normalizedDivination(float rawDivination) {
		float max = Math.max(1.0f, DivinationConfig.MAX_DIVINATION_LEVEL);
		return Mth.clamp(rawDivination / max, 0.0f, 1.0f);
	}

	private static double computeSwayMagnitude(float normalizedSkill) {
		double[] tiers = DivinationConfig.DIVINATION_SWAY_LEVELS;
		if (tiers == null || tiers.length == 0) {
			return 0.0;
		}
		float clamped = Mth.clamp(normalizedSkill, 0.0f, 1.0f);
		if (tiers.length == 1) {
			return tiers[0];
		}
		double scaled = clamped * (tiers.length - 1);
		int idx = Mth.floor(scaled);
		int nextIdx = Math.min(tiers.length - 1, idx + 1);
		double t = scaled - idx;
		return Mth.lerp(t, tiers[idx], tiers[nextIdx]);
	}

	private static double computeInterferenceNoise(double rawDiff) {
		double max = Math.max(1.0, DivinationConfig.MAX_DIVINATION_LEVEL);
		return (rawDiff / max) * 8.0;
	}

		private static double computeRandomnessScale(float normalizedSkill) {
			return DivinationConfig.getRandomnessMagnitude(normalizedSkill);
		}

	private boolean shouldEmitDefenseMessage(UUID casterId, UUID defenderId, DefenseMedium medium, DefenseGate gate, long tick) {
		DefenseMessageStamp stamp = lastDefenseMessages.get(casterId);
		if (stamp != null
			&& Objects.equals(stamp.defenderId, defenderId)
			&& stamp.medium == medium
			&& stamp.gate == gate
			&& tick - stamp.tick < DEFENSE_MESSAGE_COOLDOWN_TICKS) {
			return false;
		}
		lastDefenseMessages.put(casterId, new DefenseMessageStamp(defenderId, medium, gate, tick));
		return true;
	}

	private boolean shouldEmitSequenceMessage(UUID casterId, String key, long tick) {
		if (key == null || key.isBlank()) {
			return false;
		}
		SequenceMessageStamp stamp = lastSequenceMessages.get(casterId);
		if (stamp != null && key.equals(stamp.key) && tick - stamp.tick < SEQUENCE_MESSAGE_COOLDOWN_TICKS) {
			return false;
		}
		lastSequenceMessages.put(casterId, new SequenceMessageStamp(key, tick));
		return true;
	}

	private boolean shouldEmitBreachMessage(UUID casterId, UUID defenderId, BlockPos pos, long tick) {
		BreachMessageStamp stamp = lastBreachMessages.get(casterId);
		if (stamp != null
			&& Objects.equals(stamp.defenderId, defenderId)
			&& Objects.equals(stamp.pos, pos)
			&& tick - stamp.tick < BREACH_MESSAGE_COOLDOWN_TICKS) {
			return false;
		}
		lastBreachMessages.put(casterId, new BreachMessageStamp(defenderId, pos, tick));
		return true;
	}

	private static void shiftLeadRibbonStart(List<Vec3> points, double offset) {
		if (points.size() < 2 || offset <= 1.0e-4) return;
		Vec3 first = points.get(0);
		Vec3 second = points.get(1);
		Vec3 delta = second.subtract(first);
		double distance = delta.length();
		if (distance < 1.0e-4) return;
		double clamped = Math.min(offset, distance * 0.95);
		Vec3 adjusted = first.add(delta.scale(clamped / distance));
		points.set(0, adjusted);
	}

	private float computeRibbonAlpha(float normalizedSkill, float visibilityFactor) {
		float base = 0.45f + normalizedSkill * 0.4f;
		float scaled = base * visibilityFactor;
		return Mth.clamp(scaled, 0.1f, 1.0f);
	}

	private boolean applyGuidanceUpkeep(ServerPlayer owner, GuidanceState state) {
		if (state.targetPos == null) return true;
		double perBlock = Math.max(0.0, DivinationConfig.CHANNELING_SPIRITUALITY_COST_PER_BLOCK);
		if (perBlock <= 0.0) return true;

		double distance = state.targetPos.distanceTo(owner.position());
		float ownerDiv = BeyonderUtil.getDivination(owner);
		double skill = normalizedDivination(ownerDiv);
		double skillModifier = Math.max(0.25, 1.0 - (skill * 0.6));
		double baseCost = distance * perBlock * skillModifier;
		int minCost = Math.max(1, DivinationConfig.CHANNELING_SPIRITUALITY_MIN_COST);
		int maxCost = DivinationConfig.CHANNELING_SPIRITUALITY_MAX_COST <= 0 ? Integer.MAX_VALUE : Math.max(minCost, DivinationConfig.CHANNELING_SPIRITUALITY_MAX_COST);
		baseCost = Math.max(minCost, Math.min(maxCost, baseCost));

		double period = Math.max(20.0, DivinationConfig.CHANNELING_RIBBON_REFRESH_TICKS);
		double perTick = baseCost / period;
		state.upkeepBuffer += perTick;
		int spend = (int) state.upkeepBuffer;
		if (spend <= 0) return true;
		state.upkeepBuffer -= spend;

		int available = BeyonderUtil.getSpirituality(owner);
		if (available < spend) {
			return false;
		}
		BeyonderUtil.useSpirituality(owner, spend);
		recordOwnerSpiritualitySpend(owner.getUUID(), spend);
		return true;
	}

	private void sendPathUpdate(ServerLevel level, UUID ownerId, DivinationSearchTask task) {
		var pObj = level.getPlayerByUUID(ownerId);
		if (!(pObj instanceof ServerPlayer player)) return;
		int currentWaypointCount = task.waypoints.size();
		int previousWaypointCount = lastWaypointCounts.getOrDefault(ownerId, -1);
		boolean waypointCountChanged = previousWaypointCount != currentWaypointCount;
		lastWaypointCounts.put(ownerId, currentWaypointCount);
		if (task.state == DivinationSearchTask.State.CHANNELING) {
			return;
		}

		boolean clientOnlyMode = DivinationConfig.CLIENTSIDE_ONLY;
		long gameTime = level.getGameTime();
		if (!shouldComputeRibbon(ownerId, gameTime)) {
			return;
		}

		RibbonBurstState burstState = getBurstState(ownerId);
		boolean burstActive = burstState.hasActiveBurst(gameTime);
		RibbonPathCacheResult pathResult = getOrBuildRibbonPoints(ownerId, task, burstActive || waypointCountChanged);
		List<Vec3> points = pathResult.points;
		if (points == null || points.size() < 2) {
			return;
		}

		// Compute local area anti-divination level (max among nearby non-allied players)
		double maxAnti = 0.0;
		if (!clientOnlyMode) {
			double interferenceRadiusSq = DivinationConfig.INTERFERENCE_RADIUS_BLOCKS * DivinationConfig.INTERFERENCE_RADIUS_BLOCKS;
			List<ServerPlayer> activePlayers = gatherActivePlayers(level);
			for (Vec3 p : points) {
				for (ServerPlayer other : activePlayers) {
					if (other.getUUID().equals(ownerId)) continue;
					if (BeyonderUtil.areAllies(player, other)) continue;
					double dx = other.getX() - p.x;
					double dy = other.getY() - p.y;
					double dz = other.getZ() - p.z;
					if (dx * dx + dy * dy + dz * dz <= interferenceRadiusSq) {
						maxAnti = Math.max(maxAnti, BeyonderUtil.getAntiDivination(other));
					}
				}
			}
		}

		float ownerDiv = BeyonderUtil.getDivination(player);
		float ownerSkill = normalizedDivination(ownerDiv);
		double ownerRandomness = computeRandomnessScale(ownerSkill);
		// rawDiff from nearby anti-diviners
		double rawDiff = Math.max(0.0, maxAnti - ownerDiv);
		double interferenceNoise = computeInterferenceNoise(rawDiff);
		recordOwnerInterference(ownerId, rawDiff, interferenceNoise);
		double baseMagnitude = computeSwayMagnitude(ownerSkill);
		double ownerNoiseMagnitude = Math.max(0.0, baseMagnitude + interferenceNoise);
		float ownerAlpha = computeRibbonAlpha(ownerSkill, 1.0f);
		float boostedOwnerAlpha = Math.min(1.0f, ownerAlpha + 0.18f);
		List<RibbonPayload> decoyPayloads = clientOnlyMode
			? Collections.emptyList()
			: pathResult.cache.getOrBuildDecoys(pathResult.signature,
				() -> generateDecoyRibbons(level, player, task, ownerSkill, ownerAlpha, ownerNoiseMagnitude, points, pathResult.signature));
		int decoysSent = decoyPayloads.size();
		Set<UUID> fullRecipients = new HashSet<>();
		Vec3 ribbonEnd = points.isEmpty() ? player.position() : points.get(points.size() - 1);
		Vec3 shareTarget = task.foundPos != null ? Vec3.atCenterOf(task.foundPos) : ribbonEnd;
		boolean observerTriggeredFlush = false;
		OwnerIdleState ownerIdleState = getOwnerIdleState(ownerId, gameTime);
		updateOwnerIdleMode(ownerId, ownerIdleState, gameTime);
		boolean ownerPacketSent = deliverOwnerRibbon(level, player, task, points, ownerSkill, boostedOwnerAlpha, ownerNoiseMagnitude, ownerRandomness, decoyPayloads, gameTime, ownerIdleState, false);

		// Server should avoid spawning many particles — client overlay draws the visual ribbon.
		// Keep server-side particle work minimal to avoid ticking overhead.

		// Also send to other players who should see the ribbon when networking is enabled
		int highDivRecipients = 0;
		int spiritVisionRecipients = 0;
		if (!clientOnlyMode) {
			for (ServerPlayer other : level.players()) {
				if (other.getUUID().equals(ownerId)) continue;
				if (BeyonderUtil.areAllies(player, other)) continue;
				float otherDiv = BeyonderUtil.getDivination(other);
				if (otherDiv >= ownerDiv * 1.25f) {
					startBurstSession(ownerId, other.getUUID(), gameTime);
					observerTriggeredFlush = true;
					float watcherSkill = normalizedDivination(otherDiv);
					float watcherAlpha = computeRibbonAlpha(watcherSkill, 0.7f);
					float boostedWatcherAlpha = Math.min(1.0f, watcherAlpha + 0.1f);
					double watcherBaseMagnitude = computeSwayMagnitude(watcherSkill);
					double watcherNoiseMagnitude = Math.max(0.0, Math.min(ownerNoiseMagnitude, watcherBaseMagnitude + interferenceNoise));
					long watcherSeed = task.taskId.getLeastSignificantBits() ^ other.getUUID().getMostSignificantBits();
					double watcherRandomness = computeRandomnessScale(watcherSkill);
					List<Vec3> watcherPayload = preparePayloadPoints(ownerId, other.getUUID(), points, ObserverBand.HIGH_DIVINER, gameTime);
					if (watcherPayload == null) continue;
					DivinationPathUpdateS2C pkt = new DivinationPathUpdateS2C(task.taskId, task.taskId, 0xFF2222, watcherPayload, DivinationConfig.PATH_RIBBON_TTL, boostedWatcherAlpha, watcherSkill, false, 1.05f, watcherNoiseMagnitude, watcherSeed, watcherRandomness);
					LOTMNetworkHandler.sendToPlayer(pkt, other);
					SpiritVisionHelper.handleObservation(player, other, 1.0 / 20.0);
					sendDecoyPayloads(decoyPayloads, other, ObserverBand.HIGH_DIVINER);
					fullRecipients.add(other.getUUID());
					highDivRecipients++;
				}
			}

			double shareRadius = Math.max(8.0, DivinationConfig.SPIRIT_VISION_SHARE_RADIUS);
			double shareRadiusSq = shareRadius * shareRadius;
			Vec3 shareAnchor = shareTarget != null ? shareTarget : ribbonEnd;
			if (shareAnchor != null && !spiritVisionSubscribers.isEmpty()) {
				for (UUID subscriberId : spiritVisionSubscribers) {
					if (subscriberId.equals(ownerId)) continue;
					var playerLookup = level.getPlayerByUUID(subscriberId);
					if (!(playerLookup instanceof ServerPlayer other)) continue;
					if (other.serverLevel() != level) continue;
					if (fullRecipients.contains(subscriberId)) continue;
					boolean allied = BeyonderUtil.areAllies(player, other);
					double distSq = other.position().distanceToSqr(shareAnchor);
					if (!allied && distSq > shareRadiusSq) continue;
					boolean allowShare = allied || shouldSendToObserver(ownerId, other, shareAnchor, points, gameTime);
					if (!allowShare) {
						continue;
					}
					startBurstSession(ownerId, subscriberId, gameTime);
					observerTriggeredFlush = true;
					float observerDiv = BeyonderUtil.getDivination(other);
					float observerSkill = normalizedDivination(observerDiv);
					float observerAlpha = computeRibbonAlpha(observerSkill, 0.55f);
					float boostedObserverAlpha = Math.min(1.0f, observerAlpha + 0.06f);
					double observerBaseMagnitude = computeSwayMagnitude(observerSkill);
					double observerNoiseMagnitude = Math.max(0.0, Math.min(ownerNoiseMagnitude, observerBaseMagnitude + interferenceNoise * 0.65));
					long observerSeed = task.taskId.getLeastSignificantBits() ^ other.getUUID().getLeastSignificantBits();
					double observerRandomness = computeRandomnessScale(observerSkill) * 0.85;
					List<Vec3> observerPayload = allied
						? preparePayloadPoints(ownerId, other.getUUID(), points, ObserverBand.SPIRIT_VISION, gameTime, true)
						: preparePayloadPoints(ownerId, other.getUUID(), points, ObserverBand.SPIRIT_VISION, gameTime);
					if (observerPayload == null) continue;
					DivinationPathUpdateS2C observerPacket = new DivinationPathUpdateS2C(task.taskId, task.taskId, 0xFF2222, observerPayload, DivinationConfig.PATH_RIBBON_TTL, boostedObserverAlpha, observerSkill, false, 0.95f, observerNoiseMagnitude, observerSeed, observerRandomness);
					LOTMNetworkHandler.sendToPlayer(observerPacket, other);
					sendDecoyPayloads(decoyPayloads, other, ObserverBand.SPIRIT_VISION);
					if (SpiritVisionHelper.isActive(other)) {
						SpiritVisionHelper.handleObservation(player, other, 1.0 / 20.0);
					}
					fullRecipients.add(subscriberId);
					spiritVisionRecipients++;
				}
			}
		}

		if (observerTriggeredFlush && !ownerPacketSent) {
			ownerPacketSent = deliverOwnerRibbon(level, player, task, points, ownerSkill, boostedOwnerAlpha, ownerNoiseMagnitude, ownerRandomness, decoyPayloads, gameTime, ownerIdleState, true);
		}

		if (LOTM.LOGGER.isDebugEnabled()) {
			Vec3 actualEnd = points.isEmpty() ? null : points.get(points.size() - 1);
			LOTM.LOGGER.debug("[Divination][PathUpdate] task={} owner={} type={} waypoints={} sway={} interference={} ownerNoise={}" +
				" antiMax={} ownerDiv={} decoys={} observers={} specters={} end={}",
				task.taskId,
				player.getScoreboardName(),
				task.query.type(),
				points.size(),
				String.format(Locale.ROOT, "%.3f", baseMagnitude),
				String.format(Locale.ROOT, "%.3f", interferenceNoise),
				String.format(Locale.ROOT, "%.3f", ownerNoiseMagnitude),
				String.format(Locale.ROOT, "%.2f", maxAnti),
				String.format(Locale.ROOT, "%.2f", ownerDiv),
				decoysSent,
				highDivRecipients,
				spiritVisionRecipients,
				formatVec3(actualEnd));
		}
	}

	private void sendResult(ServerLevel level, UUID ownerId, DivinationSearchTask task) {
		var pObj = level.getPlayerByUUID(ownerId);
		if (!(pObj instanceof ServerPlayer player)) return;
		int outlineEntityId = task.foundEntityId != null ? task.foundEntityId : -1;
		boolean clientOnlyMode = DivinationConfig.CLIENTSIDE_ONLY;

		// Compute local max anti near waypoints
		double maxAnti = 0.0;
		List<Vec3> points = task.waypoints.isEmpty() ? Collections.emptyList() : new ArrayList<>(task.waypoints);
		if (task.foundPos != null) points.add(Vec3.atCenterOf(task.foundPos));
		if (!clientOnlyMode) {
			double interferenceRadiusSq = DivinationConfig.INTERFERENCE_RADIUS_BLOCKS * DivinationConfig.INTERFERENCE_RADIUS_BLOCKS;
			List<ServerPlayer> activePlayers = gatherActivePlayers(level);
			for (Vec3 p : points) {
				for (ServerPlayer other : activePlayers) {
					if (other.getUUID().equals(ownerId)) continue;
					if (BeyonderUtil.areAllies(player, other)) continue;
					double dx = other.getX() - p.x;
					double dy = other.getY() - p.y;
					double dz = other.getZ() - p.z;
					if (dx * dx + dy * dy + dz * dz <= interferenceRadiusSq) {
						maxAnti = Math.max(maxAnti, BeyonderUtil.getAntiDivination(other));
					}
				}
			}
		}

		float ownerDiv = BeyonderUtil.getDivination(player);
		double rawDiff = Math.max(0.0, maxAnti - ownerDiv);
		boolean ratioAllowsCoords = maxAnti <= 0.0 || ownerDiv >= maxAnti * DivinationConfig.DIVINATION_COORD_ANNOUNCE_RATIO;
		boolean isSuccess = task.state == DivinationSearchTask.State.SUCCESS && task.foundPos != null;
		Vec3 precisePos = task.foundPos != null ? Vec3.atCenterOf(task.foundPos) : null;
		Vec3 reportingBasePos = precisePos;
		if (task.query.type() == DivinationTargetType.PLAYER && precisePos != null) {
			long coordSeed = task.taskId.getMostSignificantBits() ^ ownerId.getMostSignificantBits();
			reportingBasePos = computeReportedPlayerCoordinates(precisePos, coordSeed);
		}
		recentResults.put(ownerId, new TaskResultSummary(task.taskId, task.query.type(), task.state, precisePos, outlineEntityId, level.dimension()));

		double antiNoise = (rawDiff / Math.max(1, DIVINATION_MAX)) * 8.0;
		double skillNoise = 0.0;
		boolean enforceCoordinateFuzz = false;
		if (ownerDiv < DivinationConfig.COORD_FULL_PRECISION_LEVEL && ownerDiv >= DivinationConfig.DECOY_PURGE_LEVEL) {
			double deficit = DivinationConfig.COORD_FULL_PRECISION_LEVEL - ownerDiv;
			double span = Math.max(1.0, DivinationConfig.COORD_FULL_PRECISION_LEVEL - (double) DivinationConfig.DECOY_PURGE_LEVEL);
			double normalized = Math.min(1.0, Math.max(0.0, deficit / span));
			skillNoise = DivinationConfig.COORD_NOISE_MIN + (DivinationConfig.COORD_NOISE_MAX - DivinationConfig.COORD_NOISE_MIN) * normalized;
			enforceCoordinateFuzz = true;
		}
		double combinedNoise = antiNoise + skillNoise;
		Vec3 noisyOwnerPos = reportingBasePos == null ? null : net.swimmingtuna.lotm.item.divination.DivinationUtils.noisyPosition(reportingBasePos, combinedNoise, task.taskId.getMostSignificantBits());
		if (enforceCoordinateFuzz && noisyOwnerPos != null) {
			Random drift = new Random(task.taskId.getLeastSignificantBits());
			int axis = drift.nextInt(3);
			double bonus = (DivinationConfig.COORD_NOISE_MIN * 0.5) + drift.nextDouble() * Math.max(1.0, skillNoise);
			double sign = drift.nextBoolean() ? 1.0 : -1.0;
			if (axis == 0) noisyOwnerPos = noisyOwnerPos.add(sign * bonus, 0, 0);
			else if (axis == 1) noisyOwnerPos = noisyOwnerPos.add(0, sign * bonus * 0.5, 0);
			else noisyOwnerPos = noisyOwnerPos.add(0, 0, sign * bonus);
		}

		boolean announceCoordsOwner = isSuccess && ratioAllowsCoords && ownerDiv >= DivinationConfig.COORD_FULL_PRECISION_LEVEL;
		BlockPos packetPos = (!announceCoordsOwner || noisyOwnerPos == null) ? null : new BlockPos(Mth.floor(noisyOwnerPos.x), Mth.floor(noisyOwnerPos.y), Mth.floor(noisyOwnerPos.z));
		DivinationResultS2C pktOwner = new DivinationResultS2C(task.taskId, packetPos, outlineEntityId, announceCoordsOwner);
		LOTMNetworkHandler.sendToPlayer(pktOwner, player);

		if (isSuccess && announceCoordsOwner && packetPos != null) {
			player.sendSystemMessage(Component.literal("Divination complete: target at " + packetPos.getX() + ", " + packetPos.getY() + ", " + packetPos.getZ()).withStyle(ChatFormatting.GREEN));
		}

		if ((task.query.type() == DivinationTargetType.STRUCTURE || task.query.type() == DivinationTargetType.POI)) {
			String actual = precisePos == null ? "null" : String.format("%d,%d,%d", Mth.floor(precisePos.x), Mth.floor(precisePos.y), Mth.floor(precisePos.z));
			String reported = packetPos == null ? "null" : packetPos.getX() + "," + packetPos.getY() + "," + packetPos.getZ();
			LOTM.LOGGER.debug("Divination locate {} [{}]: /locate={} reported={} announce={}", task.query.type(), task.query.targetKey(), actual, reported, announceCoordsOwner);
		}

		if (isSuccess) {
			List<Component> flavor = new ArrayList<>();
			boolean strongAnti = rawDiff >= 6.0;
			boolean noticeableAnti = rawDiff >= 2.5;
			boolean shakySkill = skillNoise > 0.0;
			boolean severeSkill = skillNoise > (DivinationConfig.COORD_NOISE_MIN + DivinationConfig.COORD_NOISE_MAX) * 0.5;

			if (strongAnti && severeSkill) {
				flavor.add(Component.literal("You notice a powerful, yet hidden presence beyond the vision.").withStyle(ChatFormatting.RED));
			} else {
				if (strongAnti) flavor.add(Component.literal("Powerful countercurrents claw at the augury.").withStyle(ChatFormatting.DARK_RED));
				else if (noticeableAnti) flavor.add(Component.literal("You feel resistance tugging at the strands of fate.").withStyle(ChatFormatting.GOLD));

				if (severeSkill) flavor.add(Component.literal("The vision swims, threatening to slip from your grasp.").withStyle(ChatFormatting.YELLOW));
				else if (shakySkill) flavor.add(Component.literal("Details blur at the edges; more focus will sharpen them.").withStyle(ChatFormatting.GRAY));
			}

			if (flavor.isEmpty()) flavor.add(Component.literal("The guiding thread hums steady and sure.").withStyle(ChatFormatting.GREEN));
			for (Component line : flavor) player.sendSystemMessage(line);
		} else if (task.state == DivinationSearchTask.State.STOPPED_BY_INTERFERENCE) {
			player.sendSystemMessage(Component.literal("Interference instantly slashes through your focus, forcing the vision closed.").withStyle(ChatFormatting.RED));
		} else if (task.state == DivinationSearchTask.State.FAIL) {
			if (rawDiff > 0.0) player.sendSystemMessage(Component.literal("The vision scatters — sheer distance smothers your insight.").withStyle(ChatFormatting.RED));
			else player.sendSystemMessage(Component.literal("Your divination fades without finding a thread to follow.").withStyle(ChatFormatting.YELLOW));
		} else if (task.state == DivinationSearchTask.State.CANCELLED) {
			player.sendSystemMessage(Component.literal("The augury unravels as you release your focus.").withStyle(ChatFormatting.RED));
		}

		Set<UUID> resultRecipients = new HashSet<>();
		resultRecipients.add(ownerId);
		if (!clientOnlyMode) {
			Vec3 shareAnchor = precisePos != null ? precisePos : player.position();
			double shareRadius = Math.max(8.0, DivinationConfig.SPIRIT_VISION_SHARE_RADIUS);
			double shareRadiusSq = shareAnchor == null ? 0.0 : shareRadius * shareRadius;
			for (ServerPlayer other : level.players()) {
				if (other.getUUID().equals(ownerId)) continue;
				boolean allied = BeyonderUtil.areAllies(player, other);
				float otherDiv = BeyonderUtil.getDivination(other);
				boolean highDivWatcher = !allied && otherDiv >= ownerDiv * 1.25f;
				boolean spiritVisionActive = SpiritVisionHelper.isActive(other);
				boolean inShareRange = shareAnchor == null || other.position().distanceToSqr(shareAnchor) <= shareRadiusSq;
				boolean shouldShare = highDivWatcher || (spiritVisionActive && (allied || inShareRange));
				if (!shouldShare) {
					continue;
				}
				if (!resultRecipients.add(other.getUUID())) {
					continue;
				}
				boolean announceCoordsOther = isSuccess && ratioAllowsCoords && otherDiv >= DivinationConfig.COORD_FULL_PRECISION_LEVEL;
				double watcherSkillNoise = 0.0;
				if (otherDiv < DivinationConfig.COORD_FULL_PRECISION_LEVEL && otherDiv >= DivinationConfig.DECOY_PURGE_LEVEL) {
					double deficit = DivinationConfig.COORD_FULL_PRECISION_LEVEL - otherDiv;
					double span = Math.max(1.0, DivinationConfig.COORD_FULL_PRECISION_LEVEL - (double) DivinationConfig.DECOY_PURGE_LEVEL);
					double normalized = Math.min(1.0, Math.max(0.0, deficit / span));
					watcherSkillNoise = DivinationConfig.COORD_NOISE_MIN + (DivinationConfig.COORD_NOISE_MAX - DivinationConfig.COORD_NOISE_MIN) * normalized;
				}
				double factor = Math.max(0.0, 1.0 - ((otherDiv - ownerDiv) / Math.max(1, DIVINATION_MAX)));
				double mag = antiNoise * factor + watcherSkillNoise;
				Vec3 noisy = reportingBasePos == null ? null : net.swimmingtuna.lotm.item.divination.DivinationUtils.noisyPosition(reportingBasePos, mag, task.taskId.getLeastSignificantBits() ^ other.getUUID().getLeastSignificantBits());
				BlockPos otherPos = (!announceCoordsOther || noisy == null) ? null : new BlockPos(Mth.floor(noisy.x), Mth.floor(noisy.y), Mth.floor(noisy.z));
				DivinationResultS2C pkt = new DivinationResultS2C(task.taskId, otherPos, outlineEntityId, announceCoordsOther);
				LOTMNetworkHandler.sendToPlayer(pkt, other);
				if (spiritVisionActive) {
					SpiritVisionHelper.handleObservation(player, other, 1.0 / 20.0);
				}
			}
		}

		if (LOTM.LOGGER.isDebugEnabled()) {
			String packetReported = packetPos == null ? "null" : packetPos.getX() + "," + packetPos.getY() + "," + packetPos.getZ();
			LOTM.LOGGER.debug("[Divination][Result] task={} owner={} type={} success={} precise={} reportedVec={} reportedBlock={} antiMax={} ownerDiv={} antiNoise={} skillNoise={} combinedNoise={}",
				task.taskId,
				player.getScoreboardName(),
				task.query.type(),
				isSuccess,
				formatVec3(precisePos),
				formatVec3(noisyOwnerPos),
				packetReported,
				String.format(Locale.ROOT, "%.2f", maxAnti),
				String.format(Locale.ROOT, "%.2f", ownerDiv),
				String.format(Locale.ROOT, "%.3f", antiNoise),
				String.format(Locale.ROOT, "%.3f", skillNoise),
				String.format(Locale.ROOT, "%.3f", combinedNoise));
		}

		if (isSuccess && precisePos != null && isHoldingDivinationFocus(player)) {
			beginGuidance(level, player, task, precisePos, outlineEntityId);
		}
	}

	private void beginGuidance(ServerLevel level, ServerPlayer owner, DivinationSearchTask task, Vec3 targetPos, int outlineEntityId) {
		GuidanceState state = new GuidanceState(task.taskId, owner.getUUID(), level.dimension(), outlineEntityId);
		state.targetPos = targetPos;
		state.lastSentOwnerPos = owner.getEyePosition();
		state.lastSentTargetPos = targetPos;
		state.decoyLines = generateGuidanceDecoys(owner, targetPos, task.taskId);
		state.baseForward = task.initialLookDir;
		activeGuidance.put(owner.getUUID(), state);
		sendGuidanceRibbon(owner, state);
		owner.sendSystemMessage(Component.literal("You begin channeling the guiding thread toward the target.").withStyle(ChatFormatting.AQUA));
	}

	private List<DecoyLine> generateGuidanceDecoys(ServerPlayer owner, Vec3 targetPos, UUID taskId) {
		float ownerDiv = BeyonderUtil.getDivination(owner);
		if (ownerDiv >= DivinationConfig.DECOY_PURGE_LEVEL) return Collections.emptyList();
		FocusTier focusTier = resolveFocusTier(owner);
		int maxDecoys = focusTier.hasTrueFocus ? 2 : 5;
		if (maxDecoys <= 0) return Collections.emptyList();

		double deficit = Math.max(0.0, DivinationConfig.DECOY_PURGE_LEVEL - ownerDiv);
		double span = Math.max(1.0, DivinationConfig.DECOY_PURGE_LEVEL);
		double chance = span <= 0.0 ? 0.0 : Mth.clamp(deficit / span, 0.0, 1.0);
		if (chance <= 0.0) return Collections.emptyList();

		RandomSource random = RandomSource.create(taskId.getLeastSignificantBits() ^ owner.getUUID().getMostSignificantBits());
		List<DecoyLine> lines = new ArrayList<>();
		for (int i = 0; i < maxDecoys; i++) {
			if (random.nextDouble() > chance) continue;
			double angle = random.nextDouble() * Math.PI * 2.0;
			double radiusFactor = 0.2 + random.nextDouble() * 0.8;
			double verticalFactor = (random.nextDouble() * 2.0 - 1.0) * 0.25;
			UUID ribbonId = deriveDecoyId(taskId, 200 + i);
			lines.add(new DecoyLine(ribbonId, angle, radiusFactor, verticalFactor));
		}

		if (lines.isEmpty() && chance > 0.4) {
			double angle = random.nextDouble() * Math.PI * 2.0;
			double radiusFactor = 0.3 + random.nextDouble() * 0.6;
			double verticalFactor = (random.nextDouble() * 2.0 - 1.0) * 0.2;
			UUID ribbonId = deriveDecoyId(taskId, 400);
			lines.add(new DecoyLine(ribbonId, angle, radiusFactor, verticalFactor));
		}

		return lines;
	}

	private void tickGuidance(ServerLevel level) {
		if (activeGuidance.isEmpty()) return;

		Iterator<Map.Entry<UUID, GuidanceState>> it = activeGuidance.entrySet().iterator();
		while (it.hasNext()) {
			GuidanceState state = it.next().getValue();
			ServerPlayer owner = level.getServer().getPlayerList().getPlayer(state.ownerId);
			if (owner == null) {
				it.remove();
				continue;
			}

			ServerLevel ownerLevel = owner.serverLevel();
			if (!ownerLevel.dimension().equals(state.dimension)) {
				owner.sendSystemMessage(Component.literal("The guiding vision cannot reach across realms and fades.").withStyle(ChatFormatting.RED));
				it.remove();
				continue;
			}

			if (!isHoldingDivinationFocus(owner)) {
				owner.sendSystemMessage(Component.literal("The guiding thread snaps as your focus drifts.").withStyle(ChatFormatting.RED));
				it.remove();
				continue;
			}

			if (!applyGuidanceUpkeep(owner, state)) {
				it.remove();
				continue;
			}

			Vec3 target = resolveGuidanceTarget(owner, state);
			if (target == null) {
				it.remove();
				continue;
			}

			FocusTier focusTier = resolveFocusTier(owner);
			Vec3 fallback = state.baseForward;
			if (DivinationConfig.SPIRIT_VISION_CHANNEL_PARTICLES) {
				spawnChannelingThreads(ownerLevel, owner, target, fallback, fallback, false, focusTier);
			}

			state.ticksSincePacket++;
			state.ticksSinceReevaluation++;

			boolean reevaluateNow = DivinationConfig.CHANNEL_REEVALUATE_INTERVAL_TICKS > 0
					&& state.ticksSinceReevaluation >= DivinationConfig.CHANNEL_REEVALUATE_INTERVAL_TICKS;
			if (reevaluateNow) {
				if (!reevaluateGuidance(state, owner)) {
					it.remove();
					continue;
				}
				state.ticksSinceReevaluation = 0;
				target = state.targetPos == null ? target : state.targetPos;
			}

			Vec3 ownerEye = owner.getEyePosition();
			Vec3 currentTarget = state.targetPos == null ? ownerEye : state.targetPos;
			boolean ownerMoved = state.lastSentOwnerPos == null || state.lastSentOwnerPos.distanceToSqr(ownerEye) > 0.25;
			boolean targetMoved = state.lastSentTargetPos == null || state.lastSentTargetPos.distanceToSqr(currentTarget) > 0.25;
			boolean timeElapsed = state.ticksSincePacket >= Math.max(1, DivinationConfig.CHANNELING_RIBBON_REFRESH_TICKS);

			if (ownerMoved || targetMoved || timeElapsed) {
				sendGuidanceRibbon(owner, state);
			}
		}
	}

	private void tickDebugDivination(ServerLevel level) {
		if (!DivinationConfig.DIVINATION_DEBUG && debugDivinationStates.isEmpty()) {
			return;
		}
		Set<UUID> seen = new HashSet<>();
		if (DivinationConfig.DIVINATION_DEBUG) {
			List<LivingEntity> markers = findDebugDivinationEntities(level);
			for (LivingEntity marker : markers) {
				seen.add(marker.getUUID());
				List<ServerPlayer> watchers = collectDebugObservers(level, marker.position());
				if (watchers.isEmpty()) {
					continue;
				}
				DebugDivinationState state = debugDivinationStates.computeIfAbsent(marker.getUUID(), id -> new DebugDivinationState());
				state.dimension = level.dimension();
				Vec3 anchor = marker.position();
				long now = level.getGameTime();
				long interval = Math.max(1, DivinationConfig.SPIRIT_VISION_RIBBON_SPECTATOR_INTERVAL_TICKS);
				boolean moved = state.lastAnchor == null || state.lastAnchor.distanceToSqr(anchor) > 0.25;
				if (!moved && state.lastSentTick != Long.MIN_VALUE && now - state.lastSentTick < interval) {
					continue;
				}
				List<Vec3> path = buildDebugRibbonPath(marker);
				if (path.isEmpty()) {
					continue;
				}
				sendDebugRibbon(marker, watchers, path);
				state.lastSentTick = now;
				state.lastAnchor = anchor;
			}
		}
		cleanupDebugDivinationStates(level, seen);
	}

	private List<LivingEntity> findDebugDivinationEntities(ServerLevel level) {
		String token = DivinationConfig.DEBUG_DIVINATION_ENTITY_NAME;
		if (token == null || token.isBlank()) {
			return Collections.emptyList();
		}
		String normalized = token.trim();
		ResourceLocation requiredType = parseResourceLocation(DivinationConfig.DEBUG_DIVINATION_SKILL_ID);
		List<LivingEntity> matches = new ArrayList<>();
		for (Entity entity : level.getAllEntities()) {
			if (!(entity instanceof LivingEntity living)) continue;
			if (living instanceof ServerPlayer) continue;
			if (!living.isAlive()) continue;
			if (!hasMatchingName(living, normalized)) continue;
			if (requiredType != null) {
				ResourceLocation entityKey = ForgeRegistries.ENTITY_TYPES.getKey(living.getType());
				if (entityKey == null || !entityKey.equals(requiredType)) continue;
			}
			matches.add(living);
		}
		return matches;
	}

	private boolean hasMatchingName(LivingEntity entity, String token) {
		Component name = entity.getCustomName();
		if (name == null) {
			return false;
		}
		return token.equalsIgnoreCase(name.getString().trim());
	}

	@Nullable
	private ResourceLocation parseResourceLocation(String raw) {
		if (raw == null || raw.isBlank()) {
			return null;
		}
		return ResourceLocation.tryParse(raw.trim());
	}

	private List<ServerPlayer> collectDebugObservers(ServerLevel level, Vec3 anchor) {
		if (anchor == null) {
			return Collections.emptyList();
		}
		double shareRadius = Math.max(8.0, DivinationConfig.SPIRIT_VISION_SHARE_RADIUS);
		double shareRadiusSq = shareRadius * shareRadius;
		List<ServerPlayer> watchers = new ArrayList<>();
		for (ServerPlayer player : level.players()) {
			if (!SpiritVisionHelper.isActive(player)) continue;
			double distSq = player.position().distanceToSqr(anchor);
			if (distSq > shareRadiusSq) continue;
			watchers.add(player);
		}
		return watchers;
	}

	private List<Vec3> buildDebugRibbonPath(LivingEntity marker) {
		Vec3 anchor = marker.position().add(0.0, marker.getBbHeight() * 0.6, 0.0);
		Vec3 direction = marker.getLookAngle();
		if (!Double.isFinite(direction.lengthSqr()) || direction.lengthSqr() < 1.0e-4) {
			direction = new Vec3(0.0, 0.0, 1.0);
		} else {
			direction = direction.normalize();
		}
		double scale = Math.max(1.0, DivinationConfig.DIVINATION_DISTANCE_MODIFIER * 0.25);
		double length = Math.max(4.0, DivinationConfig.DEBUG_DIVINATION_SKILL_DIVINATION * scale);
		length = Math.min(length, DivinationConfig.MAX_DIVINATION_DISTANCE);
		Vec3 end = anchor.add(direction.scale(length));
		return buildGuidanceCurve(anchor, end, marker.getUUID().getLeastSignificantBits(), 0.85);
	}

	private void sendDebugRibbon(LivingEntity marker, List<ServerPlayer> watchers, List<Vec3> path) {
		if (watchers.isEmpty() || path.isEmpty()) {
			return;
		}
		float divination = Math.max(1.0f, DivinationConfig.DEBUG_DIVINATION_SKILL_DIVINATION);
		float skillNorm = normalizedDivination(divination);
		float alpha = computeRibbonAlpha(skillNorm, 0.75f);
		float boostedAlpha = Math.min(1.0f, alpha + 0.1f);
		double noise = computeSwayMagnitude(skillNorm);
		double randomness = computeRandomnessScale(skillNorm);
		long seed = marker.getUUID().getLeastSignificantBits() ^ marker.getId();
		DivinationPathUpdateS2C packet = new DivinationPathUpdateS2C(marker.getUUID(), marker.getUUID(), DEBUG_DIVINATION_COLOR, path, DivinationConfig.PATH_RIBBON_TTL, boostedAlpha, skillNorm, false, 1.1f, noise, seed, randomness);
		for (ServerPlayer watcher : watchers) {
			LOTMNetworkHandler.sendToPlayer(packet, watcher);
		}
	}

	private void cleanupDebugDivinationStates(ServerLevel level, Set<UUID> seen) {
		if (debugDivinationStates.isEmpty()) {
			return;
		}
		ResourceKey<Level> dimension = level.dimension();
		Set<UUID> guard = seen == null ? Collections.emptySet() : seen;
		debugDivinationStates.entrySet().removeIf(entry -> {
			DebugDivinationState state = entry.getValue();
			if (state.dimension != null && !state.dimension.equals(dimension)) {
				return false;
			}
			return !guard.contains(entry.getKey());
		});
	}

	@Nullable
	private Vec3 resolveGuidanceTarget(ServerPlayer owner, GuidanceState state) {
		if (state.entityTarget) {
			Entity tracked = owner.serverLevel().getEntity(state.outlineEntityId);
			if (tracked == null || !tracked.isAlive()) {
				owner.sendSystemMessage(Component.literal("The target slips free of your augury, and the guidance unravels.").withStyle(ChatFormatting.RED));
				return null;
			}
			Vec3 target = tracked.position().add(0.0, tracked.getBbHeight() * 0.65, 0.0);
			state.targetPos = target;
			return target;
		}

		if (state.targetPos == null) {
			Vec3 fallback = owner.getEyePosition();
			state.targetPos = fallback;
			return fallback;
		}

		return state.targetPos;
	}

	private boolean reevaluateGuidance(GuidanceState state, ServerPlayer owner) {
		return resolveGuidanceTarget(owner, state) != null;
	}

	private void sendGuidanceRibbon(ServerPlayer owner, GuidanceState state) {
		FocusTier focusTier = resolveFocusTier(owner);
		state.ticksSincePacket = 0;

		Vec3 eye = owner.getEyePosition();
		Vec3 target = state.targetPos == null ? eye : state.targetPos;
		long ownerSeed = state.taskId.getMostSignificantBits() ^ owner.getUUID().getLeastSignificantBits();
		List<Vec3> path = buildGuidanceCurve(eye, target, ownerSeed, 1.0);

		float ownerDiv = BeyonderUtil.getDivination(owner);
		float ownerSkill = normalizedDivination(ownerDiv);
		float ownerAlphaBase = computeRibbonAlpha(ownerSkill, focusTier.visibilityMultiplier);
		float boostedOwnerAlpha = Math.min(1.0f, ownerAlphaBase + 0.3f);
		float ownerThickness = focusTier.hasTrueFocus ? 1.8f : 2.3f;
		double ownerRandomness = computeRandomnessScale(ownerSkill);
		DivinationPathUpdateS2C pktOwner = new DivinationPathUpdateS2C(state.taskId, state.taskId, GUIDANCE_RIBBON_COLOR, path, DivinationConfig.PATH_RIBBON_TTL, boostedOwnerAlpha, ownerSkill, false, ownerThickness, 0.0, 0L, ownerRandomness);
		LOTMNetworkHandler.sendToPlayer(pktOwner, owner);

		state.lastSentOwnerPos = eye;
		state.lastSentTargetPos = target;

		sendGuidanceDecoys(owner, state, focusTier, ownerSkill, boostedOwnerAlpha);

		ServerLevel ownerLevel = owner.serverLevel();
		if (!DivinationConfig.CLIENTSIDE_ONLY) {
			for (ServerPlayer other : ownerLevel.players()) {
				if (other.getUUID().equals(owner.getUUID())) continue;
				if (BeyonderUtil.areAllies(owner, other)) continue;
				float otherDiv = BeyonderUtil.getDivination(other);
				if (otherDiv < ownerDiv * 1.25f) continue;

				float watcherSkill = normalizedDivination(otherDiv);
				double diffRatio = (otherDiv - ownerDiv) / Math.max(1.0, DivinationConfig.MAX_DIVINATION_LEVEL);
				double factor = Mth.clamp(1.0 - diffRatio, 0.0, 1.0);

				Vec3 watcherTarget = target;
				if (factor < 1.0) {
					double jitter = (1.0 - factor) * DivinationConfig.COORD_NOISE_MAX;
					long noiseSeed = state.taskId.getLeastSignificantBits() ^ other.getUUID().getMostSignificantBits();
					watcherTarget = net.swimmingtuna.lotm.item.divination.DivinationUtils.noisyPosition(target, jitter, noiseSeed);
				}

				long watcherSeed = state.taskId.getLeastSignificantBits() ^ other.getUUID().getLeastSignificantBits();
				double wobble = 0.6 + (1.0 - factor) * 0.6;
				List<Vec3> watcherPath = buildGuidanceCurve(eye, watcherTarget, watcherSeed, wobble);

				float watcherAlphaBase = computeRibbonAlpha(watcherSkill, 0.75f);
				float watcherAlpha = Math.min(1.0f, watcherAlphaBase + 0.08f);
				double watcherRandomness = computeRandomnessScale(watcherSkill);
				DivinationPathUpdateS2C pkt = new DivinationPathUpdateS2C(state.taskId, state.taskId, GUIDANCE_RIBBON_COLOR, watcherPath, DivinationConfig.PATH_RIBBON_TTL, watcherAlpha, watcherSkill, false, 1.05f, 0.0, 0L, watcherRandomness);
				LOTMNetworkHandler.sendToPlayer(pkt, other);
			}
		}
	}

	private void sendGuidanceDecoys(ServerPlayer owner, GuidanceState state, FocusTier focusTier, float ownerSkill, float ownerAlpha) {
		float ownerDiv = BeyonderUtil.getDivination(owner);
		if (ownerDiv >= DivinationConfig.DECOY_PURGE_LEVEL) return;
		if (state.decoyLines == null || state.decoyLines.isEmpty()) return;

		Vec3 eye = owner.getEyePosition();
		Vec3 target = state.targetPos == null ? eye : state.targetPos;
		double distance = Math.max(1.0, eye.distanceTo(target));

		float baseThickness = focusTier.hasTrueFocus ? 1.9f : 2.4f;
		float baseAlpha = Math.min(1.0f, Math.max(0.25f, ownerAlpha * 0.85f));

		for (DecoyLine line : state.decoyLines) {
			RandomSource random = RandomSource.create(line.ribbonId.getMostSignificantBits() ^ line.ribbonId.getLeastSignificantBits());
			float thickness = baseThickness * (0.85f + random.nextFloat() * 0.35f);
			float alpha = Math.min(1.0f, baseAlpha * (0.8f + random.nextFloat() * 0.4f));
			double wobble = 0.75 + random.nextDouble() * 0.65;
			Vec3 fakeTarget = computeDecoyDestination(owner, line, distance);
			List<Vec3> decoyPath = buildGuidanceCurve(eye, fakeTarget, line.ribbonId.getLeastSignificantBits(), wobble);
			double decoyRandomness = Math.min(3.0, computeRandomnessScale(ownerSkill) * (0.9 + random.nextDouble() * 0.2));
			DivinationPathUpdateS2C decoyPkt = new DivinationPathUpdateS2C(line.ribbonId, state.taskId, GUIDANCE_RIBBON_COLOR, decoyPath, DivinationConfig.PATH_RIBBON_TTL, alpha, ownerSkill, true, thickness, 0.0, 0L, decoyRandomness);
			LOTMNetworkHandler.sendToPlayer(decoyPkt, owner);
		}
	}

	private Vec3 computeDecoyDestination(ServerPlayer owner, DecoyLine line, double distance) {
		double radius = distance * Mth.clamp(line.radiusFactor, 0.05, 1.0);
		double yOffset = distance * line.verticalFactor;
		double minY = owner.level().getMinBuildHeight();
		double maxY = owner.level().getMaxBuildHeight();
		double x = owner.getX() + Math.cos(line.angle) * radius;
		double z = owner.getZ() + Math.sin(line.angle) * radius;
		double y = Mth.clamp(owner.getY() + yOffset, minY, maxY);
		return new Vec3(x, y, z);
	}

	private List<Vec3> buildGuidanceCurve(Vec3 start, Vec3 end, long seed, double wobbleScale) {
		Vec3 delta = end.subtract(start);
		double length = delta.length();
		if (!Double.isFinite(length) || length < 1.0e-3) {
			return java.util.List.of(start, end);
		}
		Vec3 forward = delta.normalize();
		Vec3 up = new Vec3(0.0, 1.0, 0.0);
		Vec3 right = forward.cross(up);
		if (!Double.isFinite(right.lengthSqr()) || right.lengthSqr() < 1.0e-4) {
			right = new Vec3(1.0, 0.0, 0.0);
		}
		right = right.normalize();
		up = right.cross(forward);
		if (!Double.isFinite(up.lengthSqr()) || up.lengthSqr() < 1.0e-4) {
			up = new Vec3(0.0, 1.0, 0.0);
		}
		up = up.normalize();

		int segments = Math.max(10, (int) Math.min(28, length * 0.5 + 12));
		List<Vec3> points = new ArrayList<>(segments + 1);
		RandomSource random = RandomSource.create(seed ^ Double.doubleToLongBits(length));
		double basePhase = random.nextDouble() * Math.PI * 2.0;

		for (int i = 0; i <= segments; i++) {
			double t = i / (double) segments;
			double eased = Math.sin(t * Math.PI * 0.5);
			Vec3 along = forward.scale(length * eased);

			double fade = 1.0 - t;
			double wobble = wobbleScale * (0.45 + random.nextDouble() * 0.55);
			double swirl = Math.sin(basePhase + t * Math.PI * 2.4 + i * 0.18) * wobble * fade * length * 0.08;
			double wave = Math.cos(basePhase * 0.9 + t * Math.PI * 2.1 + i * 0.11) * wobble * fade * length * 0.05;
			double lift = Math.sin(basePhase * 1.6 + t * Math.PI * 1.8 + i * 0.07) * wobble * fade * length * 0.04;

			Vec3 offset = right.scale(swirl).add(up.scale(lift));
			Vec3 forwardDrift = forward.scale(Math.sin(basePhase * 0.5 + t * Math.PI * 3.0 + i * 0.05) * wobble * fade * 0.04 * length);
			Vec3 point = start.add(along).add(offset).add(forwardDrift);

			if (i == 0) point = start;
			if (i == segments) point = end;
			points.add(point);
		}

		return points;
	}

	private void spawnChannelingThreads(ServerLevel level, ServerPlayer owner, @Nullable Vec3 pointerTarget, @Nullable Vec3 fallbackDirection, Vec3 baseForward, boolean resolved, FocusTier focusTier) {
			long gameTime = level.getGameTime();
			float divination = BeyonderUtil.getDivination(owner);
			double baseBrightness = computeThreadBrightness(gameTime, owner, divination);
			double pulseSpeed = 0.11 + Math.min(0.05, divination * 0.0015);
			double phase = (gameTime * pulseSpeed) + owner.getUUID().hashCode() * 0.03125;
			double heartbeat = (Math.sin(phase * 0.78 + owner.tickCount * 0.1) * 0.5) + 0.5;
			double brightnessScale = Math.max(0.1, focusTier.visibilityMultiplier);
			float skillNorm = normalizedDivination(divination);
			double randomness = Mth.clamp(1.0 - skillNorm + (focusTier.hasTrueFocus ? 0.0 : 0.2), 0.0, 1.35);

			Vec3 pointerDir = computePointerDirection(owner, pointerTarget, fallbackDirection);
			double pointerDistance = pointerTarget == null ? 4.0 : owner.position().distanceTo(pointerTarget);
			pointerDistance = Mth.clamp(pointerDistance, 1.5, 48.0);
			double pointerLength = Math.min(7.0, 1.6 + pointerDistance * 0.65);
			if (!focusTier.hasTrueFocus) pointerLength = Math.max(2.6, pointerLength * 0.85);

			if (!DivinationConfig.SPIRIT_VISION_CHANNEL_PARTICLES) {
				return;
			}

			if (!resolved) {
				spawnFateStrands(level, owner, phase, baseBrightness, heartbeat, randomness, brightnessScale, focusTier, baseForward);
			}

			spawnLeadThread(level, owner, pointerDir, baseBrightness, heartbeat, randomness, brightnessScale, focusTier, pointerLength);
			spawnAmbientWisps(level, owner, baseBrightness, heartbeat, divination, pointerDir, baseForward, focusTier, randomness, resolved);
		}

		public void registerSpiritVision(ServerPlayer player) {
			if (player == null) return;
			if (DivinationConfig.CLIENTSIDE_ONLY) return;
			spiritVisionSubscribers.add(player.getUUID());
		}

		public void unregisterSpiritVision(UUID playerId) {
			if (playerId == null) return;
			spiritVisionSubscribers.remove(playerId);
			dropObserverFromCaches(playerId);
			dropObserverFromBurst(playerId);
			dropObserverFromLineTests(playerId);
		}

		private List<Vec3> preparePayloadPoints(UUID ownerId, UUID recipientId, List<Vec3> basePoints, ObserverBand band, long currentTick) {
			return preparePayloadPoints(ownerId, recipientId, basePoints, band, currentTick, false);
		}

		private List<Vec3> preparePayloadPoints(UUID ownerId, UUID recipientId, List<Vec3> basePoints, ObserverBand band, long currentTick, boolean forceSend) {
			if (basePoints == null || basePoints.isEmpty()) {
				return basePoints;
			}
			if (!DivinationConfig.SPIRIT_VISION_RIBBON_OPTIMIZATIONS) {
				return basePoints;
			}
			RibbonDeliveryState state = ribbonDeliveryStates.computeIfAbsent(ownerId, id -> new RibbonDeliveryState());
			ObserverRibbonCache cache = band == ObserverBand.OWNER ? state.ownerCache : state.getCache(recipientId);
			boolean changed = cache.hasChanged(basePoints);
			if (!forceSend && !changed) {
				int interval = Math.max(0, getIntervalTicks(band));
				if (interval > 0 && cache.lastSentTick != Long.MIN_VALUE && currentTick - cache.lastSentTick < interval) {
					return null;
				}
			}
			cache.record(basePoints, currentTick);
			return applyObserverLOD(basePoints, band);
		}

		private List<Vec3> applyObserverLOD(List<Vec3> points, ObserverBand band) {
			if (points == null) return null;
			if (!DivinationConfig.SPIRIT_VISION_RIBBON_OPTIMIZATIONS) return points;
			if (!DivinationConfig.SPIRIT_VISION_RIBBON_LOD_ENABLED) return points;
			if (!band.allowLod()) return points;
			int stride = Math.max(1, DivinationConfig.SPIRIT_VISION_RIBBON_LOD_STRIDE);
			int minPoints = Math.max(2, DivinationConfig.SPIRIT_VISION_RIBBON_LOD_MIN_POINTS);
			if (stride <= 1 || points.size() <= minPoints) {
				return points;
			}
			List<Vec3> reduced = new ArrayList<>();
			int lastIndex = points.size() - 1;
			for (int i = 0; i < points.size(); i++) {
				if (i == 0 || i == lastIndex) {
					reduced.add(points.get(i));
					continue;
				}
				if ((i % stride) == 0) {
					reduced.add(points.get(i));
				}
			}
			return reduced.isEmpty() ? points : reduced;
		}

		private static long computeTailHash(List<Vec3> points) {
			if (points == null || points.isEmpty()) {
				return 0L;
			}
			Vec3 tail = points.get(points.size() - 1);
			long hash = Double.doubleToLongBits(tail.x);
			hash = hash * 31 + Double.doubleToLongBits(tail.y);
			hash = hash * 31 + Double.doubleToLongBits(tail.z);
			hash = hash * 31 + points.size();
			return hash;
		}

		private int getIntervalTicks(ObserverBand band) {
			if (!DivinationConfig.SPIRIT_VISION_RIBBON_OPTIMIZATIONS) {
				return 0;
			}
			return switch (band) {
				case OWNER -> Math.max(0, DivinationConfig.SPIRIT_VISION_RIBBON_OWNER_INTERVAL_TICKS);
				case HIGH_DIVINER -> Math.max(0, DivinationConfig.SPIRIT_VISION_RIBBON_OBSERVER_INTERVAL_TICKS);
				case SPIRIT_VISION -> Math.max(0, DivinationConfig.SPIRIT_VISION_RIBBON_SPECTATOR_INTERVAL_TICKS);
			};
		}

		private void sendDecoyPayloads(List<RibbonPayload> decoys, ServerPlayer recipient, ObserverBand band) {
			if (decoys == null || decoys.isEmpty()) return;
			for (RibbonPayload payload : decoys) {
				List<Vec3> lodPath = applyObserverLOD(payload.path, band);
				DivinationPathUpdateS2C pkt = payload.toPacket(lodPath == null ? payload.path : lodPath);
				LOTMNetworkHandler.sendToPlayer(pkt, recipient);
			}
		}

		private void dropObserverFromCaches(UUID observerId) {
			if (observerId == null || ribbonDeliveryStates.isEmpty()) return;
			for (RibbonDeliveryState state : ribbonDeliveryStates.values()) {
				state.observerCaches.remove(observerId);
			}
		}

		private void dropObserverFromBurst(UUID observerId) {
			if (observerId == null || ribbonBurstStates.isEmpty()) return;
			for (RibbonBurstState state : ribbonBurstStates.values()) {
				state.observerBurstExpirations.remove(observerId);
			}
		}

		private void dropObserverFromLineTests(UUID observerId) {
			if (observerId == null || lineTestCaches.isEmpty()) return;
			for (Map<UUID, LineTestCache> cacheMap : lineTestCaches.values()) {
				cacheMap.remove(observerId);
			}
		}

		private RibbonBurstState getBurstState(UUID ownerId) {
			return ribbonBurstStates.computeIfAbsent(ownerId, id -> new RibbonBurstState());
		}

		private LineTestCache getLineTestCache(UUID ownerId, UUID observerId) {
			return lineTestCaches
				.computeIfAbsent(ownerId, id -> new HashMap<>())
				.computeIfAbsent(observerId, id -> new LineTestCache());
		}

		private boolean shouldComputeRibbon(UUID ownerId, long gameTime) {
			if (!DivinationConfig.SPIRIT_VISION_RIBBON_BURSTING) {
				RibbonBurstState state = getBurstState(ownerId);
				state.lastComputedTick = gameTime;
				return true;
			}
			RibbonBurstState state = getBurstState(ownerId);
			state.prune(gameTime);
			if (state.hasActiveBurst(gameTime)) {
				state.lastComputedTick = gameTime;
				return true;
			}
			long idleInterval = Math.max(1, DivinationConfig.SPIRIT_VISION_RIBBON_IDLE_INTERVAL_TICKS);
			if (state.lastComputedTick != Long.MIN_VALUE && gameTime - state.lastComputedTick < idleInterval) {
				return false;
			}
			state.lastComputedTick = gameTime;
			return true;
		}

		private void startBurstSession(UUID ownerId, @Nullable UUID observerId, long gameTime) {
			if (!DivinationConfig.SPIRIT_VISION_RIBBON_BURSTING) return;
			long duration = Math.max(1, DivinationConfig.SPIRIT_VISION_RIBBON_BURST_DURATION_TICKS);
			RibbonBurstState state = getBurstState(ownerId);
			state.activateOwner(gameTime, duration);
			if (observerId != null) {
				state.activateObserver(observerId, gameTime, duration);
				requestOwnerFlush(ownerId);
			}
		}

		private OwnerIdleState getOwnerIdleState(UUID ownerId, long currentTick) {
			OwnerIdleState state = ownerIdleStates.computeIfAbsent(ownerId, id -> new OwnerIdleState());
			if (state.lastOwnerRequestTick == Long.MIN_VALUE) {
				state.lastOwnerRequestTick = currentTick;
			}
			return state;
		}

		private void requestOwnerFlush(UUID ownerId) {
			OwnerIdleState state = ownerIdleStates.get(ownerId);
			if (state != null) {
				state.forceFlush = true;
				state.idleModeActive = false;
			}
		}

		private boolean updateOwnerIdleMode(UUID ownerId, OwnerIdleState state, long gameTime) {
			if (state == null) return false;
			RibbonBurstState burstState = getBurstState(ownerId);
			burstState.prune(gameTime);
			boolean observerBurstActive = DivinationConfig.SPIRIT_VISION_RIBBON_BURSTING && burstState.hasActiveObserverBurst(gameTime);
			if (observerBurstActive) {
				state.idleModeActive = false;
				resetOwnerTelemetry(ownerId);
				return false;
			}
			boolean recentlyRequested = state.lastOwnerRequestTick != Long.MIN_VALUE && (gameTime - state.lastOwnerRequestTick) <= OWNER_ACTIVITY_WINDOW_TICKS;
			boolean idle = !recentlyRequested;
			state.idleModeActive = idle;
			if (!idle) {
				resetOwnerTelemetry(ownerId);
			}
			return idle;
		}

		private OwnerIdleAccumulator getOwnerAccumulator(UUID ownerId) {
			return ownerIdleAccumulators.computeIfAbsent(ownerId, id -> new OwnerIdleAccumulator());
		}

		private void recordOwnerSpiritualitySpend(UUID ownerId, int amount) {
			if (amount <= 0) return;
			OwnerIdleState state = ownerIdleStates.get(ownerId);
			if (state == null || !state.idleModeActive) return;
			getOwnerAccumulator(ownerId).recordSpirituality(amount);
		}

		private void recordOwnerInterference(UUID ownerId, double rawDiff, double interferenceNoise) {
			OwnerIdleState state = ownerIdleStates.get(ownerId);
			if (state == null || !state.idleModeActive) return;
			getOwnerAccumulator(ownerId).recordInterference(rawDiff, interferenceNoise);
		}

		private DivinationPathUpdateS2C.OwnerTelemetry flushOwnerTelemetry(UUID ownerId) {
			OwnerIdleAccumulator accumulator = ownerIdleAccumulators.get(ownerId);
			if (accumulator == null || !accumulator.hasData()) {
				return DivinationPathUpdateS2C.OwnerTelemetry.EMPTY;
			}
			DivinationPathUpdateS2C.OwnerTelemetry telemetry = accumulator.toTelemetry();
			accumulator.reset();
			return telemetry;
		}

		private void resetOwnerTelemetry(UUID ownerId) {
			OwnerIdleAccumulator accumulator = ownerIdleAccumulators.get(ownerId);
			if (accumulator != null) {
				accumulator.reset();
			}
		}

		private RibbonPathCacheResult getOrBuildRibbonPoints(UUID ownerId, DivinationSearchTask task, boolean forceRebuild) {
			CachedRibbonPath cache = ownerRibbonPaths.computeIfAbsent(ownerId, id -> new CachedRibbonPath());
			long signature = computePathSignature(task);
			Vec3 anchor = sanitizeVector(task.anchorPos);
			Vec3 lookDir = sanitizeDirection(task.initialLookDir);
			boolean needsRebuild = forceRebuild || !cache.matches(signature, anchor, lookDir, task.waypoints.size(), task.foundPos);
			if (needsRebuild) {
				List<Vec3> rebuilt = buildRibbonPoints(task);
				cache.update(rebuilt, task.waypoints.size(), task.foundPos, anchor, lookDir, signature);
			}
			return new RibbonPathCacheResult(cache.snapshot(), needsRebuild, cache, signature);
		}

		private List<Vec3> buildRibbonPoints(DivinationSearchTask task) {
			List<Vec3> points = task.waypoints.isEmpty() ? new ArrayList<>() : new ArrayList<>(task.waypoints);
			if (task.foundPos != null) {
				points.add(Vec3.atCenterOf(task.foundPos));
			}
			if (points.isEmpty()) {
				points.add(task.anchorPos);
			} else if (points.get(0).distanceToSqr(task.anchorPos) > 0.04) {
				points.add(0, task.anchorPos);
			} else {
				points.set(0, task.anchorPos);
			}
			if (points.size() >= 2) {
				shiftLeadRibbonStart(points, DivinationConfig.RIBBON_START_OFFSET_BLOCKS);
			}
			return points;
		}

		private long computePathSignature(DivinationSearchTask task) {
			long hash = 0xcbf29ce484222325L;
			hash = mix64(hash, task.waypoints.size());
			for (Vec3 waypoint : task.waypoints) {
				hash = mixVec(hash, waypoint);
			}
			if (task.foundPos != null) {
				hash = mix64(hash, task.foundPos.getX());
				hash = mix64(hash, task.foundPos.getY());
				hash = mix64(hash, task.foundPos.getZ());
			}
			hash = mixVec(hash, sanitizeVector(task.anchorPos));
			hash = mixVec(hash, sanitizeDirection(task.initialLookDir));
			return hash;
		}

		private long mixVec(long hash, Vec3 vec) {
			if (vec == null) {
				return mix64(hash, 1L);
			}
			hash = mix64(hash, Double.doubleToLongBits(vec.x));
			hash = mix64(hash, Double.doubleToLongBits(vec.y));
			hash = mix64(hash, Double.doubleToLongBits(vec.z));
			return hash;
		}

		private long mix64(long hash, long value) {
			return (hash ^ value) * 0x100000001b3L;
		}

		private Vec3 sanitizeVector(Vec3 vec) {
			if (vec == null) {
				return Vec3.ZERO;
			}
			if (!Double.isFinite(vec.x) || !Double.isFinite(vec.y) || !Double.isFinite(vec.z)) {
				return Vec3.ZERO;
			}
			return new Vec3(vec.x, vec.y, vec.z);
		}

		private Vec3 sanitizeDirection(Vec3 vec) {
			Vec3 sanitized = sanitizeVector(vec);
			double lenSq = sanitized.lengthSqr();
			if (lenSq < 1.0e-6) {
				return new Vec3(0.0, 0.0, 1.0);
			}
			return sanitized.scale(1.0 / Math.sqrt(lenSq));
		}

		public static Vec3 computeReportedPlayerCoordinates(@Nullable Vec3 precise, long seed) {
			if (precise == null || DivinationConfig.REPORT_ACCURATE_COORDS) {
				return precise;
			}
			return applyPlayerCoordinateOffset(precise, seed);
		}

		private static Vec3 applyPlayerCoordinateOffset(Vec3 precise, long seed) {
			if (precise == null) {
				return null;
			}
			double min = Math.max(0.0, DivinationConfig.DIRECT_PLAYER_OFFSET_MIN_BLOCKS);
			double variance = Math.max(0.0, DivinationConfig.DIRECT_PLAYER_OFFSET_VARIANCE_BLOCKS);
			RandomSource random = RandomSource.create(seed ^ 0xC6A4A7935BD1E995L);
			double distance = min + (variance <= 0.0 ? 0.0 : random.nextDouble() * variance);
			double angle = random.nextDouble() * Math.PI * 2.0;
			double dx = Math.cos(angle) * distance;
			double dz = Math.sin(angle) * distance;
			return precise.add(dx, 0.0, dz);
		}

		private static boolean areVectorsClose(Vec3 a, Vec3 b, double epsilonSq) {
			if (a == null || b == null) {
				return false;
			}
			return a.distanceToSqr(b) <= epsilonSq;
		}

		private static boolean directionClose(Vec3 a, Vec3 b) {
			double lenA = Math.sqrt(a.lengthSqr());
			double lenB = Math.sqrt(b.lengthSqr());
			if (lenA < 1.0e-6 && lenB < 1.0e-6) {
				return true;
			}
			if (lenA < 1.0e-6 || lenB < 1.0e-6) {
				return false;
			}
			double dot = a.dot(b) / (lenA * lenB);
			return dot >= 0.9995;
		}

		private boolean deliverOwnerRibbon(ServerLevel level, ServerPlayer owner, DivinationSearchTask task, List<Vec3> basePoints, float ownerSkill, float boostedOwnerAlpha, double ownerNoiseMagnitude, double ownerRandomness, List<RibbonPayload> decoys, long gameTime, OwnerIdleState idleState, boolean forceSend) {
			if (owner == null || task == null || basePoints == null || idleState == null) {
				return false;
			}
			UUID ownerId = owner.getUUID();
			boolean ownerIdle = updateOwnerIdleMode(ownerId, idleState, gameTime);
			boolean forceFlush = forceSend || idleState.forceFlush;
			List<Vec3> ownerPayload = preparePayloadPoints(ownerId, owner.getUUID(), basePoints, ObserverBand.OWNER, gameTime, forceFlush);
			if (ownerPayload == null) {
				return false;
			}
			long idleInterval = Math.max(1, DivinationConfig.RIBBON_OWNER_IDLE_INTERVAL_TICKS);
			boolean dueByInterval = idleState.lastOwnerPacketTick == Long.MIN_VALUE || (gameTime - idleState.lastOwnerPacketTick) >= idleInterval;
			if (ownerIdle && !forceFlush && !dueByInterval) {
				return false;
			}
			boolean includeTelemetry = ownerIdle || forceFlush;
			DivinationPathUpdateS2C.OwnerTelemetry telemetry = includeTelemetry ? flushOwnerTelemetry(ownerId) : DivinationPathUpdateS2C.OwnerTelemetry.EMPTY;
			DivinationPathUpdateS2C pktOwner = new DivinationPathUpdateS2C(task.taskId, task.taskId, 0xFF2222, ownerPayload, DivinationConfig.PATH_RIBBON_TTL, boostedOwnerAlpha, ownerSkill, false, 1.35f, ownerNoiseMagnitude, task.taskId.getMostSignificantBits(), ownerRandomness, telemetry);
			LOTMNetworkHandler.sendToPlayer(pktOwner, owner);
			sendDecoyPayloads(decoys, owner, ObserverBand.OWNER);
			idleState.lastOwnerPacketTick = gameTime;
			idleState.lastOwnerRequestTick = gameTime;
			idleState.idleModeActive = ownerIdle && !forceFlush;
			idleState.forceFlush = false;
			if (!includeTelemetry) {
				resetOwnerTelemetry(ownerId);
			}
			return true;
		}

		private boolean shouldSendToObserver(UUID ownerId, ServerPlayer observer, Vec3 ribbonAnchor, List<Vec3> points, long gameTime) {
			if (observer == null || ribbonAnchor == null || points == null || points.size() < 2) {
				return false;
			}
			LineTestCache cache = getLineTestCache(ownerId, observer.getUUID());
			long ttl = Math.max(1, DivinationConfig.SPIRIT_VISION_LINE_TEST_TTL_TICKS);
			double tolerance = Math.max(0.25, DivinationConfig.SPIRIT_VISION_LINE_TEST_MOVEMENT_TOLERANCE);
			double toleranceSq = tolerance * tolerance;
			Vec3 observerPos = observer.position();
			boolean needsRetest = cache.lastLineTestTick == Long.MIN_VALUE
				|| (gameTime - cache.lastLineTestTick) >= ttl
				|| cache.lastObserverPos == null
				|| observerPos.distanceToSqr(cache.lastObserverPos) > toleranceSq
				|| cache.lastRibbonAnchor == null
				|| ribbonAnchor.distanceToSqr(cache.lastRibbonAnchor) > toleranceSq;
			if (needsRetest) {
				boolean passed = computeLineTest(observerPos, points);
				cache.lastLineTestTick = gameTime;
				cache.lastResult = passed;
				cache.lastObserverPos = observerPos;
				cache.lastRibbonAnchor = ribbonAnchor;
				cache.lineSessionExpiresTick = passed ? gameTime + ttl : Long.MIN_VALUE;
			}
			return cache.lastResult && cache.lineSessionExpiresTick >= gameTime;
		}

		private boolean computeLineTest(Vec3 observerPos, List<Vec3> path) {
			if (observerPos == null || path == null || path.size() < 2) {
				return false;
			}
			double maxDistance = Math.max(4.0, DivinationConfig.SPIRIT_VISION_SHARE_RADIUS);
			double minDistance = computeMinDistanceToPath(observerPos, path);
			return minDistance <= maxDistance;
		}

		private double computeMinDistanceToPath(Vec3 point, List<Vec3> path) {
			double min = Double.POSITIVE_INFINITY;
			for (int i = 0; i < path.size() - 1; i++) {
				Vec3 a = path.get(i);
				Vec3 b = path.get(i + 1);
				double distance = distancePointToSegment(point, a, b);
				if (distance < min) {
					min = distance;
				}
			}
			return min;
		}

		private double distancePointToSegment(Vec3 p, Vec3 a, Vec3 b) {
			Vec3 ab = b.subtract(a);
			double lengthSq = ab.lengthSqr();
			if (lengthSq < 1.0e-9) {
				return Math.sqrt(p.distanceToSqr(a));
			}
			double t = p.subtract(a).dot(ab) / lengthSq;
			t = Mth.clamp(t, 0.0, 1.0);
			Vec3 projection = a.add(ab.scale(t));
			return Math.sqrt(p.distanceToSqr(projection));
		}

	private void spawnFateStrands(ServerLevel level, ServerPlayer owner, double phase, double baseBrightness, double heartbeat, double randomness, double brightnessScale, FocusTier focusTier, Vec3 baseForward) {
			int strands = 8;
			int segments = 7;
			double baseY = owner.getY() + owner.getBbHeight() * 0.35;
			Vec3 forward = baseForward;
			if (!Double.isFinite(forward.lengthSqr()) || forward.lengthSqr() < 1.0e-4) forward = new Vec3(0.0, 0.0, 1.0);
			forward = forward.normalize();
			Vec3 base = new Vec3(owner.getX(), baseY, owner.getZ());

			for (int t = 0; t < strands; t++) {
				long seed = owner.getUUID().getLeastSignificantBits() ^ (t * 0x9E3779B97F4A7C15L);
				RandomSource strandRand = RandomSource.create(seed ^ level.getGameTime());
				double angle = (t / (double) strands) * (Math.PI * 2.0) + phase * 0.35 + strandRand.nextDouble() * 0.6;
				Vec3 horizontal = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
				double forwardWeight = 0.35 + strandRand.nextDouble() * 0.75;
				double sidewaysWeight = 0.45 + strandRand.nextDouble() * 1.0;
				double downwardWeight = strandRand.nextDouble() * 1.15;
				Vec3 targetOffset = forward.scale(forwardWeight * 3.2)
						.add(horizontal.scale(sidewaysWeight * 2.6))
						.add(0.0, -downwardWeight * (1.25 + strandRand.nextDouble() * 0.4), 0.0);

				Vec3 swirlAxis = horizontal.cross(new Vec3(0.0, 1.0, 0.0));
				if (!Double.isFinite(swirlAxis.lengthSqr()) || swirlAxis.lengthSqr() < 1.0e-4) swirlAxis = forward.cross(new Vec3(0.0, 1.0, 0.0));
				if (!Double.isFinite(swirlAxis.lengthSqr()) || swirlAxis.lengthSqr() < 1.0e-4) swirlAxis = new Vec3(1.0, 0.0, 0.0);
				swirlAxis = swirlAxis.normalize();
				Vec3 branchAxis = targetOffset.cross(swirlAxis);
				if (!Double.isFinite(branchAxis.lengthSqr()) || branchAxis.lengthSqr() < 1.0e-4) branchAxis = horizontal;
				branchAxis = branchAxis.normalize();

				for (int seg = 0; seg < segments; seg++) {
					double progress = seg / (double) (segments - 1);
					double eased = Math.sin(progress * Math.PI * 0.5);
					Vec3 along = targetOffset.scale(eased);
					double taper = 1.0 - progress;
					double forkStrength = (0.22 + randomness * 0.45) * taper;
					double swirl = Math.sin(phase * 0.6 + progress * 5.4 + t) * forkStrength;
					double wave = Math.cos(phase * 0.5 + progress * 4.8 + t * 0.7) * forkStrength * 0.6;
					Vec3 offset = swirlAxis.scale(swirl).add(branchAxis.scale(wave));
					double vertical = Math.sin(phase * 0.42 + progress * 3.7 + t) * 0.18 * taper;
					Vec3 pos = base.add(along).add(offset).add(0.0, vertical, 0.0);
					double brightness = baseBrightness * 0.24 * brightnessScale * (0.6 + taper * 0.6);
					double scale = 0.035 + Math.pow(taper, 1.6) * 0.085 * brightnessScale;
					DustParticleOptions particle = makeThreadParticle(brightness, scale, 1.0f, 0.08f, 0.08f);
					Vec3 velocity = targetOffset.normalize().scale(0.012).add(offset.scale(0.02)).add(0.0, 0.004, 0.0);
					level.sendParticles(particle, pos.x, pos.y, pos.z, 1, velocity.x, velocity.y, velocity.z, 0.0);

					if (seg >= 2 && seg % 2 == 0) {
						Vec3 branch = pos.add(branchAxis.scale(0.28 * taper)).add(0.0, -0.06, 0.0);
						double branchBrightness = brightness * 0.8;
						double branchScale = scale * 0.55;
						DustParticleOptions branchParticle = makeThreadParticle(branchBrightness, branchScale, 1.0f, 0.08f, 0.08f);
						level.sendParticles(branchParticle, branch.x, branch.y, branch.z, 1, velocity.x * 0.4, velocity.y * 0.4 - 0.01, velocity.z * 0.4, 0.0);
					}
				}
			}
		}

		private boolean isInsidePersonalPrism(ServerPlayer owner, Vec3 position) {
			AABB bb = owner.getBoundingBox();
			double expandX = 0.45;
			double expandZ = 0.45;
			double expandDown = 0.15;
			double expandUp = 0.4;
			double minX = bb.minX - expandX;
			double maxX = bb.maxX + expandX;
			double minZ = bb.minZ - expandZ;
			double maxZ = bb.maxZ + expandZ;
			double minY = bb.minY - expandDown;
			double maxY = bb.maxY + expandUp;
			return position.x >= minX && position.x <= maxX
					&& position.z >= minZ && position.z <= maxZ
					&& position.y >= minY && position.y <= maxY;
		}

		private Vec3 resolveLeadOrigin(ServerPlayer owner) {
		double midHeight = Math.max(0.3, owner.getBbHeight() * 0.5);
		return owner.position().add(0.0, midHeight, 0.0);
	}

	private void spawnLeadThread(ServerLevel level, ServerPlayer owner, Vec3 pointerDir, double baseBrightness, double heartbeat, double randomness, double brightnessScale, FocusTier focusTier, double pointerLength) {
			if (((owner.tickCount + owner.getId()) % LEAD_LIGHTNING_INTERVAL_TICKS) != 0) {
				return;
			}
			int segments = 10;
			Vec3 orthogonal = pointerDir.cross(new Vec3(0.0, 1.0, 0.0));
			if (!Double.isFinite(orthogonal.lengthSqr()) || orthogonal.lengthSqr() < 1.0e-4) orthogonal = pointerDir.cross(new Vec3(1.0, 0.0, 0.0));
			if (!Double.isFinite(orthogonal.lengthSqr()) || orthogonal.lengthSqr() < 1.0e-4) orthogonal = new Vec3(0.0, 0.0, 1.0);
			orthogonal = orthogonal.normalize();
			Vec3 binormal = pointerDir.cross(orthogonal);
			if (!Double.isFinite(binormal.lengthSqr()) || binormal.lengthSqr() < 1.0e-4) binormal = new Vec3(0.0, 1.0, 0.0);
			binormal = binormal.normalize();

			double basePulse = (1.08 + heartbeat * 0.45) * (0.6 + brightnessScale * 0.4);
			double jitterBase = (0.22 + randomness * 0.5) + (focusTier.hasTrueFocus ? 0.0 : 0.12);
			Vec3 origin = resolveLeadOrigin(owner);
			double phase = owner.tickCount * 0.045 + owner.getUUID().getLeastSignificantBits() * 0.0003;

			final double maxLeadRadius = 1.5;
			for (int i = 0; i < segments; i++) {
				double progress = i / (double) (segments - 1);
				double tension = 1.0 - progress;
				double travel = progress * pointerLength;
				double spiralPhase = phase + progress * 6.0;
				double wave = Math.sin(spiralPhase) * jitterBase * tension;
				double swirl = Math.cos(spiralPhase * 0.85 + heartbeat) * jitterBase * 0.65 * tension;
				double rise = Math.sin(phase * 0.6 + progress * 4.6) * jitterBase * 0.35 * tension;
				Vec3 lateral = orthogonal.scale(wave).add(binormal.scale(swirl));
				Vec3 pos = origin.add(pointerDir.scale(travel + Math.sin(phase * 0.22 + heartbeat * 0.3) * 0.1)).add(lateral).add(0.0, rise, 0.0);

				Vec3 relative = pos.subtract(origin);
				Vec3 axial = pointerDir.scale(relative.dot(pointerDir));
				Vec3 radial = relative.subtract(axial);
				double radialLength = Math.sqrt(radial.lengthSqr());
				if (radialLength > maxLeadRadius && radialLength > 1.0e-4) {
					radial = radial.scale(maxLeadRadius / radialLength);
					relative = axial.add(radial);
					pos = origin.add(relative);
				}
				if (isInsidePersonalPrism(owner, pos)) {
					continue;
				}
				Vec3 finalLateral = radial;
				double brightness = baseBrightness * basePulse * (0.8 + tension * 0.35);
				double scale = 0.085 + tension * 0.2 * brightnessScale;
				DustParticleOptions particle = makeThreadParticle(brightness, scale, 1.0f, 0.22f, 0.22f);
				Vec3 velocity = pointerDir.scale(0.014 + heartbeat * 0.009).add(finalLateral.scale(0.025)).add(0.0, 0.004 + heartbeat * 0.005, 0.0);
				level.sendParticles(particle, pos.x, pos.y, pos.z, 1, velocity.x, velocity.y, velocity.z, 0.0);
			}

		Vec3 tip = origin.add(pointerDir.scale(pointerLength));
			if (!isInsidePersonalPrism(owner, tip)) {
				DustParticleOptions tipParticle = makeThreadParticle(baseBrightness * (basePulse + 0.3), 0.09 + brightnessScale * 0.05, 1.0f, 0.28f, 0.28f);
				level.sendParticles(tipParticle, tip.x, tip.y, tip.z, 2, pointerDir.x * 0.02, 0.016 + heartbeat * 0.018, pointerDir.z * 0.02, 0.0);
			}
		}

	private Vec3 computePointerDirection(ServerPlayer owner, @Nullable Vec3 pointerTarget, @Nullable Vec3 fallbackDirection) {
			Vec3 dir = null;
			if (pointerTarget != null) {
				Vec3 delta = pointerTarget.subtract(owner.position());
				if (delta.lengthSqr() > 1.0e-4) dir = delta.normalize();
			}
			if (dir == null && fallbackDirection != null && fallbackDirection.lengthSqr() > 1.0e-4) dir = fallbackDirection.normalize();
			if (dir == null) {
				dir = owner.getViewVector(1.0f);
				if (dir.lengthSqr() < 1.0e-4) dir = new Vec3(0.0, 0.0, 1.0);
				dir = dir.normalize();
			}
			return dir;
		}

	private void spawnAmbientWisps(ServerLevel level, ServerPlayer owner, double baseBrightness, double heartbeat, float divination, Vec3 pointerDir, Vec3 baseForward, FocusTier focusTier, double randomness, boolean resolved) {
			if (resolved) return;
			RandomSource random = level.random;
			double domainRadius = 2.4 + Math.min(1.6, divination * 0.12);
			double domainHeight = 2.4 + Math.min(1.2, divination * 0.08);
			Vec3 forward = baseForward;
			if (forward.lengthSqr() < 1.0e-4 || !Double.isFinite(forward.lengthSqr())) forward = new Vec3(0.0, 0.0, 1.0);
			forward = forward.normalize();
			int wisps = 5 + random.nextInt(4);
			Vec3 base = owner.position().add(0.0, owner.getBbHeight() * 0.5, 0.0);

			for (int i = 0; i < wisps; i++) {
				double theta = random.nextDouble() * Math.PI * 2.0;
				double radial = Math.pow(random.nextDouble(), 0.55) * domainRadius;
				double height = (random.nextDouble() - 0.5) * domainHeight;
				double xOffset = Math.cos(theta) * radial;
				double zOffset = Math.sin(theta) * radial;
				double distance = Math.sqrt(xOffset * xOffset + zOffset * zOffset);
				double edgeFactor = 1.0 - Mth.clamp(distance / domainRadius, 0.0, 1.0);
				Vec3 pos = base.add(xOffset, height, zOffset);

				double facing = pos.subtract(owner.getEyePosition()).normalize().dot(forward);
				if (facing > 0.45 && distance < domainRadius * 0.6 && height > -0.2) continue;

				double brightness = baseBrightness * 0.18 * focusTier.visibilityMultiplier * (0.5 + edgeFactor * 0.5) * (0.55 + heartbeat * 0.45);
				double scale = 0.028 + edgeFactor * 0.09 * focusTier.visibilityMultiplier;
				Vec3 drift = new Vec3(pointerDir.x, 0.02 + heartbeat * 0.02, pointerDir.z).scale(0.28 * edgeFactor);
				double jitterX = random.triangle(-0.02, 0.02) * (0.5 + randomness * 0.5);
				double jitterY = random.triangle(-0.02, 0.02) * (0.4 + randomness * 0.6);
				double jitterZ = random.triangle(-0.02, 0.02) * (0.5 + randomness * 0.5);
				DustParticleOptions particle = makeThreadParticle(brightness, scale, 1.0f, 0.07f, 0.07f);
				level.sendParticles(particle, pos.x, pos.y, pos.z, 1, drift.x + jitterX, drift.y + jitterY, drift.z + jitterZ, 0.0);
			}
		}

	private double computeThreadBrightness(long gameTime, ServerPlayer owner, float divination) {
			double normalizedSkill = Math.min(1.0, Math.max(0.0, divination / Math.max(1.0f, DivinationConfig.MAX_DIVINATION_LEVEL)));
			double pulseSpeed = Mth.lerp(DivinationConfig.CHANNEL_THREAD_PULSE_FAST_SPEED,
					DivinationConfig.CHANNEL_THREAD_PULSE_SLOW_SPEED, normalizedSkill);
			double phase = (gameTime * pulseSpeed) + owner.tickCount * 0.08 + owner.getUUID().getLeastSignificantBits() * 0.0005;
			double wave = (Math.sin(phase) * 0.5) + 0.5;
			return Mth.lerp(DivinationConfig.CHANNEL_THREAD_PULSE_MIN_BRIGHTNESS,
					DivinationConfig.CHANNEL_THREAD_PULSE_MAX_BRIGHTNESS, wave);
		}

	private DustParticleOptions makeThreadParticle(double brightness, double scaleFactor, float r, float g, float b) {
		double adjustedBrightness = brightness * THREAD_ALPHA_FACTOR;
		float alpha = (float) Mth.clamp(adjustedBrightness, 0.02, 0.35);
		Vector3f color = new Vector3f(
			Mth.clamp(r * alpha, 0.0f, 1.0f),
			Mth.clamp(g * alpha, 0.0f, 1.0f),
			Mth.clamp(b * alpha, 0.0f, 1.0f)
		);
		float scale = (float) Mth.clamp(scaleFactor * THREAD_SCALE_FACTOR, 0.02, 0.9);
		return new DustParticleOptions(color, scale);
	}
private FocusTier resolveFocusTier(ServerPlayer player) {
		ItemStack main = player.getMainHandItem();
		ItemStack off = player.getOffhandItem();
		boolean mainFocus = !main.isEmpty() && main.getItem() instanceof DivinationItemBase;
		boolean offFocus = !off.isEmpty() && off.getItem() instanceof DivinationItemBase;
		if (mainFocus || offFocus) {
			return FocusTier.FOCUS;
		}
		boolean hasItem = !main.isEmpty() || !off.isEmpty();
		return hasItem ? FocusTier.NON_FOCUS_ITEM : FocusTier.EMPTY_HANDS;
	}

	private boolean isHoldingDivinationFocus(ServerPlayer player) {
		return resolveFocusTier(player).hasTrueFocus;
	}

	private enum FocusTier {
		FOCUS(1.0, 1.0f, true, DivinationConfig.CHANNEL_MIN_COST_FOCUS),
		NON_FOCUS_ITEM(1.6, 0.55f, false, DivinationConfig.CHANNEL_MIN_COST_NON_FOCUS),
		EMPTY_HANDS(2.25, 0.4f, false, DivinationConfig.CHANNEL_MIN_COST_EMPTY);

		final double costMultiplier;
		final float visibilityMultiplier;
		final boolean hasTrueFocus;
		final int channelMinCost;

		FocusTier(double costMultiplier, float visibilityMultiplier, boolean hasTrueFocus, int channelMinCost) {
			this.costMultiplier = costMultiplier;
			this.visibilityMultiplier = visibilityMultiplier;
			this.hasTrueFocus = hasTrueFocus;
			this.channelMinCost = channelMinCost;
		}
	}

	private static final class GuidanceState {
		final UUID taskId;
		final UUID ownerId;
		final ResourceKey<Level> dimension;
		final boolean entityTarget;
		int outlineEntityId;
		Vec3 targetPos;
		Vec3 lastSentOwnerPos;
		Vec3 lastSentTargetPos;
		int ticksSincePacket;
		int ticksSinceReevaluation;
		double upkeepBuffer;
		List<DecoyLine> decoyLines;
		Vec3 baseForward;

		GuidanceState(UUID taskId, UUID ownerId, ResourceKey<Level> dimension, int outlineEntityId) {
			this.taskId = taskId;
			this.ownerId = ownerId;
			this.dimension = dimension;
			this.outlineEntityId = outlineEntityId;
			this.entityTarget = outlineEntityId != -1;
			this.targetPos = Vec3.ZERO;
			this.lastSentOwnerPos = null;
			this.lastSentTargetPos = null;
			this.ticksSincePacket = DivinationConfig.PATH_RIBBON_TTL;
			this.ticksSinceReevaluation = 0;
			this.upkeepBuffer = 0.0;
			this.decoyLines = new ArrayList<>();
			this.baseForward = new Vec3(0.0, 0.0, 1.0);
		}
	}

	private static final class DecoyLine {
		final UUID ribbonId;
		final double angle;
		final double radiusFactor;
		final double verticalFactor;

		DecoyLine(UUID ribbonId, double angle, double radiusFactor, double verticalFactor) {
			this.ribbonId = ribbonId;
			this.angle = angle;
			this.radiusFactor = radiusFactor;
			this.verticalFactor = verticalFactor;
		}
	}

	@Nullable
	public DivinationSearchTask getTaskForOwner(UUID ownerId) {
		return tasksByOwner.get(ownerId);
	}

	@Nullable
	public TaskResultSummary consumeResult(UUID ownerId) {
		if (ownerId == null) {
			return null;
		}
		return recentResults.remove(ownerId);
	}

	@Nullable
	public TaskResultSummary peekResult(UUID ownerId) {
		if (ownerId == null) {
			return null;
		}
		return recentResults.get(ownerId);
	}

	public static record TaskResultSummary(UUID taskId,
			DivinationTargetType targetType,
			DivinationSearchTask.State state,
			@Nullable Vec3 resolvedPosition,
			int outlineEntityId,
			ResourceKey<Level> dimension) {
		public boolean succeeded() {
			return state == DivinationSearchTask.State.SUCCESS && resolvedPosition != null;
		}
	}

}

