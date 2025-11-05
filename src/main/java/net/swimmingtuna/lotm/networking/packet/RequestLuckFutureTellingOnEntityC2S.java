package net.swimmingtuna.lotm.networking.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.network.NetworkEvent;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Monster.LuckFutureTelling;
import net.swimmingtuna.lotm.networking.LOTMNetworkHandler;

import java.util.function.Supplier;

public class RequestLuckFutureTellingOnEntityC2S {
    private final int entityId;
    private final boolean isThirdPerson;

    public RequestLuckFutureTellingOnEntityC2S(int entityId, boolean isThirdPerson) {
        this.entityId = entityId;
        this.isThirdPerson = isThirdPerson;
    }

    public RequestLuckFutureTellingOnEntityC2S(FriendlyByteBuf buf) {
        this.entityId = buf.readInt();
        this.isThirdPerson = buf.readBoolean();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(entityId);
        buf.writeBoolean(isThirdPerson);
    }

    public static RequestLuckFutureTellingOnEntityC2S decode(FriendlyByteBuf buf) {
        int entityId = buf.readInt();
        boolean isThirdPerson = buf.readBoolean();
        return new RequestLuckFutureTellingOnEntityC2S(entityId, isThirdPerson);
    }

    public static void handle(RequestLuckFutureTellingOnEntityC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sender = ctx.get().getSender();
            if (sender == null) return;
            ServerLevel level = sender.serverLevel();
            Entity entity = level.getEntity(msg.entityId);
            if (entity == null) return;
            LOTMNetworkHandler.sendToPlayer(
                    new ClientLuckFutureTellingOnEntityS2C(LuckFutureTelling.displayProphecies((LivingEntity) entity, msg.isThirdPerson)),
                    sender
            );
        });
        ctx.get().setPacketHandled(true);
    }

}
