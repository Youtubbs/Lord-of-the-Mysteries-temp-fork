package net.swimmingtuna.lotm.networking.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.swimmingtuna.lotm.util.SpiritVisionHelper;

import java.util.function.Supplier;

public class SpiritVisionC2S {
    public SpiritVisionC2S() {

    }

    public SpiritVisionC2S(FriendlyByteBuf buf) {

    }

    public void toByte(FriendlyByteBuf buf) {}

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        ServerPlayer pPlayer = context.getSender();
        if (pPlayer != null) {
            context.enqueueWork(() -> SpiritVisionHelper.toggle(pPlayer));
        }
        context.setPacketHandled(true);
        return true;
    }
}

