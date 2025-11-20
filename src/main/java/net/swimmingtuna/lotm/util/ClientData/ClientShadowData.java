package net.swimmingtuna.lotm.util.ClientData;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public class ClientShadowData {
    private static final Map<UUID, Integer> shadowTimers = new HashMap<>();

    public static void setShadow(boolean value, UUID uuid, int timerTicks) {
        if (value) {
            int currentTimer = shadowTimers.getOrDefault(uuid, 0);
            if (timerTicks > currentTimer) {
                shadowTimers.put(uuid, timerTicks);
            }
        } else {
            shadowTimers.remove(uuid);
        }
    }

    public static boolean getShadow(UUID uuid) {
        return shadowTimers.containsKey(uuid) && shadowTimers.get(uuid) > 0;
    }

    public static void tick() {
        Iterator<Map.Entry<UUID, Integer>> iterator = shadowTimers.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Integer> entry = iterator.next();
            int newTimer = entry.getValue() - 1;
            if (newTimer <= 0) {
                iterator.remove();
            } else {
                entry.setValue(newTimer);
            }
        }
    }

    public static int getRemainingTicks(UUID uuid) {
        return shadowTimers.getOrDefault(uuid, 0);
    }

    public static void clearAll() {
        shadowTimers.clear();
    }
}