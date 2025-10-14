package net.swimmingtuna.lotm.util.PlayerMobs;

import com.google.common.hash.Hashing;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import com.mojang.blaze3d.systems.RenderSystem;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.SkinManager;
import net.minecraft.resources.ResourceLocation;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.entity.PlayerMobEntity;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class TextureUtils {

    private static final Map<UUID, SkinType> SKIN_TYPE_CACHE = new Object2ObjectOpenHashMap<>();
    private static final Map<UUID, Long> FAILED_REQUESTS_COOLDOWN = new ConcurrentHashMap<>();
    private static final Map<UUID, Boolean> TEXTURE_LOAD_REQUESTED = new ConcurrentHashMap<>();
    private static final long COOLDOWN_TIME = 30000;

    public static SkinType getPlayerSkinType(@Nullable GameProfile profile) {
        SkinType type = SkinType.DEFAULT;
        if (profile != null && profile.getName() != null && !profile.getName().isEmpty()) {
            UUID profileId = profile.getId() != null ? profile.getId() : getOfflineUUID(profile.getName());
            if (profile.getId() != null) {
                UUID offlineUUID = getOfflineUUID(profile.getName());
                if (!offlineUUID.equals(profile.getId()) && SKIN_TYPE_CACHE.containsKey(offlineUUID)) {
                    SKIN_TYPE_CACHE.remove(offlineUUID);
                }
            }

            if (SKIN_TYPE_CACHE.containsKey(profileId)) {
                type = SKIN_TYPE_CACHE.get(profileId);
            } else {
                if (isOnCooldown(profileId)) {
                    return getType(DefaultPlayerSkin.getSkinModelName(profileId));
                }
                try {
                    Minecraft mc = Minecraft.getInstance();
                    SkinManager skinManager = mc.getSkinManager();
                    Map<MinecraftProfileTexture.Type, MinecraftProfileTexture> map = skinManager.getInsecureSkinInformation(profile);
                    if (map.containsKey(MinecraftProfileTexture.Type.SKIN)) {
                        String stringType = map.get(MinecraftProfileTexture.Type.SKIN).getMetadata("model");
                        SKIN_TYPE_CACHE.put(profileId, type = getType(stringType));
                        FAILED_REQUESTS_COOLDOWN.remove(profileId);
                    } else {
                        if (!TEXTURE_LOAD_REQUESTED.getOrDefault(profileId, false)) {
                            TEXTURE_LOAD_REQUESTED.put(profileId, true);
                            RenderSystem.recordRenderCall(() -> {
                                skinManager.registerSkins(profile, (type1, location, profileTexture) -> {
                                    if (type1 == MinecraftProfileTexture.Type.SKIN) {
                                        String stringType = profileTexture.getMetadata("model");
                                        SKIN_TYPE_CACHE.put(profileId, getType(stringType));
                                        FAILED_REQUESTS_COOLDOWN.remove(profileId);
                                    }
                                }, true);
                            });
                        }
                        type = getType(DefaultPlayerSkin.getSkinModelName(profileId));
                    }
                } catch (Exception e) {
                    FAILED_REQUESTS_COOLDOWN.put(profileId, System.currentTimeMillis());
                    type = getType(DefaultPlayerSkin.getSkinModelName(profileId));
                }
            }
        }
        return type;
    }

    private static SkinType getType(@Nullable String stringType) {
        return "slim".equals(stringType) ? SkinType.SLIM : SkinType.DEFAULT;
    }

    public static ResourceLocation getPlayerSkin(PlayerMobEntity entity) {
        return getTexture(entity, MinecraftProfileTexture.Type.SKIN).orElse(DefaultPlayerSkin.getDefaultSkin());
    }

    public static Optional<ResourceLocation> getPlayerCape(PlayerMobEntity entity) {
        return getTexture(entity, MinecraftProfileTexture.Type.CAPE);
    }

    @SuppressWarnings("deprecation")
    private static Optional<ResourceLocation> getTexture(PlayerMobEntity entity, MinecraftProfileTexture.Type type) {
        GameProfile profile = entity.getProfile();
        if (profile == null || profile.getName() == null) {
            return getDefault(profile, type);
        }
        UUID profileId = profile.getId() != null ? profile.getId() : getOfflineUUID(profile.getName());
        if (entity.isTextureAvailable(type)) {
            ResourceLocation cached = entity.getTexture(type);
            return Optional.of(cached);
        }
        if (isOnCooldown(profileId)) {
            return getDefault(profile, type);
        }
        try {
            Minecraft mc = Minecraft.getInstance();
            SkinManager skinManager = mc.getSkinManager();
            Map<MinecraftProfileTexture.Type, MinecraftProfileTexture> map = skinManager.getInsecureSkinInformation(profile);
            if (map.containsKey(type)) {
                MinecraftProfileTexture profileTexture = map.get(type);
                String hash = Hashing.sha1().hashUnencodedChars(profileTexture.getHash()).toString();
                ResourceLocation location = SkinManager.getTextureLocation(type, hash);
                if (mc.textureManager.getTexture(location, MissingTextureAtlasSprite.getTexture()) != MissingTextureAtlasSprite.getTexture()) {
                    FAILED_REQUESTS_COOLDOWN.remove(profileId);
                    return Optional.of(location);
                } else {
                    RenderSystem.recordRenderCall(() -> {
                        skinManager.registerTexture(profileTexture, type, entity.getSkinCallback());
                    });
                    FAILED_REQUESTS_COOLDOWN.remove(profileId);
                    return getDefault(profile, type);
                }
            } else {
                return getDefault(profile, type);
            }
        } catch (Exception e) {
            FAILED_REQUESTS_COOLDOWN.put(profileId, System.currentTimeMillis());
            return getDefault(profile, type);
        }
    }

    private static boolean isOnCooldown(UUID profileId) {
        Long lastFailTime = FAILED_REQUESTS_COOLDOWN.get(profileId);
        if (lastFailTime == null) {
            return false;
        }

        boolean onCooldown = System.currentTimeMillis() - lastFailTime < COOLDOWN_TIME;
        if (!onCooldown) {
            FAILED_REQUESTS_COOLDOWN.remove(profileId);
        }
        return onCooldown;
    }

    private static Optional<ResourceLocation> getDefault(@Nullable GameProfile profile, MinecraftProfileTexture.Type type) {
        if (type == MinecraftProfileTexture.Type.CAPE || type == MinecraftProfileTexture.Type.ELYTRA) {
            return Optional.empty();
        } else {
            if (profile != null && profile.getId() != null) {
                return Optional.of(DefaultPlayerSkin.getDefaultSkin(profile.getId()));
            } else if (profile != null && profile.getName() != null) {
                UUID offlineUUID = getOfflineUUID(profile.getName());
                return Optional.of(DefaultPlayerSkin.getDefaultSkin(offlineUUID));
            } else {
                return Optional.of(DefaultPlayerSkin.getDefaultSkin());
            }
        }
    }

    /**
     * Generates an offline UUID from a username, same way Minecraft does it
     */
    private static UUID getOfflineUUID(String username) {
        return UUID.nameUUIDFromBytes(("OfflinePlayer:" + username).getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    public static void clearCooldowns() {
        FAILED_REQUESTS_COOLDOWN.clear();
        TEXTURE_LOAD_REQUESTED.clear();
    }

    public static void clearCacheForProfile(UUID profileId) {
        SKIN_TYPE_CACHE.remove(profileId);
        FAILED_REQUESTS_COOLDOWN.remove(profileId);
        TEXTURE_LOAD_REQUESTED.remove(profileId);
    }

    public enum SkinType {
        DEFAULT,
        SLIM
    }
}