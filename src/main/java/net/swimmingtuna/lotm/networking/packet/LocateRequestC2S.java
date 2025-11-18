package net.swimmingtuna.lotm.networking.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

import net.swimmingtuna.lotm.networking.LOTMNetworkHandler;
import net.swimmingtuna.lotm.item.divination.DivinationConfig;

/** Client->Server: immediate locate request for a type/id (structure/poi/biome). */
public class LocateRequestC2S {
    private final String type; // "structure","poi","biome"
    private final String id;

    public LocateRequestC2S(String type, String id) {
        this.type = type == null ? "" : type;
        this.id = id == null ? "" : id;
    }

    public LocateRequestC2S(FriendlyByteBuf buf) {
        this.type = buf.readUtf(64);
        this.id = buf.readUtf(32767);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(this.type);
        buf.writeUtf(this.id);
    }

    public void handle(Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            var player = ctx.getSender();
            if (player == null) return;
            try {
                net.minecraft.server.level.ServerPlayer sp = player;
                net.minecraft.server.MinecraftServer server = sp.getServer();
                if (server == null) return;
                net.minecraft.server.level.ServerLevel level = (net.minecraft.server.level.ServerLevel) sp.level();
                float divination = net.swimmingtuna.lotm.util.BeyonderUtil.getDivination(sp);
                int maxDistance = (int) (divination * 30.0);
                boolean reveal = divination >= DivinationConfig.COORD_FULL_PRECISION_LEVEL;

                if (this.type.equalsIgnoreCase("structure")) {
                    net.minecraft.resources.ResourceLocation rl;
                    try { rl = new net.minecraft.resources.ResourceLocation(this.id); } catch (Exception ex) { rl = null; }
                    if (rl == null) return;
                    int searchRadius = Math.max(64, maxDistance * 2);
                    net.minecraft.tags.TagKey<net.minecraft.world.level.levelgen.structure.Structure> tagKey = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.STRUCTURE, rl);
                    net.minecraft.core.BlockPos found = level.findNearestMapStructure(tagKey, sp.blockPosition(), searchRadius, false);
                    if (found != null) {
                        boolean announce = reveal;
                        net.minecraft.core.BlockPos toSend = found;
                        if (!announce) {
                            var noisy = net.swimmingtuna.lotm.item.divination.DivinationUtils.noisyPosition(new net.minecraft.world.phys.Vec3(found.getX(), found.getY(), found.getZ()), Math.max(8, maxDistance / 8.0), sp.getUUID().getMostSignificantBits());
                            toSend = new net.minecraft.core.BlockPos((int) noisy.x, (int) noisy.y, (int) noisy.z);
                        }
                        LOTMNetworkHandler.sendToPlayer(new LocateResultS2C(this.type, this.id, toSend, announce), sp);
                    } else {
                        LOTMNetworkHandler.sendToPlayer(new LocateResultS2C(this.type, this.id, null, false), sp);
                    }
                } else if (this.type.equalsIgnoreCase("poi")) {
                    net.minecraft.resources.ResourceLocation rl;
                    try { rl = new net.minecraft.resources.ResourceLocation(this.id); } catch (Exception ex) { rl = null; }
                    if (rl == null) return;
                    var poi = level.getPoiManager();
                    var center = sp.blockPosition();
                    int radius = Math.max(1, maxDistance);
                    final String rlStr = rl.toString();
                    @SuppressWarnings({"unchecked","rawtypes"})
                    java.util.Optional<net.minecraft.core.BlockPos> found = poi.findClosest((java.util.function.Predicate) (t -> {
                        try {
                            var r = (net.minecraft.core.Registry) level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.POINT_OF_INTEREST_TYPE);
                            var keyLoc = r.getKey(t);
                            if (keyLoc == null) return false;
                            String keyStr = keyLoc.toString();
                            return keyStr.equalsIgnoreCase(rlStr);
                        } catch (Throwable ex) { return false; }
                    }), center, radius, net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy.ANY);
                    if (found.isPresent()) {
                        var f = found.get();
                        boolean announce = reveal;
                        net.minecraft.core.BlockPos toSend = f;
                        if (!announce) {
                            var noisy = net.swimmingtuna.lotm.item.divination.DivinationUtils.noisyPosition(new net.minecraft.world.phys.Vec3(f.getX(), f.getY(), f.getZ()), Math.max(8, maxDistance / 8.0), sp.getUUID().getMostSignificantBits());
                            toSend = new net.minecraft.core.BlockPos((int) noisy.x, (int) noisy.y, (int) noisy.z);
                        }
                        LOTMNetworkHandler.sendToPlayer(new LocateResultS2C(this.type, this.id, toSend, announce), sp);
                    } else {
                        LOTMNetworkHandler.sendToPlayer(new LocateResultS2C(this.type, this.id, null, false), sp);
                    }
                } else if (this.type.equalsIgnoreCase("biome")) {
                    net.minecraft.core.Registry<net.minecraft.world.level.biome.Biome> biomeRegistry = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME);
                    net.minecraft.resources.ResourceLocation wantRl;
                    try { wantRl = new net.minecraft.resources.ResourceLocation(this.id); } catch (Exception ex) { wantRl = null; }
                    if (wantRl == null) return;
                    net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> targetBiomeKey = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME, wantRl);
                    net.minecraft.core.BlockPos origin = sp.blockPosition();
                    int radius = Math.max(128, maxDistance);
                    int step = 16;
                    net.minecraft.core.BlockPos closest = null;
                    double closestDist = Double.MAX_VALUE;
                    for (int dx = -radius; dx <= radius; dx += step) {
                        for (int dz = -radius; dz <= radius; dz += step) {
                            net.minecraft.core.BlockPos checkPos = origin.offset(dx, 0, dz);
                            var biomeAt = level.getBiome(checkPos).unwrapKey().orElse(null);
                            if (biomeAt != null && biomeAt.equals(targetBiomeKey)) {
                                double distSq = checkPos.distSqr(origin);
                                if (distSq < closestDist) {
                                    closest = checkPos; closestDist = distSq;
                                }
                            }
                        }
                    }
                    if (closest != null) {
                        boolean announce = reveal;
                        net.minecraft.core.BlockPos toSend = closest;
                        if (!announce) {
                            var noisy = net.swimmingtuna.lotm.item.divination.DivinationUtils.noisyPosition(new net.minecraft.world.phys.Vec3(closest.getX(), closest.getY(), closest.getZ()), Math.max(8, maxDistance / 8.0), sp.getUUID().getMostSignificantBits());
                            toSend = new net.minecraft.core.BlockPos((int) noisy.x, (int) noisy.y, (int) noisy.z);
                        }
                        LOTMNetworkHandler.sendToPlayer(new LocateResultS2C(this.type, this.id, toSend, announce), sp);
                    } else {
                        LOTMNetworkHandler.sendToPlayer(new LocateResultS2C(this.type, this.id, null, false), sp);
                    }
                }
            } catch (Throwable t) {
                // swallow and avoid crash
            }
        });
        ctx.setPacketHandled(true);
    }

    public static LocateRequestC2S decode(FriendlyByteBuf buf) { return new LocateRequestC2S(buf); }
}
