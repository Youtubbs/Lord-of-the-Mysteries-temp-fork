package net.swimmingtuna.lotm.networking.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.swimmingtuna.lotm.item.divination.DivinationItemBase;

import java.util.function.Supplier;

/**
 * Syncs the current Spirit Vision toggle state down to the client.
 */
public class SpiritVisionStateS2C {
    private final boolean active;

    public SpiritVisionStateS2C(boolean active) {
        this.active = active;
    }

    public SpiritVisionStateS2C(FriendlyByteBuf buf) {
        this.active = buf.readBoolean();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(this.active);
    }

    public static SpiritVisionStateS2C decode(FriendlyByteBuf buf) {
        return new SpiritVisionStateS2C(buf);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> DivinationItemBase.SPIRIT_VISION = this.active));
        context.setPacketHandled(true);
        return true;
    }
}
