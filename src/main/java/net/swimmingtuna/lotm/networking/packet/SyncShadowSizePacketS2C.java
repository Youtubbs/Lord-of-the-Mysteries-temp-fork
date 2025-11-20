package net.swimmingtuna.lotm.networking.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import net.swimmingtuna.lotm.util.ClientData.ClientShadowData;
import net.swimmingtuna.lotm.util.ClientData.ClientShouldntRenderInvisibilityData;

import java.util.UUID;
import java.util.function.Supplier;

public class SyncShadowSizePacketS2C {
    private final boolean shouldHaveBigShadow;
    private final UUID livingUUID;
    private final int shadowTimer;

    public SyncShadowSizePacketS2C(boolean shouldHaveBigShadow, UUID livingUUID, int shadowTimer) {
        this.shouldHaveBigShadow = shouldHaveBigShadow;
        this.livingUUID = livingUUID;
        this.shadowTimer = shadowTimer;
    }

    public SyncShadowSizePacketS2C(FriendlyByteBuf buf) {
        this.shouldHaveBigShadow = buf.readBoolean();
        this.livingUUID = buf.readUUID();
        this.shadowTimer = buf.readInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(this.shouldHaveBigShadow);
        buf.writeUUID(this.livingUUID);
        buf.writeInt(this.shadowTimer);
    }

    public static void handle(SyncShadowSizePacketS2C msg, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ClientShadowData.setShadow(msg.shouldHaveBigShadow, msg.livingUUID, msg.shadowTimer);
        });
        context.setPacketHandled(true);
    }
}
