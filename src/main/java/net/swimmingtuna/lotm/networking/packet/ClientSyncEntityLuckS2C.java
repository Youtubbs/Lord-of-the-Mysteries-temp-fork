package net.swimmingtuna.lotm.networking.packet;

import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class ClientSyncEntityLuckS2C {
    private final int entityId;
    private final double luck;
    private final double misfortune;

    public ClientSyncEntityLuckS2C(int entityId, double luck, double misfortune) {
        this.entityId = entityId;
        this.luck = luck;
        this.misfortune = misfortune;
    }

    public ClientSyncEntityLuckS2C(FriendlyByteBuf buf) {
        this.entityId = buf.readInt();
        this.luck = buf.readDouble();
        this.misfortune = buf.readDouble();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(entityId);
        buf.writeDouble(luck);
        buf.writeDouble(misfortune);
    }

    public static void handle(ClientSyncEntityLuckS2C msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return;

            Entity e = mc.level.getEntity(msg.entityId);
            if (e instanceof LivingEntity living) {
                var tag = living.getPersistentData();
                tag.putDouble("luck", msg.luck);
                tag.putDouble("misfortune", msg.misfortune);
            }
        });
        ctx.get().setPacketHandled(true);
    }

    public static ClientSyncEntityLuckS2C decode(FriendlyByteBuf buf) {
        int entityId = buf.readInt();
        double luck = buf.readDouble();
        double misfortune = buf.readDouble();
        return new ClientSyncEntityLuckS2C(entityId, luck, misfortune);
    }

}