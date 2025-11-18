package net.swimmingtuna.lotm.networking.packet;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;
import net.swimmingtuna.lotm.client.AntiDivinationBubbleClient;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * Streams anti-divination bubble state to Spirit Vision clients.
 */
public class AntiDivinationBubbleUpdateS2C {

    private final UUID ownerId;
    private final ResourceKey<Level> dimension;
    private final Vec3 center;
    private final float radius;
    private final boolean active;
    private final int ttl;
    private final boolean hidden;
    private final float antiStrength;

    public AntiDivinationBubbleUpdateS2C(UUID ownerId, ResourceKey<Level> dimension, Vec3 center, float radius, boolean active, int ttl, boolean hidden, float antiStrength) {
        this.ownerId = ownerId;
        this.dimension = dimension;
        this.center = center;
        this.radius = radius;
        this.active = active;
        this.ttl = ttl;
        this.hidden = hidden;
        this.antiStrength = antiStrength;
    }

    public AntiDivinationBubbleUpdateS2C(FriendlyByteBuf buf) {
        this.ownerId = buf.readUUID();
        ResourceLocation location = buf.readResourceLocation();
        this.dimension = ResourceKey.create(Registries.DIMENSION, location);
        double x = buf.readDouble();
        double y = buf.readDouble();
        double z = buf.readDouble();
        this.center = new Vec3(x, y, z);
        this.radius = buf.readFloat();
        this.active = buf.readBoolean();
        this.ttl = buf.readVarInt();
        this.hidden = buf.readBoolean();
        this.antiStrength = buf.readFloat();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(ownerId);
        buf.writeResourceLocation(dimension.location());
        buf.writeDouble(center.x);
        buf.writeDouble(center.y);
        buf.writeDouble(center.z);
        buf.writeFloat(radius);
        buf.writeBoolean(active);
        buf.writeVarInt(Math.max(0, ttl));
        buf.writeBoolean(hidden);
        buf.writeFloat(antiStrength);
    }

    public void handle(Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> AntiDivinationBubbleClient.handleUpdate(ownerId, dimension, center, radius, active, ttl, hidden, antiStrength));
        ctx.setPacketHandled(true);
    }

    public static AntiDivinationBubbleUpdateS2C decode(FriendlyByteBuf buf) {
        return new AntiDivinationBubbleUpdateS2C(buf);
    }
}
