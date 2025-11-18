package net.swimmingtuna.lotm.client.suggest;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientChatEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.swimmingtuna.lotm.networking.LOTMNetworkHandler;
import net.swimmingtuna.lotm.networking.packet.SuggestionRequestC2S;

/**
 * Client-side chat handler that opens the suggestions GUI when the player types
 * exactly "suggestionsGUI". The event is cancelled so the message is not sent.
 */
@Mod.EventBusSubscriber(value = Dist.CLIENT)
public class SuggestionGuiHandler {

    @SubscribeEvent
    public static void onClientChat(ClientChatEvent event) {
        String msg = event.getMessage().trim();
        if (msg.equalsIgnoreCase("suggestionsGUI")) {
            // Cancel sending the chat message and open the GUI
            event.setCanceled(true);
            // Ask server for authoritative suggestions then open GUI
            LOTMNetworkHandler.sendToServer(new SuggestionRequestC2S("", "all"));
            Minecraft.getInstance().setScreen(new SuggestionScreen());
        }
    }
}
