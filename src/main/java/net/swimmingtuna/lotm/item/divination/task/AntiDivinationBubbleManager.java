package net.swimmingtuna.lotm.item.divination.task;

import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.swimmingtuna.lotm.caps.BeyonderHolder;
import net.swimmingtuna.lotm.caps.BeyonderHolderAttacher;
import net.swimmingtuna.lotm.item.divination.DivinationConfig;
import net.swimmingtuna.lotm.networking.LOTMNetworkHandler;
import net.swimmingtuna.lotm.networking.packet.AntiDivinationBubbleUpdateS2C;
import net.swimmingtuna.lotm.entity.testing.TestingPlayerRegistry;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import net.swimmingtuna.lotm.util.SpiritVisionHelper;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Tracks anti-divination bubble state per player and syncs it to Spirit Vision observers.
 */
public final class AntiDivinationBubbleManager {

    private static final AntiDivinationBubbleManager INSTANCE = new AntiDivinationBubbleManager();

    private final Map<UUID, BubbleState> bubbleStates = new Object2ObjectOpenHashMap<>();

    private AntiDivinationBubbleManager() {}

    public static AntiDivinationBubbleManager get() {
        return INSTANCE;
    }

    public void tick(ServerLevel level) {
        if (DivinationConfig.CLIENTSIDE_ONLY) {
            return;
        }
        long gameTime = level.getGameTime();
        double minDelta = Math.max(0.0, DivinationConfig.ANTI_DIV_BUBBLE_MIN_POSITION_DELTA);
        double minDeltaSq = minDelta * minDelta;
        int minInterval = Math.max(1, DivinationConfig.ANTI_DIV_BUBBLE_MIN_UPDATE_TICKS);
        var processed = new ObjectOpenHashSet<UUID>();

        for (ServerPlayer owner : gatherCasters(level)) {
            BubbleSnapshot snapshot = computeSnapshot(owner, level.dimension());
            handleSnapshot(level, snapshot, owner, gameTime, minDeltaSq, minInterval);
            processed.add(owner.getUUID());
        }

        if (DivinationConfig.ANTI_DIV_BUBBLE_DEBUG_SELF) {
            for (LivingEntity marker : findDebugAntiDivEntities(level)) {
                BubbleSnapshot snapshot = createDebugSnapshot(marker);
                handleSnapshot(level, snapshot, null, gameTime, minDeltaSq, minInterval);
                processed.add(marker.getUUID());
            }
        }

        cleanupMissingEntries(level, processed);
    }

    public void markDirty(UUID playerId) {
        if (playerId == null) return;
        bubbleStates.computeIfAbsent(playerId, id -> new BubbleState()).dirty = true;
    }

    public void requestImmediateBroadcast(UUID playerId) {
        if (playerId == null) {
            return;
        }
        BubbleState state = bubbleStates.computeIfAbsent(playerId, id -> new BubbleState());
        state.dirty = true;
        state.forceBroadcast = true;
    }

    public void handleLogout(ServerPlayer player) {
        if (player == null) return;
        BubbleState state = bubbleStates.remove(player.getUUID());
        if (state == null) return;
        sendRemovalToWatchers(player.getServer(), player.getUUID(), state);
    }

    public Optional<BubbleSnapshot> getActiveBubble(ServerPlayer player) {
        if (player == null) {
            return Optional.empty();
        }
        BubbleState state = bubbleStates.get(player.getUUID());
        if (state != null && state.cachedSnapshot != null) {
            return Optional.of(state.cachedSnapshot);
        }
        BubbleSnapshot computed = computeSnapshot(player, player.serverLevel().dimension());
        return Optional.of(computed);
    }

    public double computeMaxRadius(ServerPlayer player) {
        if (player == null) return DivinationConfig.ANTI_DIV_BUBBLE_MIN_RADIUS;
        float anti = Math.max(0.0f, BeyonderUtil.getAntiDivination(player));
        return computeRadiusForAnti(anti);
    }

    private double computeDetectionRange(ServerPlayer player) {
        if (player == null) {
            return 0.0;
        }
        double divination = Math.max(0.0, BeyonderUtil.getDivination(player));
        double powered = Math.pow(divination, DivinationConfig.ANTI_DIV_BUBBLE_DETECTION_EXPONENT);
        double scaled = (DivinationConfig.ANTI_DIV_BUBBLE_DETECTION_MULTIPLIER * powered) + DivinationConfig.ANTI_DIV_BUBBLE_DETECTION_BASE_ADD;
        return Math.max(DivinationConfig.ANTI_DIV_BUBBLE_MIN_DETECTION_RANGE, scaled);
    }

    private double computeRadiusForAnti(double antiValue) {
        double base = Math.pow(Math.max(0.0, antiValue), DivinationConfig.ANTI_DIV_BUBBLE_RADIUS_EXPONENT);
        double radius = Math.ceil(base + DivinationConfig.ANTI_DIV_BUBBLE_RADIUS_BASE_ADD);
        return Math.max(DivinationConfig.ANTI_DIV_BUBBLE_MIN_RADIUS, radius);
    }

    private BubbleSnapshot computeSnapshot(ServerPlayer owner, ResourceKey<Level> dimension) {
        BeyonderHolder holder = BeyonderHolderAttacher.getHolderUnwrap(owner);
        boolean enabled = holder == null || holder.isAntiDivBubbleEnabled();
        double radius = computeMaxRadius(owner);
        if (holder != null && holder.hasAntiDivBubbleOverride()) {
            double override = holder.getAntiDivBubbleOverride();
            radius = Mth.clamp(override, DivinationConfig.ANTI_DIV_BUBBLE_MIN_RADIUS, radius);
        }
        Vec3 center = owner.getBoundingBox().getCenter();
        double antiStrength = Math.max(0.0, BeyonderUtil.getAntiDivination(owner));
        boolean active = enabled && radius > 0.0;
        boolean hidden = holder != null && holder.isAntiDivBubbleHidden() && active;
        return new BubbleSnapshot(owner.getUUID(), center, radius, active, dimension, antiStrength, hidden);
    }

    private List<ServerPlayer> collectRecipients(ServerLevel level, BubbleSnapshot snapshot, @Nullable ServerPlayer owner) {
        List<ServerPlayer> recipients = new ArrayList<>();
        boolean hidden = snapshot.hidden();
        double antiStrength = Math.max(0.0, snapshot.antiStrength());
        double hiddenThreshold = antiStrength * Math.max(0.0, DivinationConfig.ANTI_DIV_BUBBLE_HIDDEN_VISIBILITY_RATIO);
        for (ServerPlayer candidate : level.players()) {
            if (!SpiritVisionHelper.isActive(candidate)) {
                continue;
            }
            boolean isOwner = owner != null && candidate.getUUID().equals(owner.getUUID());
            if (owner != null && !DivinationConfig.ANTI_DIV_BUBBLE_DEBUG_SELF && isOwner) {
                continue;
            }
            double detectionRange = computeDetectionRange(candidate);
            if (detectionRange <= 0.0) {
                continue;
            }
            double dist = Math.sqrt(candidate.position().distanceToSqr(snapshot.center()));
            double penetrationGap = Math.max(0.0, dist - snapshot.radius());
            if (penetrationGap > detectionRange) {
                continue;
            }
            if (hidden && !isOwner) {
                if (hiddenThreshold <= 0.0) {
                    continue;
                }
                float watcherDiv = BeyonderUtil.getDivination(candidate);
                if (watcherDiv < hiddenThreshold) {
                    continue;
                }
            }
            recipients.add(candidate);
        }
        return recipients;
    }

    private void handleSnapshot(ServerLevel level, BubbleSnapshot snapshot, @Nullable ServerPlayer owner, long gameTime, double minDeltaSq, int minInterval) {
        if (snapshot == null) {
            return;
        }
        BubbleState state = bubbleStates.computeIfAbsent(snapshot.ownerId(), id -> new BubbleState());
        state.cachedSnapshot = snapshot;
        state.currentDimension = level.dimension();

        List<ServerPlayer> recipients = snapshot.active()
                ? collectRecipients(level, snapshot, owner)
                : List.of();

        boolean activationReset = snapshot.active() && (!state.lastActive || state.forceBroadcast);
        syncWatcherMembership(level.getServer(), state, recipients, snapshot);
        boolean shouldBroadcast = state.dirty;
        if (activationReset) {
            state.lastSentPos = null;
            state.lastSentRadius = 0.0;
            state.lastSentTick = Long.MIN_VALUE;
            shouldBroadcast = true;
            state.forceBroadcast = false;
        }

        if (snapshot.active()) {
            boolean movedFar = state.lastSentPos == null || state.lastSentPos.distanceToSqr(snapshot.center()) >= minDeltaSq;
            long ticksSince = state.lastSentTick == Long.MIN_VALUE ? Long.MAX_VALUE : gameTime - state.lastSentTick;
            boolean intervalMet = ticksSince >= minInterval;
            boolean radiusChanged = Math.abs(snapshot.radius() - state.lastSentRadius) > 0.49;
            if ((movedFar || radiusChanged) && intervalMet) {
                shouldBroadcast = true;
            }
        } else if (state.lastActive) {
            shouldBroadcast = true;
        }

        if (shouldBroadcast && !recipients.isEmpty()) {
            broadcastSnapshot(snapshot, recipients);
            state.lastSentPos = snapshot.center();
            state.lastSentRadius = snapshot.radius();
            state.lastSentTick = gameTime;
        }

        state.lastActive = snapshot.active();
        state.dirty = false;
    }

    private List<LivingEntity> findDebugAntiDivEntities(ServerLevel level) {
        String token = DivinationConfig.DEBUG_ANTIDIVINATION_ENTITY_NAME;
        if (token == null || token.isBlank()) {
            return List.of();
        }
        String normalized = token.trim();
        List<LivingEntity> matches = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (!(entity instanceof LivingEntity living)) {
                continue;
            }
            if (living instanceof ServerPlayer) {
                continue;
            }
            if (!living.isAlive()) {
                continue;
            }
            Component customName = living.getCustomName();
            if (customName == null) {
                continue;
            }
            String name = customName.getString().trim();
            if (name.equalsIgnoreCase(normalized)) {
                matches.add(living);
            }
        }
        return matches;
    }

    private BubbleSnapshot createDebugSnapshot(LivingEntity entity) {
        double radius = computeRadiusForAnti(DivinationConfig.DEBUG_ANTIDIVINATION_SKILL_BLOCK_DIVINATION);
        Vec3 center = entity.getBoundingBox().getCenter();
        boolean active = radius > 0.0;
        return new BubbleSnapshot(entity.getUUID(), center, radius, active, entity.level().dimension());
    }

    private void cleanupMissingEntries(ServerLevel level, ObjectOpenHashSet<UUID> processed) {
        MinecraftServer server = level.getServer();
        if (server == null) {
            return;
        }
        bubbleStates.entrySet().removeIf(entry -> {
            UUID ownerId = entry.getKey();
            BubbleState state = entry.getValue();
            if (processed.contains(ownerId)) {
                return false;
            }
            if (server.getPlayerList().getPlayer(ownerId) != null) {
                return false;
            }
            if (state.currentDimension != level.dimension()) {
                return false;
            }
            sendRemovalToWatchers(server, ownerId, state);
            return true;
        });
    }

    private void syncWatcherMembership(MinecraftServer server, BubbleState state, List<ServerPlayer> recipients, BubbleSnapshot snapshot) {
        if (server == null) return;
        ObjectOpenHashSet<UUID> nextWatchers = new ObjectOpenHashSet<>();
        for (ServerPlayer watcher : recipients) {
            nextWatchers.add(watcher.getUUID());
        }

        ObjectOpenHashSet<UUID> removed = new ObjectOpenHashSet<>(state.activeWatchers);
        removed.removeAll(nextWatchers);
        sendRemovalEntries(server, snapshot.ownerId(), snapshot.dimension(), state, removed);

        if (state.cachedSnapshot != null) {
            for (ServerPlayer watcher : recipients) {
                if (!state.activeWatchers.contains(watcher.getUUID())) {
                    LOTMNetworkHandler.sendToPlayer(createPacket(state.cachedSnapshot, true), watcher);
                }
            }
        }

        state.activeWatchers.clear();
        state.activeWatchers.addAll(nextWatchers);
    }

    private void sendRemovalEntries(MinecraftServer server, UUID ownerId, ResourceKey<Level> dimension, BubbleState state, ObjectOpenHashSet<UUID> removed) {
        if (removed.isEmpty()) return;
    AntiDivinationBubbleUpdateS2C removal = new AntiDivinationBubbleUpdateS2C(ownerId, dimension,
        state.cachedSnapshot != null ? state.cachedSnapshot.center() : Vec3.ZERO,
        0.0f,
        false,
        DivinationConfig.ANTI_DIV_BUBBLE_CLIENT_TTL_TICKS,
        false,
        0.0f);
        for (UUID watcherId : removed) {
            ServerPlayer watcher = server.getPlayerList().getPlayer(watcherId);
            if (watcher != null) {
                LOTMNetworkHandler.sendToPlayer(removal, watcher);
            }
        }
    }

    private void sendRemovalToWatchers(MinecraftServer server, UUID ownerId, BubbleState state) {
        if (server == null || state.activeWatchers.isEmpty()) return;
        sendRemovalEntries(server, ownerId, state.currentDimension, state, new ObjectOpenHashSet<>(state.activeWatchers));
        state.activeWatchers.clear();
    }

    private void broadcastSnapshot(BubbleSnapshot snapshot, List<ServerPlayer> recipients) {
        AntiDivinationBubbleUpdateS2C packet = createPacket(snapshot, true);
        for (ServerPlayer watcher : recipients) {
            LOTMNetworkHandler.sendToPlayer(packet, watcher);
        }
    }

    private AntiDivinationBubbleUpdateS2C createPacket(BubbleSnapshot snapshot, boolean active) {
        return new AntiDivinationBubbleUpdateS2C(snapshot.ownerId(), snapshot.dimension(), snapshot.center(), (float) snapshot.radius(), active, DivinationConfig.ANTI_DIV_BUBBLE_CLIENT_TTL_TICKS, snapshot.hidden(), (float) snapshot.antiStrength());
    }

    private List<ServerPlayer> gatherCasters(ServerLevel level) {
        List<ServerPlayer> players = new ArrayList<>(level.players());
        Collection<? extends ServerPlayer> proxies = TestingPlayerRegistry.players(level);
        if (proxies != null && !proxies.isEmpty()) {
            players.addAll(proxies);
        }
        return players;
    }

    private static final class BubbleState {
        Vec3 lastSentPos;
        double lastSentRadius;
        long lastSentTick = Long.MIN_VALUE;
        boolean lastActive = false;
        boolean dirty = true;
        boolean forceBroadcast = false;
        BubbleSnapshot cachedSnapshot;
        ResourceKey<Level> currentDimension = Level.OVERWORLD;
        final ObjectOpenHashSet<UUID> activeWatchers = new ObjectOpenHashSet<>();
    }

    public record BubbleSnapshot(UUID ownerId, Vec3 center, double radius, boolean active,
                                 ResourceKey<Level> dimension, double antiStrength, boolean hidden) {

        public BubbleSnapshot(UUID ownerId, Vec3 center, double radius, boolean active,
                               ResourceKey<Level> dimension) {
            this(ownerId, center, radius, active, dimension, 0.0, false);
        }
    }
}
