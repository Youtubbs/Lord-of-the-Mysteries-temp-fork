package net.swimmingtuna.lotm.networking.packet;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import net.swimmingtuna.lotm.client.DivinationResultClient;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * Server->Client packet carrying a divination result summary for brief UI feedback.
 */
public class DivinationResultS2C {

    private final UUID taskId;
    private final BlockPos foundPos;
    private final int outlineEntityId;
    private final boolean announceCoords;

    public DivinationResultS2C(UUID taskId, BlockPos foundPos, int outlineEntityId, boolean announceCoords) {
        this.taskId = taskId;
        this.foundPos = foundPos;
        this.outlineEntityId = outlineEntityId;
        this.announceCoords = announceCoords;
    }

    public DivinationResultS2C(FriendlyByteBuf buf) {
        this.taskId = buf.readUUID();
        boolean hasPos = buf.readBoolean();
        if (hasPos) {
            double x = buf.readDouble();
            double y = buf.readDouble();
            double z = buf.readDouble();
            this.foundPos = new BlockPos((int) x, (int) y, (int) z);
        } else {
            this.foundPos = null;
        }
        this.outlineEntityId = buf.readInt();
        this.announceCoords = buf.readBoolean();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(this.taskId);
        buf.writeBoolean(this.foundPos != null);
        if (this.foundPos != null) {
            buf.writeDouble(this.foundPos.getX());
            buf.writeDouble(this.foundPos.getY());
            buf.writeDouble(this.foundPos.getZ());
        }
        buf.writeInt(this.outlineEntityId);
        buf.writeBoolean(this.announceCoords);
    }

    public void handle(Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            DivinationResultClient.setLastResult(this.taskId, this.foundPos, this.outlineEntityId, this.announceCoords);
        });
        ctx.setPacketHandled(true);
    }

    /** Decoder factory required by the network registration builder. */
    public static DivinationResultS2C decode(FriendlyByteBuf buf) {
        return new DivinationResultS2C(buf);
    }
}
