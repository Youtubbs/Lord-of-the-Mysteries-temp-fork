package net.swimmingtuna.lotm.client.suggest;

import java.util.ArrayList;
import java.util.List;

import net.swimmingtuna.lotm.networking.packet.SuggestionResponseS2C;

/** Client-side cache for the last suggestion list received from the server. */
public final class SuggestionClient {
    private static List<SuggestionResponseS2C.Entry> last = new ArrayList<>();

    private SuggestionClient() {}

    public static synchronized void setSuggestions(List<SuggestionResponseS2C.Entry> s) {
        last = s == null ? new ArrayList<>() : new ArrayList<>(s);
        // if GUI open, rebuild
        if (net.minecraft.client.Minecraft.getInstance().screen instanceof SuggestionScreen sc) sc.rebuildFromServer();
    }

    public static synchronized List<SuggestionResponseS2C.Entry> getSuggestions() {
        return new ArrayList<>(last);
    }
}
