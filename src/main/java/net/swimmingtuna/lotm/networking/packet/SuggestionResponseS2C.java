package net.swimmingtuna.lotm.networking.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import net.swimmingtuna.lotm.client.suggest.SuggestionClient;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Server -> Client: return suggestion list for GUI. */
public class SuggestionResponseS2C {
    public record Entry(String id, String type) {}

    private final List<Entry> suggestions;

    public SuggestionResponseS2C(List<Entry> suggestions) {
        this.suggestions = suggestions == null ? new ArrayList<>() : new ArrayList<>(suggestions);
    }

    public SuggestionResponseS2C(net.minecraft.network.FriendlyByteBuf buf) {
        int sz = buf.readInt();
        this.suggestions = new ArrayList<>(Math.max(0, sz));
        for (int i = 0; i < sz; i++) {
            String id = buf.readUtf(32767);
            String type = buf.readUtf(64);
            this.suggestions.add(new Entry(id, type));
        }
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(this.suggestions.size());
        for (Entry entry : this.suggestions) {
            buf.writeUtf(entry.id());
            buf.writeUtf(entry.type());
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            SuggestionClient.setSuggestions(this.suggestions);
        });
        ctx.setPacketHandled(true);
    }

    public static SuggestionResponseS2C decode(FriendlyByteBuf buf) { return new SuggestionResponseS2C(buf); }
}
