package net.swimmingtuna.lotm.networking.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;
import net.swimmingtuna.lotm.networking.LOTMNetworkHandler;

import java.util.function.Supplier;

public class RequestEntityLuckC2S {
    private final int entityId;

    public RequestEntityLuckC2S(int entityId) {
        this.entityId = entityId;
    }

    public RequestEntityLuckC2S(FriendlyByteBuf buf) {
        this.entityId = buf.readInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(entityId);
    }

    public static RequestEntityLuckC2S decode(FriendlyByteBuf buf) {
        int entityId = buf.readInt();
        return new RequestEntityLuckC2S(entityId);
    }


    public static void handle(RequestEntityLuckC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sender = ctx.get().getSender();
            if (sender == null) return;
            ServerLevel level = sender.serverLevel();
            Entity entity = level.getEntity(msg.entityId);
            if (entity == null) return;

            var tag = entity.getPersistentData();
            double luck = tag.getDouble("luck");
            double misfortune = tag.getDouble("misfortune");

            LOTMNetworkHandler.sendToPlayer(
                    new ClientSyncEntityLuckS2C(entity.getId(), luck, misfortune),
                    sender
            );
        });
        ctx.get().setPacketHandled(true);
    }
}
