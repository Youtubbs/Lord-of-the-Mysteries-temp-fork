package net.swimmingtuna.lotm.networking.packet;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import net.swimmingtuna.lotm.client.suggest.SuggestionClient;

import java.util.function.Supplier;

/** Server->Client: immediate locate result for a requested id. */
public class LocateResultS2C {
    private final String type;
    private final String id;
    private final BlockPos pos;
    private final boolean precise;

    public LocateResultS2C(String type, String id, BlockPos pos, boolean precise) {
        this.type = type;
        this.id = id;
        this.pos = pos;
        this.precise = precise;
    }

    public LocateResultS2C(FriendlyByteBuf buf) {
        this.type = buf.readUtf(64);
        this.id = buf.readUtf(32767);
        boolean has = buf.readBoolean();
        if (has) this.pos = new BlockPos(buf.readInt(), buf.readInt(), buf.readInt());
        else this.pos = null;
        this.precise = buf.readBoolean();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(this.type);
        buf.writeUtf(this.id);
        buf.writeBoolean(this.pos != null);
        if (this.pos != null) {
            buf.writeInt(this.pos.getX()); buf.writeInt(this.pos.getY()); buf.writeInt(this.pos.getZ());
        }
        buf.writeBoolean(this.precise);
    }

    public void handle(Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            // Push into the client suggestion cache as a special message so the GUI can show locate results.
            if (this.pos != null) {
                String s = (this.precise ? "[Precise] " : "[Noisy] ") + this.type + ": " + this.id + " -> " + this.pos.getX() + ", " + this.pos.getY() + ", " + this.pos.getZ();
                net.minecraft.client.Minecraft.getInstance().player.sendSystemMessage(net.minecraft.network.chat.Component.literal(s));
            } else {
                net.minecraft.client.Minecraft.getInstance().player.sendSystemMessage(net.minecraft.network.chat.Component.literal("No match found for " + this.id));
            }
        });
        ctx.setPacketHandled(true);
    }

    public static LocateResultS2C decode(FriendlyByteBuf buf) { return new LocateResultS2C(buf); }
}
