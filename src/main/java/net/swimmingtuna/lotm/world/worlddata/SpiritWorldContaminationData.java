package net.swimmingtuna.lotm.world.worlddata;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.swimmingtuna.lotm.entity.Mobs.SpiritEaterEntity;
import net.swimmingtuna.lotm.init.EntityInit;
import net.swimmingtuna.lotm.init.ItemInit;
import net.swimmingtuna.lotm.util.BeyonderUtil;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

public class SpiritWorldContaminationData {

    private static final long SEED_OFFSET = 5314159265358979L;
    private static final int CONTAMINATION_CHANCE = 2000;

    public static boolean shouldBeContaminated(ServerLevel level, ChunkPos pos) {
        long worldSeed = level.getSeed();
        long chunkSeed = worldSeed ^ SEED_OFFSET;
        chunkSeed = chunkSeed * 31 + pos.x;
        chunkSeed = chunkSeed * 31 + pos.z;
        Random random = new Random(chunkSeed);
        return random.nextInt(CONTAMINATION_CHANCE) == 0;
    }

    public static boolean isChunkContaminated(ServerLevel level, ChunkPos pos) {
        ContaminatedChunkData data = level.getDataStorage()
                .computeIfAbsent(
                        ContaminatedChunkData::load,
                        ContaminatedChunkData::new,
                        "spiritworld_contamination"
                );

        return data.isContaminated(pos);
    }

    public static void onChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel serverLevel) {
            ChunkPos pos = event.getChunk().getPos();
            ContaminatedChunkData data = serverLevel.getDataStorage().computeIfAbsent(ContaminatedChunkData::load, ContaminatedChunkData::new, "spiritworld_contamination");
            if (!data.hasBeenChecked(pos)) {
                data.markAsChecked(pos);
                if (shouldBeContaminated(serverLevel, pos)) {
                    data.addContaminatedChunk(pos);
                    data.setDirty();
                }
            }
        }
    }

    public static void spawnSpiritEaters(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            return;
        }
        for (ServerLevel level : event.getServer().getAllLevels()) {
            if (level.getGameTime() % 100 != 0) {
                continue;
            }

            ContaminatedChunkData data = level.getDataStorage().computeIfAbsent(ContaminatedChunkData::load, ContaminatedChunkData::new, "spiritworld_contamination");
            for (ChunkPos pos : data.getContaminatedChunks()) {
                if (level.hasChunk(pos.x, pos.z)) {
                    if (isPlayerNearby(level, pos)) {
                        spawnAshParticles(level, pos);
                    }
                    if (level.getGameTime() % 2000 == 0) {
                        spawnSpiritEater(level, pos);
                    }
                }
            }
        }
    }

    private static boolean isPlayerNearby(ServerLevel level, ChunkPos chunkPos) {
        double chunkCenterX = chunkPos.getMinBlockX() + 8;
        double chunkCenterZ = chunkPos.getMinBlockZ() + 8;

        return level.players().stream()
                .anyMatch(player -> {
                    double dx = player.getX() - chunkCenterX;
                    double dz = player.getZ() - chunkCenterZ;
                    double distanceSq = dx * dx + dz * dz;
                    return distanceSq < 64 * 64;
                });
    }

    private static void spawnAshParticles(ServerLevel level, ChunkPos chunkPos) {
        Random random = new Random();
        for (int i = 0; i < 100; i++) {
            double x = chunkPos.getMinBlockX() + random.nextDouble() * 16;
            double z = chunkPos.getMinBlockZ() + random.nextDouble() * 16;
            double baseY = 100;
            double y = baseY + (random.nextDouble() * 20 - 10);
            level.sendParticles(ParticleTypes.ASH, x, y, z, 1, 0, 0, 0, 0.02);
        }
    }

    private static void spawnSpiritEater(ServerLevel level, ChunkPos chunkPos) {
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) {
            return;
        }
        Random random = new Random();
        int x = chunkPos.getMinBlockX() + random.nextInt(16);
        int z = chunkPos.getMinBlockZ() + random.nextInt(16);
        SpiritEaterEntity spiritEaterEntity = new SpiritEaterEntity(EntityInit.SPIRIT_EATER.get(), level);
        int y = (int) ((int) BeyonderUtil.findSurfaceY(spiritEaterEntity, x,z, Level.OVERWORLD) + BeyonderUtil.getRandomInRange(30));
        BlockPos spawnPos = new BlockPos(x, y, z);
        spiritEaterEntity.moveTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, 0.0F, 0.0F);
        spiritEaterEntity.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos), MobSpawnType.EVENT, null, null);
        level.addFreshEntity(spiritEaterEntity);
    }

    public static class ContaminatedChunkData extends SavedData {
        private final Set<ChunkPos> contaminatedChunks = new HashSet<>();
        private final Set<ChunkPos> checkedChunks = new HashSet<>();

        public ContaminatedChunkData() {
            super();
        }

        public static ContaminatedChunkData load(CompoundTag tag) {
            ContaminatedChunkData data = new ContaminatedChunkData();

            if (tag.contains("ContaminatedChunks")) {
                long[] positions = tag.getLongArray("ContaminatedChunks");
                for (long pos : positions) {
                    data.contaminatedChunks.add(new ChunkPos(pos));
                }
            }

            if (tag.contains("CheckedChunks")) {
                long[] positions = tag.getLongArray("CheckedChunks");
                for (long pos : positions) {
                    data.checkedChunks.add(new ChunkPos(pos));
                }
            }

            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            long[] contaminatedPositions = contaminatedChunks.stream()
                    .mapToLong(ChunkPos::toLong)
                    .toArray();
            tag.putLongArray("ContaminatedChunks", contaminatedPositions);

            long[] checkedPositions = checkedChunks.stream()
                    .mapToLong(ChunkPos::toLong)
                    .toArray();
            tag.putLongArray("CheckedChunks", checkedPositions);

            return tag;
        }

        public void addContaminatedChunk(ChunkPos pos) {
            contaminatedChunks.add(pos);
        }

        public void addContaminatedChunk(BlockPos pos) {
            contaminatedChunks.add(new ChunkPos(pos));
        }


        public boolean isContaminated(ChunkPos pos) {
            return contaminatedChunks.contains(pos);
        }

        public void markAsChecked(ChunkPos pos) {
            checkedChunks.add(pos);
        }

        public boolean hasBeenChecked(ChunkPos pos) {
            return checkedChunks.contains(pos);
        }

        public Set<ChunkPos> getContaminatedChunks() {
            return new HashSet<>(contaminatedChunks);
        }
    }

    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel serverLevel) {
            BlockPos pos = event.getPos();
            ChunkPos chunkPos = new ChunkPos(pos);
            if (event.getState().is(Blocks.DIRT)) {
                if (isChunkContaminated(serverLevel, chunkPos)) {
                    event.getLevel().destroyBlock(pos, false);
                    ItemStack spiritSoil = new ItemStack(ItemInit.SPIRIT_WORLD_SOIL.get());
                    ItemEntity itemEntity = new ItemEntity(
                            serverLevel,
                            pos.getX() + 0.5,
                            pos.getY() + 0.5,
                            pos.getZ() + 0.5,
                            spiritSoil
                    );
                    serverLevel.addFreshEntity(itemEntity);
                }
            }
        }
    }
}