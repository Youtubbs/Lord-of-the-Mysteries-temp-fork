package net.swimmingtuna.lotm.entity.testing;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.util.FakePlayer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks fake players spawned by the debug tester entities so subsystems can treat them as real casters.
 */
public final class TestingPlayerRegistry {
    private static final Map<UUID, FakePlayer> PROXIES = new ConcurrentHashMap<>();

    private TestingPlayerRegistry() {
    }

    public static void register(FakePlayer player) {
        if (player != null) {
            PROXIES.put(player.getUUID(), player);
        }
    }

    public static void unregister(UUID playerId) {
        if (playerId != null) {
            PROXIES.remove(playerId);
        }
    }

    public static FakePlayer get(UUID id) {
        return id == null ? null : PROXIES.get(id);
    }

    public static Collection<FakePlayer> players(ServerLevel level) {
        if (level == null || PROXIES.isEmpty()) {
            return Collections.emptyList();
        }
        Collection<FakePlayer> matches = new ArrayList<>();
        for (FakePlayer player : PROXIES.values()) {
            if (player != null && player.level() == level) {
                matches.add(player);
            }
        }
        return matches;
    }

    public static Collection<FakePlayer> all() {
        return Collections.unmodifiableCollection(PROXIES.values());
    }

    public static ServerPlayer resolve(@Nullable ServerLevel level, UUID playerId) {
        if (playerId == null) {
            return null;
        }
        if (level != null) {
            var existing = level.getPlayerByUUID(playerId);
            if (existing instanceof ServerPlayer serverPlayer) {
                return serverPlayer;
            }
        }
        FakePlayer proxy = get(playerId);
        if (proxy != null) {
            if (level == null || proxy.serverLevel() == level) {
                return proxy;
            }
        }
        return null;
    }
}
