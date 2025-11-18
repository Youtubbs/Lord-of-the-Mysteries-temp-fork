package net.swimmingtuna.lotm.networking.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.swimmingtuna.lotm.networking.LOTMNetworkHandler;

import java.util.function.Supplier;

/** Client -> Server: request server-side suggestions for a prefix and optional type filter. */
public class SuggestionRequestC2S {
    private final String prefix;
    private final String typeFilter;

    public SuggestionRequestC2S(String prefix, String typeFilter) {
        this.prefix = prefix == null ? "" : prefix;
        this.typeFilter = typeFilter == null ? "all" : typeFilter;
    }

    public SuggestionRequestC2S(FriendlyByteBuf buf) {
        this.prefix = buf.readUtf(32767);
        this.typeFilter = buf.readUtf(256);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(this.prefix);
        buf.writeUtf(this.typeFilter);
    }

    public void handle(Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) return;
            // Reuse the server-side Astrolabe suggestion logic (cap and grouping) here.
            java.util.List<SuggestionResponseS2C.Entry> results = new java.util.ArrayList<>();
            String prefixLower = this.prefix.toLowerCase(java.util.Locale.ROOT);
            int limit = 0;

            try {
                if (this.typeFilter.equals("all") || this.typeFilter.equals("block")) {
                    for (net.minecraft.resources.ResourceLocation b : net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKeys()) {
                        if (limit >= 60) break;
                        String full = b.toString().toLowerCase(java.util.Locale.ROOT);
                        String path = b.getPath().toLowerCase(java.util.Locale.ROOT);
                        if (prefixLower.isEmpty() || full.contains(prefixLower) || path.contains(prefixLower)) {
                            results.add(new SuggestionResponseS2C.Entry(b.toString(), "block"));
                            limit++;
                        }
                    }
                }

                if ((this.typeFilter.equals("all") || this.typeFilter.equals("entity")) && limit < 80) {
                    for (net.minecraft.resources.ResourceLocation e : net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKeys()) {
                        if (limit >= 80) break;
                        String full = e.toString().toLowerCase(java.util.Locale.ROOT);
                        String path = e.getPath().toLowerCase(java.util.Locale.ROOT);
                        if (prefixLower.isEmpty() || full.contains(prefixLower) || path.contains(prefixLower)) {
                            results.add(new SuggestionResponseS2C.Entry(e.toString(), "entity"));
                            limit++;
                        }
                    }
                }

                if (player.getServer() != null && (this.typeFilter.equals("all") || this.typeFilter.equals("biome")) && limit < 120) {
                    net.minecraft.core.Registry<net.minecraft.world.level.biome.Biome> biomeReg = player.level().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME);
                    for (var entry : biomeReg.entrySet()) {
                        if (limit >= 120) break;
                        net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> k = entry.getKey();
                        String id = k.location().toString();
                        String path = k.location().getPath().toLowerCase(java.util.Locale.ROOT);
                        if (prefixLower.isEmpty() || id.toLowerCase(java.util.Locale.ROOT).contains(prefixLower) || path.contains(prefixLower)) {
                            results.add(new SuggestionResponseS2C.Entry(id, "biome"));
                            limit++;
                        }
                    }
                }

                if (player.getServer() != null && (this.typeFilter.equals("all") || this.typeFilter.equals("structure")) && limit < 200) {
                    net.minecraft.core.Registry<net.minecraft.world.level.levelgen.structure.Structure> sreg = player.level().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
                    for (var entry : sreg.entrySet()) {
                        if (limit >= 200) break;
                        net.minecraft.resources.ResourceKey<net.minecraft.world.level.levelgen.structure.Structure> rk = entry.getKey();
                        String id = rk.location().toString();
                        String path = rk.location().getPath().toLowerCase(java.util.Locale.ROOT);
                        if (prefixLower.isEmpty() || id.toLowerCase(java.util.Locale.ROOT).contains(prefixLower) || path.contains(prefixLower)) {
                            results.add(new SuggestionResponseS2C.Entry(id, "structure"));
                            limit++;
                        }
                    }
                }

                if (player.getServer() != null && (this.typeFilter.equals("all") || this.typeFilter.equals("poi")) && limit < 300) {
                    net.minecraft.core.Registry<net.minecraft.world.entity.ai.village.poi.PoiType> poiReg = player.level().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.POINT_OF_INTEREST_TYPE);
                    for (var entry : poiReg.entrySet()) {
                        if (limit >= 300) break;
                        net.minecraft.resources.ResourceKey<net.minecraft.world.entity.ai.village.poi.PoiType> rk = entry.getKey();
                        String id = rk.location().toString();
                        String path = rk.location().getPath().toLowerCase(java.util.Locale.ROOT);
                        if (prefixLower.isEmpty() || id.toLowerCase(java.util.Locale.ROOT).contains(prefixLower) || path.contains(prefixLower)) {
                            results.add(new SuggestionResponseS2C.Entry(id, "poi"));
                            limit++;
                        }
                    }
                }

                // players
                if ((this.typeFilter.equals("all") || this.typeFilter.equals("player")) && player.getServer() != null && limit < 360) {
                    var players = player.getServer().getPlayerList().getPlayers();
                    for (var p : players) {
                        if (limit >= 360) break;
                        String name = p.getGameProfile().getName();
                        if (prefixLower.isEmpty() || name.toLowerCase(java.util.Locale.ROOT).contains(prefixLower)) {
                            results.add(new SuggestionResponseS2C.Entry(name, "player"));
                            limit++;
                        }
                    }
                }
            } catch (Exception ignored) {}

            // cap results to reasonable size
            if (results.size() > 500) results = new java.util.ArrayList<>(results.subList(0, 500));

            LOTMNetworkHandler.sendToPlayer(new SuggestionResponseS2C(results), player);
        });
        ctx.setPacketHandled(true);
    }

    public static SuggestionRequestC2S decode(FriendlyByteBuf buf) {
        return new SuggestionRequestC2S(buf);
    }
}
