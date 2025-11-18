package net.swimmingtuna.lotm.events;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;
import net.swimmingtuna.lotm.item.divination.DivinationConfig;
import net.swimmingtuna.lotm.item.divination.task.AntiDivinationBubbleManager;
import net.swimmingtuna.lotm.item.divination.task.DivinationTaskManager;
import net.swimmingtuna.lotm.LOTM;

/**
 * Server tick handler for divination tasks. Ticks the DivinationTaskManager
 * once per server END tick for every loaded server level. Additionally runs
 * an interference scan every INTERFERENCE_INTERVAL ticks to reduce per-tick cost.
 */
@Mod.EventBusSubscriber(modid = LOTM.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class DivinationTickEvents {

    private static int tickCounter = 0;
    private static final int INTERFERENCE_INTERVAL = 20; // run interference scan every 20 ticks

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;

        tickCounter++;
        boolean clientOnly = DivinationConfig.CLIENTSIDE_ONLY;

        for (ServerLevel level : server.getAllLevels()) {
            if (!clientOnly) {
                AntiDivinationBubbleManager.get().tick(level);
            }
            // advance regular per-level task work
            DivinationTaskManager.get().tickAll(level);

            // run less-frequent interference scan
            if (!clientOnly && tickCounter % INTERFERENCE_INTERVAL == 0) {
                DivinationTaskManager.get().runInterferenceScan(level);
            }
        }

        if (tickCounter >= Integer.MAX_VALUE - 1000) tickCounter = 0;
    }
}
