package net.swimmingtuna.lotm.entity.EntityGoals;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.swimmingtuna.lotm.entity.Mobs.GemDevouringWormEntity;

import java.util.*;

public class DevourOreGoal extends Goal {
    private final GemDevouringWormEntity worm;
    private BlockPos targetOre;
    private int devourTimer;
    private int maxDevourTime;
    private boolean isDevouring = false;

    private int pathfindingTimer = 0;
    private static final int MAX_PATHFINDING_TIME = 200;
    private static final Map<String, Long> excludedPositions = new HashMap<>();
    private static final long EXCLUSION_DURATION = 72000;
    private Queue<BlockPos> pathQueue = new LinkedList<>();
    private int stuckCounter = 0;
    private BlockPos lastPosition = null;

    public DevourOreGoal(GemDevouringWormEntity worm) {
        this.worm = worm;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        int random = this.worm.getRandom().nextInt(60);
        if (random != 0) {
            return false;
        }
        cleanExpiredExclusions();

        this.targetOre = findNearestOre();
        return this.targetOre != null;
    }

    @Override
    public boolean canContinueToUse() {
        if (this.targetOre == null) {
            return false;
        }

        BlockState blockState = this.worm.level().getBlockState(this.targetOre);
        boolean validOre = isValidOre(blockState);
        boolean withinRange = this.worm.distanceToSqr(this.targetOre.getX() + 0.5, this.targetOre.getY() + 0.5, this.targetOre.getZ() + 0.5) < 64.0;
        if (pathfindingTimer >= MAX_PATHFINDING_TIME && !isDevouring) {
            excludePosition(this.targetOre);
            return false;
        }

        return validOre && withinRange;
    }

    @Override
    public void start() {
        if (this.targetOre != null) {
            BlockState blockState = this.worm.level().getBlockState(this.targetOre);
            this.maxDevourTime = getDevourTimeForOre(blockState);
            this.devourTimer = 0;
            this.isDevouring = false;
            this.pathfindingTimer = 0;
            this.stuckCounter = 0;
            this.lastPosition = this.worm.blockPosition();
            this.pathQueue.clear();
            findPathToOre();
            this.worm.getNavigation().moveTo(this.targetOre.getX() + 0.5, this.targetOre.getY() + 0.5, this.targetOre.getZ() + 0.5, 1.2);
        }
    }

    @Override
    public void stop() {
        this.targetOre = null;
        this.devourTimer = 0;
        this.maxDevourTime = 0;
        this.isDevouring = false;
        this.pathfindingTimer = 0;
        this.stuckCounter = 0;
        this.lastPosition = null;
        this.pathQueue.clear();
        this.worm.setNoGravity(false);
    }

    @Override
    public void tick() {
        if (this.targetOre == null) {
            return;
        }
        if (!isDevouring) {
            pathfindingTimer++;
        }
        double distance = this.worm.distanceToSqr(this.targetOre.getX() + 0.5, this.targetOre.getY() + 0.5, this.targetOre.getZ() + 0.5);
        if (distance <= 3.0) {
            if (!this.isDevouring) {
                this.isDevouring = true;
                this.worm.setNoGravity(true);
            }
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
        } else {
            this.isDevouring = false;
            this.worm.setNoGravity(false);
            BlockPos currentPos = this.worm.blockPosition();
            if (this.lastPosition != null && this.lastPosition.equals(currentPos)) {
                this.stuckCounter++;
            } else {
                this.stuckCounter = 0;
                this.lastPosition = currentPos;
            }
            smartPathfinding();
        }
    }

    private void smartPathfinding() {
        BlockPos wormPos = this.worm.blockPosition();
        BlockPos targetPos = this.targetOre;
        if (!pathQueue.isEmpty() && stuckCounter < 20) {
            BlockPos nextStep = pathQueue.peek();
            if (wormPos.equals(nextStep)) {
                pathQueue.poll();
                if (!pathQueue.isEmpty()) {
                    nextStep = pathQueue.peek();
                } else {
                    if (wormPos.distSqr(targetPos) > 9.0) {
                        findPathToOre();
                    }
                    return;
                }
            }
            if (nextStep != null) {
                moveToPosition(nextStep);
                return;
            }
        }
        if (stuckCounter >= 20 || pathQueue.isEmpty()) {
            findPathToOre();
            stuckCounter = 0;
        }

        if (pathQueue.isEmpty()) {
            directMoveWithPhasing();
        }
    }

    private void findPathToOre() {
        pathQueue.clear();
        BlockPos start = this.worm.blockPosition();
        BlockPos target = this.targetOre;
        List<BlockPos> path = findPath3D(start, target, 16);
        pathQueue.addAll(path);
    }

    private List<BlockPos> findPath3D(BlockPos start, BlockPos target, int maxSteps) {
        List<BlockPos> path = new ArrayList<>();
        Set<BlockPos> visited = new HashSet<>();
        PriorityQueue<PathNode> openSet = new PriorityQueue<>(Comparator.comparingDouble(n -> n.fCost));
        Map<BlockPos, PathNode> allNodes = new HashMap<>();
        PathNode startNode = new PathNode(start, 0, start.distSqr(target));
        openSet.add(startNode);
        allNodes.put(start, startNode);
        int steps = 0;
        while (!openSet.isEmpty() && steps < maxSteps) {
            steps++;
            PathNode current = openSet.poll();
            if (current.pos.equals(target) || current.pos.distSqr(target) <= 4.0) {
                while (current.parent != null) {
                    path.add(0, current.pos);
                    current = current.parent;
                }
                break;
            }

            visited.add(current.pos);
            for (int x = -1; x <= 1; x++) {
                for (int y = -1; y <= 1; y++) {
                    for (int z = -1; z <= 1; z++) {
                        if (x == 0 && y == 0 && z == 0) {
                            continue;
                        }
                        BlockPos neighbor = current.pos.offset(x, y, z);
                        if (visited.contains(neighbor)) {
                            continue;
                        }
                        BlockState neighborState = this.worm.level().getBlockState(neighbor);
                        if (!canMoveThrough(neighbor, neighborState)) {
                            continue;
                        }
                        double tentativeG = current.gCost + current.pos.distSqr(neighbor);
                        PathNode neighborNode = allNodes.get(neighbor);
                        if (neighborNode == null) {
                            neighborNode = new PathNode(neighbor, tentativeG, neighbor.distSqr(target));
                            neighborNode.parent = current;
                            allNodes.put(neighbor, neighborNode);
                            openSet.add(neighborNode);
                        } else if (tentativeG < neighborNode.gCost) {
                            neighborNode.gCost = tentativeG;
                            neighborNode.fCost = tentativeG + neighborNode.hCost;
                            neighborNode.parent = current;
                        }
                    }
                }
            }
        }

        return path;
    }

    private boolean canMoveThrough(BlockPos pos, BlockState blockState) {
        Block block = blockState.getBlock();
        return canPhaseThrough(block, blockState);
    }

    private void moveToPosition(BlockPos pos) {
        BlockState blockState = this.worm.level().getBlockState(pos);
        if (canMoveThrough(pos, blockState)) {
            this.worm.setPos(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        }
    }

    private void directMoveWithPhasing() {
        if (this.worm.tickCount % 16 == 0) {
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
            if (canMoveThrough(nextPos, nextBlockState)) {
                this.worm.setPos(nextPos.getX() + 0.5, nextPos.getY() + 0.5, nextPos.getZ() + 0.5);
            } else {
                this.worm.getNavigation().moveTo(this.targetOre.getX() + 0.5, this.targetOre.getY() + 0.5, this.targetOre.getZ() + 0.5, 1.2);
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

    private void excludePosition(BlockPos pos) {
        String posKey = pos.getX() + "," + pos.getY() + "," + pos.getZ();
        long currentTime = this.worm.level().getGameTime();
        excludedPositions.put(posKey, currentTime + EXCLUSION_DURATION);
    }

    private void cleanExpiredExclusions() {
        long currentTime = this.worm.level().getGameTime();
        excludedPositions.entrySet().removeIf(entry -> entry.getValue() < currentTime);
    }

    private boolean isPositionExcluded(BlockPos pos) {
        String posKey = pos.getX() + "," + pos.getY() + "," + pos.getZ();
        Long exclusionTime = excludedPositions.get(posKey);
        if (exclusionTime == null) {
            return false;
        }

        long currentTime = this.worm.level().getGameTime();
        return exclusionTime > currentTime;
    }

    private BlockPos findNearestAirBlock(BlockPos center, int radius) {
        BlockPos bestPos = null;
        double bestDistance = Double.MAX_VALUE;

        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    BlockPos pos = center.offset(x, y, z);
                    BlockState blockState = this.worm.level().getBlockState(pos);

                    // Check if the block is air
                    if (blockState.isAir()) {
                        double distance = center.distSqr(pos);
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

    private BlockPos findNearestOre() {
        BlockPos wormPos = this.worm.blockPosition();
        BlockPos bestPos = null;
        double bestDistance = Double.MAX_VALUE;
        int searchRange = 8;

        for (int x = -searchRange; x <= searchRange; x++) {
            for (int y = -searchRange; y <= searchRange; y++) {
                for (int z = -searchRange; z <= searchRange; z++) {
                    BlockPos pos = wormPos.offset(x, y, z);
                    if (isPositionExcluded(pos)) {
                        continue;
                    }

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
        int baseTime = Math.max(40, (int) (destroySpeed * 20));
        return Math.min(baseTime, 120);
    }

    private void devourOre() {
        if (this.targetOre == null) return;
        BlockState blockState = this.worm.level().getBlockState(this.targetOre);
        if (!isValidOre(blockState)) {
            return;
        }

        // Store the ore that was eaten before replacing it
        Block oreBlock = blockState.getBlock();
        this.worm.addEatenOre(oreBlock);

        BlockState stoneState = blockState.getBlock().toString().contains("deepslate") ? Blocks.DEEPSLATE.defaultBlockState() : Blocks.STONE.defaultBlockState();
        this.worm.level().setBlock(this.targetOre, stoneState, 3);
        this.worm.level().playSound(null, this.targetOre, SoundEvents.GENERIC_EAT, SoundSource.HOSTILE, 1.0f, 0.8f);
        this.worm.onOreDevoured();
        BlockPos nearestAirBlock = findNearestAirBlock(this.targetOre, 3);
        if (nearestAirBlock != null) {
            for (GemDevouringWormEntity worm : this.worm.level().getEntitiesOfClass(GemDevouringWormEntity.class, this.worm.getBoundingBox().inflate(2))) {
                worm.setPos(nearestAirBlock.getX() + 0.5, nearestAirBlock.getY() + 0.5, nearestAirBlock.getZ() + 0.5);
                worm.setNoGravity(false);
            }
        } else {
            for (GemDevouringWormEntity worm : this.worm.level().getEntitiesOfClass(GemDevouringWormEntity.class, this.worm.getBoundingBox().inflate(2))) {
                worm.setPos(this.targetOre.getX() + 0.5, this.targetOre.getY() + 1.2, this.targetOre.getZ() + 0.5);
                worm.setNoGravity(false);
            }
        }

        if (!this.worm.level().isClientSide()) {
            this.worm.getPersistentData().putInt("wormCancelFallDistance", 20);
            this.worm.fallDistance = 0;
        }
        this.targetOre = null;
        this.devourTimer = 0;
        this.isDevouring = false;
        this.pathfindingTimer = 0;
        this.pathQueue.clear();
    }

    private static class PathNode {
        BlockPos pos;
        double gCost;
        double hCost;
        double fCost;
        PathNode parent;

        PathNode(BlockPos pos, double gCost, double hCost) {
            this.pos = pos;
            this.gCost = gCost;
            this.hCost = hCost;
            this.fCost = gCost + hCost;
        }
    }
}