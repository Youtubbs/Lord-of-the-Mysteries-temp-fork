package net.swimmingtuna.lotm.item.passive;

import net.minecraft.server.level.ServerPlayer;

public final class PassiveInventoryManager {
    private static final PassiveInventoryManager INSTANCE = new PassiveInventoryManager();

    private PassiveInventoryManager() {
    }

    public static PassiveInventoryManager get() {
        return INSTANCE;
    }

    public void evaluate(ServerPlayer serverPlayer) {
    }
}