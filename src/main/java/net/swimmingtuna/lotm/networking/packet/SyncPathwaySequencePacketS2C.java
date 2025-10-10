package net.swimmingtuna.lotm.networking.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import net.swimmingtuna.lotm.beyonder.api.BeyonderClass;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import net.swimmingtuna.lotm.util.ClientData.ClientSequenceData;

import java.util.Map;
import java.util.function.Supplier;

public class SyncPathwaySequencePacketS2C {
    private final int sequence;
    private final String pathwayName;

    public SyncPathwaySequencePacketS2C(int sequence, BeyonderClass pathway) {
        this.sequence = sequence;
        this.pathwayName = getPathwayName(pathway);
    }

    public SyncPathwaySequencePacketS2C(FriendlyByteBuf buf) {
        this.sequence = buf.readInt();
        this.pathwayName = buf.readUtf();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(this.sequence);
        buf.writeUtf(this.pathwayName);
    }

    public int getCurrentSequence() {
        return sequence;
    }

    public BeyonderClass getPathway() {
        // Use your existing getPathwayByName method
        return BeyonderUtil.getPathwayByName(this.pathwayName);
    }

    // Helper method to get the name from BeyonderClass
    private static String getPathwayName(BeyonderClass pathway) {
        if (pathway == null) {
            return "Seer";
        }

        for (Map.Entry<String, BeyonderClass> entry : BeyonderUtil.NAME_TO_BEYONDER.entrySet()) {
            if (entry.getValue().getClass().equals(pathway.getClass())) {
                return entry.getKey();
            }
        }

        String className = pathway.getClass().getSimpleName();
        if (className.endsWith("Class")) {
            className = className.substring(0, className.length() - 5);
        }
        return className;
    }

    public static void handle(SyncPathwaySequencePacketS2C msg, Supplier<NetworkEvent.Context> contextSupplier) {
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