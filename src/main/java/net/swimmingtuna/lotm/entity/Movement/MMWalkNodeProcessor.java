package net.swimmingtuna.lotm.entity.Movement;

import com.google.common.collect.Sets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Target;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.Set;

public class MMWalkNodeProcessor extends WalkNodeEvaluator {

    @Override
    public Node getStart() {
        int y;
        AABB bounds = this.mob.getBoundingBox();
        if (this.canFloat() && this.mob.isInWater()) {
            y = (int) bounds.minY;
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(Mth.floor(this.mob.getX()), y, Mth.floor(this.mob.getZ()));
            Block block = this.level.getBlockState(pos).getBlock();
            while (block == Blocks.WATER) {
                y++;
                pos.setY(y);
                block = this.level.getBlockState(pos).getBlock();
            }
        } else if (this.mob.onGround()) {
            y = Mth.floor(bounds.minY + 0.5D);
        } else {
            y = Mth.floor(this.mob.getY());
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(Mth.floor(this.mob.getX()), y, Mth.floor(this.mob.getZ()));
            while (y > this.mob.level().getMinBuildHeight() &&
                    (this.level.getBlockState(pos).isAir() ||
                            this.level.getBlockState(pos).getBlock().isPossibleToRespawnInThis(this.level.getBlockState(pos)))) {
                y--;
                pos.setY(y);
            }
            y++;
        }

        float r = this.mob.getBbWidth() * 0.5F;
        int x = Mth.floor(this.mob.getX() - r);
        int z = Mth.floor(this.mob.getZ() - r);

        BlockPos checkPos = new BlockPos(x, y, z);
        if (this.mob.getPathfindingMalus(this.getBlockPathType(this.level, x, y, z, this.mob)) < 0.0F) {
            Set<BlockPos> diagonals = Sets.newHashSet();
            diagonals.add(new BlockPos((int) (bounds.minX - r), y, (int) (bounds.minZ - r)));
            diagonals.add(new BlockPos((int) (bounds.minX - r), y, (int) (bounds.maxZ + r)));
            diagonals.add(new BlockPos((int) (bounds.maxX + r), y, (int) (bounds.minZ - r)));
            diagonals.add(new BlockPos((int) (bounds.maxX + r), y, (int) (bounds.maxZ + r)));

            for (BlockPos p : diagonals) {
                BlockPathTypes pathnodetype = this.getBlockPathType(this.level, p.getX(), p.getY(), p.getZ(), this.mob);
                if (this.mob.getPathfindingMalus(pathnodetype) >= 0.0F) {
                    return this.getNode(p.getX(), p.getY(), p.getZ());
                }
            }
        }

        return this.getNode(x, y, z);
    }

    @Override
    public int getNeighbors(Node[] pathOptions, Node currentPoint) {
        int optionCount = 0;
        int step = 0;

        BlockPathTypes pathnodetype = this.getBlockPathType(this.level, currentPoint.x, currentPoint.y + 1, currentPoint.z, this.mob);
        if (this.mob.getPathfindingMalus(pathnodetype) >= 0.0F) {
            step = Mth.floor(Math.max(1.0F, this.mob.maxUpStep()));
        }

        BlockPos under = new BlockPos(currentPoint.x, currentPoint.y, currentPoint.z).below();
        double floor = currentPoint.y - (1.0D - this.level.getBlockState(under).getShape(this.level, under).max(Direction.Axis.Y));

        Node south = this.getNode(currentPoint.x, currentPoint.y, currentPoint.z + 1, step, floor, Direction.SOUTH, currentPoint);
        Node west = this.getNode(currentPoint.x - 1, currentPoint.y, currentPoint.z, step, floor, Direction.WEST, currentPoint);
        Node east = this.getNode(currentPoint.x + 1, currentPoint.y, currentPoint.z, step, floor, Direction.EAST, currentPoint);
        Node north = this.getNode(currentPoint.x, currentPoint.y, currentPoint.z - 1, step, floor, Direction.NORTH, currentPoint);

        if (south != null && !south.closed) {
            pathOptions[optionCount++] = south;
        }
        if (west != null && !west.closed) {
            pathOptions[optionCount++] = west;
        }
        if (east != null && !east.closed) {
            pathOptions[optionCount++] = east;
        }
        if (north != null && !north.closed) {
            pathOptions[optionCount++] = north;
        }

        boolean northPassable = north == null || north.type == BlockPathTypes.OPEN || north.costMalus != 0.0F;
        boolean southPassable = south == null || south.type == BlockPathTypes.OPEN || south.costMalus != 0.0F;
        boolean eastPassable = east == null || east.type == BlockPathTypes.OPEN || east.costMalus != 0.0F;
        boolean westPassable = west == null || west.type == BlockPathTypes.OPEN || west.costMalus != 0.0F;

        if (northPassable && westPassable) {
            Node northwest = this.getNode(currentPoint.x - 1, currentPoint.y, currentPoint.z - 1, step, floor, Direction.NORTH, currentPoint);
            if (northwest != null && !northwest.closed) {
                pathOptions[optionCount++] = northwest;
            }
        }

        if (northPassable && eastPassable) {
            Node northeast = this.getNode(currentPoint.x + 1, currentPoint.y, currentPoint.z - 1, step, floor, Direction.NORTH, currentPoint);
            if (northeast != null && !northeast.closed) {
                pathOptions[optionCount++] = northeast;
            }
        }

        if (southPassable && westPassable) {
            Node southwest = this.getNode(currentPoint.x - 1, currentPoint.y, currentPoint.z + 1, step, floor, Direction.SOUTH, currentPoint);
            if (southwest != null && !southwest.closed) {
                pathOptions[optionCount++] = southwest;
            }
        }

        if (southPassable && eastPassable) {
            Node southeast = this.getNode(currentPoint.x + 1, currentPoint.y, currentPoint.z + 1, step, floor, Direction.SOUTH, currentPoint);
            if (southeast != null && !southeast.closed) {
                pathOptions[optionCount++] = southeast;
            }
        }

        return optionCount;
    }

    @Nullable
    private Node getNode(int x, int y, int z, int step, double floor, Direction dir, Node currentPoint) {
        Node result = null;
        BlockPos pos = new BlockPos(x, y, z);
        BlockPos under = pos.below();
        double dirFloor = (double) y - (1.0D - this.level.getBlockState(under).getShape(this.level, under).max(Direction.Axis.Y));

        if (dirFloor - floor > 1.125D) {
            return null;
        }

        BlockPathTypes atNode = this.getBlockPathType(this.level, x, y, z, this.mob);
        float malus = this.mob.getPathfindingMalus(atNode);
        double r = this.mob.getBbWidth() / 2.0D;

        if (malus >= 0.0F) {
            result = this.getNode(x, y, z);
            result.type = atNode;
            result.costMalus = Math.max(result.costMalus, malus);
        }

        if (atNode == BlockPathTypes.WALKABLE) {
            return result;
        }

        if (result == null && step > 0 && atNode != BlockPathTypes.FENCE && atNode != BlockPathTypes.TRAPDOOR) {
            result = this.getNode(x, y + 1, z, step - 1, floor, dir, currentPoint);

            if (result != null && (result.type == BlockPathTypes.OPEN || result.type == BlockPathTypes.WALKABLE) && this.mob.getBbWidth() < 1.0F) {
                double px = (x - dir.getStepX()) + 0.5D;
                double pz = (z - dir.getStepZ()) + 0.5D;
                AABB axisalignedbb = new AABB(
                        px - r, y + 0.001D, pz - r,
                        px + r, y + this.mob.getBbHeight(), pz + r
                );

                VoxelShape floorShape = this.level.getBlockState(pos).getShape(this.level, pos);
                AABB collision = axisalignedbb.inflate(0.0D, floorShape.max(Direction.Axis.Y) - 0.002D, 0.0D);

                if (!this.level.noCollision(this.mob, collision)) {
                    result = null;
                }
            }
        }

        if (atNode == BlockPathTypes.OPEN) {
            // Account for node size
            AABB collision = new AABB(
                    x - r + this.entityWidth * 0.5D, y + 0.001D, z - r + this.entityDepth * 0.5D,
                    x + r + this.entityWidth * 0.5D, y + this.mob.getBbHeight(), z + r + this.entityDepth * 0.5D
            );

            if (!this.level.noCollision(this.mob, collision)) {
                return null;
            }

            if (this.mob.getBbWidth() >= 1.0F) {
                BlockPathTypes down = this.getBlockPathType(this.level, x, y - 1, z, this.mob);
                if (down == BlockPathTypes.BLOCKED) {
                    result = this.getNode(x, y, z);
                    result.type = BlockPathTypes.WALKABLE;
                    result.costMalus = Math.max(result.costMalus, malus);
                    return result;
                }
            }

            int fallDistance = 0;
            int minY = this.mob.level().getMinBuildHeight();

            while (y > minY && atNode == BlockPathTypes.OPEN) {
                y--;
                if (fallDistance++ >= this.mob.getMaxFallDistance()) {
                    return null;
                }

                atNode = this.getBlockPathType(this.level, x, y, z, this.mob);
                malus = this.mob.getPathfindingMalus(atNode);

                if (atNode != BlockPathTypes.OPEN && malus >= 0.0F) {
                    result = this.getNode(x, y, z);
                    result.type = atNode;
                    result.costMalus = Math.max(result.costMalus, malus);
                    break;
                }

                if (malus < 0.0F) {
                    return null;
                }
            }
        }

        return result;
    }
}