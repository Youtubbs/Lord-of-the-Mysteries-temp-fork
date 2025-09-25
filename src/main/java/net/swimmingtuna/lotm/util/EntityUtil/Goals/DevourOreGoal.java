package net.swimmingtuna.lotm.util.EntityUtil.Goals;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.entity.GemDevouringWormEntity;

import java.util.EnumSet;

public class DevourOreGoal extends Goal {
    private final GemDevouringWormEntity worm;
    private BlockPos targetOre;
    private int devourTimer;
    private int maxDevourTime;

    public DevourOreGoal(GemDevouringWormEntity worm) {
        this.worm = worm;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        int random = this.worm.getRandom().nextInt(20);
        if (random != 0) {
            return false;
        }

        this.targetOre = findNearestOre();
        return this.targetOre != null;
    }

    @Override
    public boolean canContinueToUse() {
        if (this.targetOre == null) {
            return false;
        }

        BlockState blockState = this.worm.level().getBlockState(this.targetOre);
        return isValidOre(blockState) && this.worm.distanceToSqr(this.targetOre.getX() + 0.5, this.targetOre.getY() + 0.5, this.targetOre.getZ() + 0.5) < 64.0;
    }

    @Override
    public void start() {
        if (this.targetOre != null) {
            BlockState blockState = this.worm.level().getBlockState(this.targetOre);
            this.maxDevourTime = getDevourTimeForOre(blockState);
            this.devourTimer = 0;
            this.worm.getNavigation().moveTo(this.targetOre.getX() + 0.5, this.targetOre.getY() + 0.5, this.targetOre.getZ() + 0.5, 1.2);
        }
    }

    @Override
    public void stop() {
        this.targetOre = null;
        this.devourTimer = 0;
        this.maxDevourTime = 0;
    }

    @Override
    public void tick() {
        if (this.targetOre == null) {
            return;
        }
        double distance = this.worm.distanceToSqr(this.targetOre.getX() + 0.5, this.targetOre.getY() + 0.5, this.targetOre.getZ() + 0.5);
        if (distance > 3.0) {
            if (this.worm.tickCount % 20 == 0) {
                BlockPos wormPos = this.worm.blockPosition();
                BlockPos targetPos = this.targetOre;
                double deltaX = targetPos.getX() - wormPos.getX();
                double deltaY = targetPos.getY() - wormPos.getY();
                double deltaZ = targetPos.getZ() - wormPos.getZ();
                int stepX = deltaX > 0 ? 1 : (deltaX < 0 ? -1 : 0);
                int stepY = deltaY > 0 ? 1 : (deltaY < 0 ? -1 : 0);
                int stepZ = deltaZ > 0 ? 1 : (deltaZ < 0 ? -1 : 0);
                BlockPos nextPos = wormPos.offset(stepX, stepY, stepZ);
                BlockState nextBlockState = this.worm.level().getBlockState(nextPos);
                Block nextBlock = nextBlockState.getBlock();
                if (canPhaseThrough(nextBlock, nextBlockState)) {
                    this.worm.setPos(nextPos.getX() + 0.5, nextPos.getY() + 0.5, nextPos.getZ() + 0.5);
                } else {
                    this.worm.getNavigation().moveTo(this.targetOre.getX() + 0.5, this.targetOre.getY() + 0.5, this.targetOre.getZ() + 0.5, 1.2);
                }
            }
        } else {
            this.worm.getNavigation().stop();
            this.worm.setPos(this.targetOre.getX() + 0.5, this.targetOre.getY() + 0.5, this.targetOre.getZ() + 0.5);
            this.devourTimer++;
            if (this.devourTimer % 20 == 0) {
                this.worm.level().playSound(null, this.targetOre, SoundEvents.GENERIC_EAT, SoundSource.HOSTILE, 0.5f, 1.0f + this.worm.getRandom().nextFloat() * 0.2f);
            }
            if (this.devourTimer % 5 == 0) {
                BlockState blockState = this.worm.level().getBlockState(this.targetOre);
                this.worm.level().levelEvent(2001, this.targetOre, Block.getId(blockState));
            }
            if (this.devourTimer >= this.maxDevourTime) {
                devourOre();
            }
        }
    }

    private boolean canPhaseThrough(Block block, BlockState blockState) {
        if (block == Blocks.STONE || block == Blocks.DEEPSLATE) {
            return true;
        }
        if (isValidOre(blockState)) {
            return true;
        }
        ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(block);
        return blockId.getPath().toLowerCase().contains("stone");
    }

    private BlockPos findNearestOre() {
        BlockPos wormPos = this.worm.blockPosition();
        BlockPos bestPos = null;
        double bestDistance = Double.MAX_VALUE;
        int searchRange = 8;
        for (int x = -searchRange; x <= searchRange; x++) {
            for (int y = -searchRange; y <= searchRange; y++) {
                for (int z = -searchRange; z <= searchRange; z++) {
                    BlockPos pos = wormPos.offset(x, y, z);
                    BlockState blockState = this.worm.level().getBlockState(pos);
                    float destroySpeed = blockState.getDestroySpeed(this.worm.level(), pos);
                    if (destroySpeed >= 0 && destroySpeed <= 51 && isValidOre(blockState)) {
                        double distance = wormPos.distSqr(pos);
                        if (distance < bestDistance) {
                            bestDistance = distance;
                            bestPos = pos;
                        }
                    }
                }
            }
        }
        return bestPos;
    }

    @SuppressWarnings("deprecation")
    private boolean isValidOre(BlockState blockState) {
        float destroySpeed = blockState.getDestroySpeed(this.worm.level(), this.targetOre);
        if (destroySpeed >= 0 && destroySpeed <= 51) {
            Block block = blockState.getBlock();
            return block == Blocks.COAL_ORE || block == Blocks.DEEPSLATE_COAL_ORE ||
                    block == Blocks.IRON_ORE || block == Blocks.DEEPSLATE_IRON_ORE ||
                    block == Blocks.COPPER_ORE || block == Blocks.DEEPSLATE_COPPER_ORE ||
                    block == Blocks.GOLD_ORE || block == Blocks.DEEPSLATE_GOLD_ORE ||
                    block == Blocks.REDSTONE_ORE || block == Blocks.DEEPSLATE_REDSTONE_ORE ||
                    block == Blocks.LAPIS_ORE || block == Blocks.DEEPSLATE_LAPIS_ORE ||
                    block == Blocks.DIAMOND_ORE || block == Blocks.DEEPSLATE_DIAMOND_ORE ||
                    block == Blocks.EMERALD_ORE || block == Blocks.DEEPSLATE_EMERALD_ORE ||
                    blockState.is(BlockTags.COAL_ORES) || blockState.is(BlockTags.IRON_ORES) ||
                    blockState.is(BlockTags.COPPER_ORES) || blockState.is(BlockTags.GOLD_ORES) ||
                    blockState.is(BlockTags.REDSTONE_ORES) || blockState.is(BlockTags.LAPIS_ORES) ||
                    blockState.is(BlockTags.DIAMOND_ORES) || blockState.is(BlockTags.EMERALD_ORES);
        }
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(blockState.getBlock());
        return id.getPath().contains("ore");
    }


    private int getDevourTimeForOre(BlockState blockState) {
        float destroySpeed = blockState.getDestroySpeed(this.worm.level(), this.targetOre);
        int baseTime = Math.max(40, (int)(destroySpeed * 20));
        return Math.min(baseTime, 120);
    }

    private void devourOre() {
        if (this.targetOre == null) return;

        BlockState blockState = this.worm.level().getBlockState(this.targetOre);
        if (!isValidOre(blockState)) {
            return;
        }
        BlockState stoneState = blockState.getBlock().toString().contains("deepslate") ? Blocks.DEEPSLATE.defaultBlockState() : Blocks.STONE.defaultBlockState();
        this.worm.level().setBlock(this.targetOre, stoneState, 3);
        this.worm.level().playSound(null, this.targetOre, SoundEvents.GENERIC_EAT, SoundSource.HOSTILE, 1.0f, 0.8f);
        this.worm.onOreDevoured();
        for (GemDevouringWormEntity worm : this.worm.level().getEntitiesOfClass(GemDevouringWormEntity.class, this.worm.getBoundingBox().inflate(2))) {
            worm.setPos(this.targetOre.getX() + 0.5, this.targetOre.getY() + 1.2, this.targetOre.getZ() + 0.5);

        }
        this.targetOre = null;
        this.devourTimer = 0;
    }
}