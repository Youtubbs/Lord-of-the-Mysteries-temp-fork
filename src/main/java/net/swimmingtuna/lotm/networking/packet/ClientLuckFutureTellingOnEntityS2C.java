package net.swimmingtuna.lotm.networking.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkEvent;
import net.swimmingtuna.lotm.util.ClientData.ClientProphecyData;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class ClientLuckFutureTellingOnEntityS2C {
    private final List<Object> messages;

    public ClientLuckFutureTellingOnEntityS2C(List<Object> messages) {
        this.messages = messages;
    }

    public ClientLuckFutureTellingOnEntityS2C(FriendlyByteBuf buf) {
        int size = buf.readInt();
        this.messages = new ArrayList<>();

        for (int i = 0; i < size; i++) {
            byte type = buf.readByte(); // 0 = Component, 1 = ResourceLocation
            if (type == 0) {
                this.messages.add(buf.readComponent());
            } else if (type == 1) {
                this.messages.add(buf.readResourceLocation());
            }
        }
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(messages.size());
        for (Object obj : messages) {
            if (obj instanceof Component component) {
                buf.writeByte(0);
                buf.writeComponent(component);
            } else if (obj instanceof ResourceLocation location) {
                buf.writeByte(1);
                buf.writeResourceLocation(location);
            }
        }
    }

    public static void handle(ClientLuckFutureTellingOnEntityS2C msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ClientProphecyData.setMessage(msg.messages);
        });
        ctx.get().setPacketHandled(true);
    }

    public static ClientLuckFutureTellingOnEntityS2C decode(FriendlyByteBuf buf) {
        int size = buf.readInt();
        List<Object> messages = new ArrayList<>();

        for (int i = 0; i < size; i++) {
            byte type = buf.readByte();
            if (type == 0) {
                messages.add(buf.readComponent());
            } else if (type == 1) {
                messages.add(buf.readResourceLocation());
            }
        }

        return new ClientLuckFutureTellingOnEntityS2C(messages);
    }
}
