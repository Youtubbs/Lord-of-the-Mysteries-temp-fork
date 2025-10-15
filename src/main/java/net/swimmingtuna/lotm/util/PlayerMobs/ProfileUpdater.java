package net.swimmingtuna.lotm.util.PlayerMobs;

import com.mojang.authlib.GameProfile;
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
public class ProfileUpdater {

    private static final Queue<PlayerMobEntity> entities = new ConcurrentLinkedQueue<>();
    private static final Map<UUID, Boolean> profilesBeingUpdated = new ConcurrentHashMap<>();
    private static int cooldown = 0;

    public static void updateProfile(PlayerMobEntity entity) {
        if (!entity.level().isClientSide() && entity.hasUsername()) {
            UUID entityId = entity.getUUID();
            if (!profilesBeingUpdated.containsKey(entityId)) {
                entities.add(entity);
                profilesBeingUpdated.put(entityId, false);
            }
        }
    }

    public static boolean isProfileReady(PlayerMobEntity entity) {
        if (entity.getProfile() == null) {
            return false;
        }
        UUID entityId = entity.getUUID();
        return profilesBeingUpdated.getOrDefault(entityId, true);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !entities.isEmpty()) {
            if (cooldown <= 0) {
                PlayerMobEntity mob = entities.poll();
                if (mob != null && !mob.isRemoved() && mob.hasUsername()) {
                    UUID entityId = mob.getUUID();
                    try {
                        GameProfile currentProfile = mob.getProfile();
                        SkullBlockEntity.updateGameprofile(currentProfile, profile -> {
                            if (profile != null) {
                                if (profile.getId() != null) {
                                    mob.setProfile(profile);
                                    profilesBeingUpdated.put(entityId, true);
                                } else {
                                    profilesBeingUpdated.put(entityId, true);
                                }
                            } else {
                                profilesBeingUpdated.put(entityId, true);
                            }
                        });
                    } catch (Exception e) {
                        profilesBeingUpdated.put(entityId, true);
                    }
                } else {
                    if (mob != null) {
                        UUID entityId = mob.getUUID();
                        profilesBeingUpdated.remove(entityId);
                    }
                }
                cooldown = 10;
            } else {
                cooldown--;
            }
        }
    }
}