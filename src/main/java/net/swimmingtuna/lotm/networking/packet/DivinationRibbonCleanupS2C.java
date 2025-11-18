package net.swimmingtuna.lotm.networking.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import net.swimmingtuna.lotm.client.DivinationRibbonClient;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * Packet used to immediately clear all ribbons associated with a given divination task.
 */
public class DivinationRibbonCleanupS2C {

    private final UUID taskId;

    public DivinationRibbonCleanupS2C(UUID taskId) {
        this.taskId = taskId;
    }

    public DivinationRibbonCleanupS2C(FriendlyByteBuf buf) {
        this.taskId = buf.readUUID();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(this.taskId);
    }

    public void handle(Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DivinationRibbonClient.clearTask(this.taskId));
        ctx.setPacketHandled(true);
    }

    public static DivinationRibbonCleanupS2C decode(FriendlyByteBuf buf) {
        return new DivinationRibbonCleanupS2C(buf);
    }
}
