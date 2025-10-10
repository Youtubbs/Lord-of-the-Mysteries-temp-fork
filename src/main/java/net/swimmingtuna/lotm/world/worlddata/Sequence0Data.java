package net.swimmingtuna.lotm.world.worlddata;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DimensionDataStorage;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.swimmingtuna.lotm.beyonder.api.BeyonderClass;
import net.swimmingtuna.lotm.util.BeyonderUtil;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class Sequence0Data extends SavedData {
    private static final String DATA_NAME = "sequence0_data";
    private final Map<UUID, Long> playerTimers = new HashMap<>();
    private final Map<UUID, Long> lastLoginTime = new HashMap<>();
    // Maps pathway registry name to the UUID of the player who holds Sequence 0
    private final Map<String, UUID> pathwaySequence0Holders = new HashMap<>();

    public Sequence0Data() {
        super();
    }

    public Sequence0Data(CompoundTag tag) {
        super();
        load(tag);
    }

    public static Sequence0Data load(CompoundTag tag) {
        Sequence0Data data = new Sequence0Data();

        ListTag timerList = tag.getList("PlayerTimers", Tag.TAG_COMPOUND);
        for (int i = 0; i < timerList.size(); i++) {
            CompoundTag timerTag = timerList.getCompound(i);
            UUID uuid = timerTag.getUUID("UUID");
            long timer = timerTag.getLong("Timer");
            long lastLogin = timerTag.getLong("LastLogin");
            data.playerTimers.put(uuid, timer);
            data.lastLoginTime.put(uuid, lastLogin);
        }

        ListTag holderList = tag.getList("Sequence0Holders", Tag.TAG_COMPOUND);
        for (int i = 0; i < holderList.size(); i++) {
            CompoundTag holderTag = holderList.getCompound(i);
            String pathwayName = holderTag.getString("Pathway");
            UUID holderUUID = holderTag.getUUID("Holder");
            data.pathwaySequence0Holders.put(pathwayName, holderUUID);
        }

        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag timerList = new ListTag();
        for (Map.Entry<UUID, Long> entry : playerTimers.entrySet()) {
            CompoundTag timerTag = new CompoundTag();
            timerTag.putUUID("UUID", entry.getKey());
            timerTag.putLong("Timer", entry.getValue());
            timerTag.putLong("LastLogin", lastLoginTime.getOrDefault(entry.getKey(), 0L));
            timerList.add(timerTag);
        }
        tag.put("PlayerTimers", timerList);

        ListTag holderList = new ListTag();
        for (Map.Entry<String, UUID> entry : pathwaySequence0Holders.entrySet()) {
            CompoundTag holderTag = new CompoundTag();
            holderTag.putString("Pathway", entry.getKey());
            holderTag.putUUID("Holder", entry.getValue());
            holderList.add(holderTag);
        }
        tag.put("Sequence0Holders", holderList);

        return tag;
    }

    public static Sequence0Data get(MinecraftServer server) {
        DimensionDataStorage storage = server.overworld().getDataStorage();
        return storage.computeIfAbsent(Sequence0Data::load, Sequence0Data::new, DATA_NAME);
    }

    public long getTimer(UUID playerUUID) {
        return playerTimers.getOrDefault(playerUUID, 0L);
    }

    public void resetTimer(UUID playerUUID) {
        playerTimers.put(playerUUID, 0L);
        setDirty();
    }

    public void updateTimerOnLogin(UUID playerUUID, long currentTime) {
        long lastLogin = lastLoginTime.getOrDefault(playerUUID, currentTime);
        long offlineTime = currentTime - lastLogin;
        long currentTimer = getTimer(playerUUID);

        playerTimers.put(playerUUID, currentTimer + offlineTime);
        lastLoginTime.put(playerUUID, currentTime);
        setDirty();
    }

    public void updateLastLoginTime(UUID playerUUID, long currentTime) {
        lastLoginTime.put(playerUUID, currentTime);
        setDirty();
    }

    public boolean shouldSetTag(UUID playerUUID) {
        return getTimer(playerUUID) >= 12000000L;
    }

    /**
     * Checks if a pathway already has a Sequence 0 holder
     * @param pathway The pathway to check
     * @return true if the pathway has a Sequence 0 holder, false otherwise
     */
    public boolean hasSequence0Holder(BeyonderClass pathway) {
        String pathwayName = pathway.getClass().getSimpleName();
        return pathwaySequence0Holders.containsKey(pathwayName);
    }

    /**
     * Gets the UUID of the current Sequence 0 holder for a pathway
     * @param pathway The pathway to check
     * @return The UUID of the holder, or null if no holder exists
     */
    @Nullable
    public UUID getSequence0Holder(BeyonderClass pathway) {
        String pathwayName = pathway.getClass().getSimpleName();
        return pathwaySequence0Holders.get(pathwayName);
    }

    /**
     * Attempts to claim Sequence 0 for a pathway
     * @param playerUUID The player attempting to claim Sequence 0
     * @param pathway The pathway being claimed
     * @return true if successfully claimed, false if already occupied
     */
    public boolean claimSequence0(UUID playerUUID, BeyonderClass pathway) {
        String pathwayName = pathway.getClass().getSimpleName();

        // Check if pathway already has a holder
        if (pathwaySequence0Holders.containsKey(pathwayName)) {
            UUID currentHolder = pathwaySequence0Holders.get(pathwayName);
            // If the current holder is the same player, allow it (they're already Sequence 0)
            if (currentHolder.equals(playerUUID)) {
                return true;
            }
            return false;
        }

        // Claim Sequence 0 for this pathway
        pathwaySequence0Holders.put(pathwayName, playerUUID);
        setDirty();
        return true;
    }


    public void releaseSequence0(UUID playerUUID, BeyonderClass pathway) {
        String pathwayName = pathway.getClass().getSimpleName();
        UUID currentHolder = pathwaySequence0Holders.get(pathwayName);
        if (currentHolder != null && currentHolder.equals(playerUUID)) {
            pathwaySequence0Holders.remove(pathwayName);
            playerTimers.remove(playerUUID);
            lastLoginTime.remove(playerUUID);
            setDirty();
        }
    }

    @Nullable
    public String getPlayerSequence0Pathway(UUID playerUUID) {
        for (Map.Entry<String, UUID> entry : pathwaySequence0Holders.entrySet()) {
            if (entry.getValue().equals(playerUUID)) {
                return entry.getKey();
            }
        }
        return null;
    }

    public static void sequence0DataLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Sequence0Data data = Sequence0Data.get(player.server);
            long currentTime = player.server.overworld().getGameTime();
            data.updateTimerOnLogin(player.getUUID(), currentTime);
            if (data.shouldSetTag(player.getUUID())) {
                BeyonderUtil.setSequence(player, 1);
            }
            data.resetTimer(player.getUUID());
        }
    }


    public static void sequence0DataLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Sequence0Data data = Sequence0Data.get(player.server);
            long currentTime = player.server.overworld().getGameTime();
            data.updateLastLoginTime(player.getUUID(), currentTime);
        }
    }
}