package net.swimmingtuna.lotm.networking.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;
import net.swimmingtuna.lotm.entity.TornadoEntity;
import net.swimmingtuna.lotm.init.EntityInit;
import net.swimmingtuna.lotm.util.BeyonderUtil;

import java.util.function.Supplier;

public class TornadoSailorC2S {
    public TornadoSailorC2S() {
    }

    public TornadoSailorC2S(FriendlyByteBuf buf) {
    }

    public void toByte(FriendlyByteBuf buf) {
    }

    public static void handle(TornadoSailorC2S msg, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                TornadoEntity tornado = new TornadoEntity(EntityInit.TORNADO_ENTITY.get(), player.level());
                tornado.setPickupEntities(false);
                tornado.setPickupBlock(false);
                int sequence = BeyonderUtil.getSequence(player);
                tornado.setTornadoRadius(8 - sequence);
                tornado.setTornadoHeight(8 - sequence);
                tornado.setTornadoLifecount(50 - (sequence * 5));
                Vec3 lookAngle = player.getLookAngle().scale(4);
                tornado.teleportTo(player.getX() + lookAngle.scale(0.5).x, player.getY() + lookAngle.scale(0.5).y, player.getZ() + lookAngle.scale(0.5).z);
                tornado.setTornadoMov(lookAngle.toVector3f());
                tornado.hurtMarked = true;
                tornado.setOwner(player);
                tornado.setTornadoRandom(false);
                tornado.setTickCheck(3);
                player.level().addFreshEntity(tornado);
            }
        });
        context.setPacketHandled(true);
    }
}
