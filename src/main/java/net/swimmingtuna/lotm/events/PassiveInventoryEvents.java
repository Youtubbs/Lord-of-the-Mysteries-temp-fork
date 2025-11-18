package net.swimmingtuna.lotm.events;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.item.passive.PassiveInventoryManager;

@Mod.EventBusSubscriber(modid = LOTM.MOD_ID)
public class PassiveInventoryEvents {
    private static final int RESYNC_INTERVAL_TICKS = 10;

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (!(event.player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        if (serverPlayer.tickCount % RESYNC_INTERVAL_TICKS != 0) {
            return;
        }
        PassiveInventoryManager.get().evaluate(serverPlayer);
    }
}
