package net.swimmingtuna.lotm.util.PlayerMobs;

import com.mojang.authlib.GameProfile;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.entity.Mobs.PlayerMobEntity;

import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

@Mod.EventBusSubscriber(modid = LOTM.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ProfileCache {

    // Cache completed profiles by username
    private static final Map<String, GameProfile> profileCache = new ConcurrentHashMap<>();
    private static final Queue<ProfileRequest> updateQueue = new ConcurrentLinkedQueue<>();
    private static final Map<String, Boolean> pendingFetches = new ConcurrentHashMap<>();
    // Track entities waiting for a specific profile
    private static final Map<String, Queue<PlayerMobEntity>> waitingEntities = new ConcurrentHashMap<>();
    private static int cooldown = 0;

    private static class ProfileRequest {
        final String username;
        final PlayerMobEntity entity;

        ProfileRequest(String username, PlayerMobEntity entity) {
            this.username = username;
            this.entity = entity;
        }
    }

    public static GameProfile getOrCreateProfile(PlayerMobEntity entity) {
        String username = entity.getUsername().getSkinName();
        if (profileCache.containsKey(username)) {
            return profileCache.get(username);
        }

        UUID offlineUUID = UUID.nameUUIDFromBytes(("OfflinePlayer:" + username).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        GameProfile tempProfile = new GameProfile(offlineUUID, username);
        if (!entity.level().isClientSide()) {
            waitingEntities.computeIfAbsent(username, k -> new ConcurrentLinkedQueue<>()).add(entity);
            if (!pendingFetches.containsKey(username)) {
                pendingFetches.put(username, true);
                updateQueue.add(new ProfileRequest(username, entity));
            }
        }
        return tempProfile;
    }

    public static boolean hasProfile(String username) {
        return profileCache.containsKey(username);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !updateQueue.isEmpty()) {
            if (cooldown <= 0) {
                ProfileRequest request = updateQueue.poll();
                if (request != null) {
                    String username = request.username;
                    if (profileCache.containsKey(username)) {
                        pendingFetches.remove(username);
                        waitingEntities.remove(username);
                        return;
                    }

                    try {
                        GameProfile tempProfile = new GameProfile(null, username);
                        SkullBlockEntity.updateGameprofile(tempProfile, profile -> {
                            try {
                                if (profile != null && profile.getId() != null) {
                                    GameProfile completeProfile = profile;
                                    if (profile.getName() == null || profile.getName().isEmpty()) {
                                        completeProfile = new GameProfile(profile.getId(), username);
                                        completeProfile.getProperties().putAll(profile.getProperties());
                                    }
                                    if (completeProfile.getProperties().isEmpty()) {
                                        UUID offlineUUID = UUID.nameUUIDFromBytes(("OfflinePlayer:" + username).getBytes(java.nio.charset.StandardCharsets.UTF_8));
                                        completeProfile = new GameProfile(offlineUUID, username);
                                    }
                                    profileCache.put(username, completeProfile);
                                    Queue<PlayerMobEntity> waiting = waitingEntities.remove(username);
                                    if (waiting != null) {
                                        int updatedCount = 0;
                                        PlayerMobEntity waitingEntity;
                                        while ((waitingEntity = waiting.poll()) != null) {
                                            if (!waitingEntity.isRemoved() && waitingEntity.level() instanceof ServerLevel) {
                                                waitingEntity.setProfile(completeProfile);
                                                updatedCount++;
                                            }
                                        }
                                    }
                                } else {
                                    waitingEntities.remove(username);
                                }
                            } finally {
                                pendingFetches.remove(username);
                            }
                        });
                    } catch (Exception e) {
                        pendingFetches.remove(username);
                        waitingEntities.remove(username);
                    }
                }
                cooldown = 10;
            } else {
                cooldown--;
            }
        }
    }

    public static void clearCache() {
        int cacheSize = profileCache.size();
        int queueSize = updateQueue.size();
        int pendingSize = pendingFetches.size();
        int waitingSize = waitingEntities.size();
        profileCache.clear();
        updateQueue.clear();
        pendingFetches.clear();
        waitingEntities.clear();
    }
}