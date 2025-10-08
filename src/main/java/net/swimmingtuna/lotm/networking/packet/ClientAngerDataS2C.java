package net.swimmingtuna.lotm.networking.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import net.swimmingtuna.lotm.util.ClientData.ClientAngerData;
import net.swimmingtuna.lotm.util.ClientData.ClientWormOfStarData;

import java.util.function.Supplier;

public class ClientAngerDataS2C {
    private final int angerAmount;

    public ClientAngerDataS2C(int abilityNumber) {
        this.angerAmount = abilityNumber;
    }

    public ClientAngerDataS2C(FriendlyByteBuf buf) {
        this.angerAmount = buf.readInt();
    }

    public void toByte(FriendlyByteBuf buf) {
        buf.writeInt(angerAmount);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ClientAngerData.setAnger(angerAmount);
        });
        return true;
    }
}
