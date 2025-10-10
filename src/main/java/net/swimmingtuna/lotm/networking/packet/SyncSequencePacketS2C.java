package net.swimmingtuna.lotm.networking.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkEvent;
import net.swimmingtuna.lotm.beyonder.api.BeyonderClass;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.util.ClientData.ClientSequenceData;

import java.util.function.Supplier;

public class SyncSequencePacketS2C {
    private final int sequence;
    private final ResourceLocation pathwayId;

    public SyncSequencePacketS2C(int sequence, BeyonderClass pathway) {
        this.sequence = sequence;
        this.pathwayId = BeyonderClassInit.getRegistry().getKey(pathway);
    }

    public SyncSequencePacketS2C(FriendlyByteBuf buf) {
        this.sequence = buf.readInt();
        this.pathwayId = buf.readResourceLocation();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(this.sequence);
        buf.writeResourceLocation(this.pathwayId);
    }

    public int getCurrentSequence() {
        return sequence;
    }

    public BeyonderClass getPathway() {
        return BeyonderClassInit.getRegistry().getValue(pathwayId);
    }

    public static void handle(SyncSequencePacketS2C msg, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ClientSequenceData.setCurrentSequence(msg.getCurrentSequence());
            BeyonderClass pathway = msg.getPathway();
            if (pathway != null) {
                ClientSequenceData.setCurrentPathway(pathway);
            }
        });
        context.setPacketHandled(true);
    }
}