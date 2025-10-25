package net.swimmingtuna.lotm.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashSet;

public class StructureBlockEntity extends BlockEntity {
    protected HashSet<int[]> slavesRelativesPos = new HashSet<>();
    protected int deltaX = 0;
    protected int deltaY = 0;
    protected int deltaZ = 0;

    public StructureBlockEntity(BlockEntityType<?> pType, BlockPos pPos, BlockState pBlockState) {
        super(pType, pPos, pBlockState);
    }

    public void setSlavesRelativesPos(HashSet<int[]> relativesPos){
        slavesRelativesPos = relativesPos;
    }

    public HashSet<int[]> getSlavesRelativesPos(){
        return slavesRelativesPos;
    }

    public void setMasterPos(int x, int y, int z){
        deltaX = x;
        deltaY = y;
        deltaZ = z;
    }

    public BlockPos getMasterPos(BlockPos pos){
        return pos.offset(-deltaX, -deltaY, -deltaZ);
    }

    public void tick(Level level, BlockPos pos, BlockState state) {
        if (!level.isClientSide && level.getGameTime() % 5 == 0) {
            masterCheck(level, pos, state, this);
            slaveCheck(level, pos, state, this);
        }
    }

    protected static void masterCheck(Level level, BlockPos pos, BlockState state, StructureBlockEntity entity){
        if(state.getBlock() instanceof StructureBlock && state.getValue(StructureBlock.TYPE).equals(StructureBlock.getMasterType())){
            HashSet<int[]> slavesPos = entity.getSlavesRelativesPos();
            Direction direction = state.getValue(StructureBlock.FACING);

            for (int[] relativePos : slavesPos) {
                int[] rotatedPos = StructureBlock.getRotatedRelativePosition(relativePos[0], direction);
                int deltaX = rotatedPos[0];
                int deltaY = relativePos[1];
                int deltaZ = rotatedPos[1];

                BlockPos slavePos = pos.offset(deltaX, deltaY, deltaZ);
                BlockState slaveState = level.getBlockState(slavePos);
                Block slaveBlock = slaveState.getBlock();
                if(!slaveBlock.equals(state.getBlock()) || !slaveState.getValue(StructureBlock.TYPE).equals(StructureBlock.getSlaveType())){
                    level.destroyBlock(pos, true);
                    break;
                }
            }
        }
    }

    protected static void slaveCheck(Level level, BlockPos pos, BlockState state, StructureBlockEntity entity){
        if(state.getBlock() instanceof StructureBlock && state.getValue(StructureBlock.TYPE).equals(StructureBlock.getSlaveType())){
            BlockPos masterPos = entity.getMasterPos(pos);
            BlockState masterState = level.getBlockState(masterPos);
            Block masterBlock = masterState.getBlock();
            if(!masterBlock.equals(state.getBlock()) || !masterState.getValue(StructureBlock.TYPE).equals(StructureBlock.getMasterType())){
                level.destroyBlock(pos, false);
            }
        }
    }

    @Override
    public void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);

        ListTag list = new ListTag();
        for (int[] arr : slavesRelativesPos) {
            list.add(new IntArrayTag(arr));
        }
        tag.put("slavesRelativesPos", list);

        tag.putInt("deltaX", this.deltaX);
        tag.putInt("deltaY", this.deltaY);
        tag.putInt("deltaZ", this.deltaZ);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);

        slavesRelativesPos.clear();
        ListTag list = tag.getList("slavesRelativesPos", Tag.TAG_INT_ARRAY);
        for (int i = 0; i < list.size(); i++) {
            slavesRelativesPos.add(list.getIntArray(i));
        }

        this.deltaX = tag.getInt("deltaX");
        this.deltaY = tag.getInt("deltaY");
        this.deltaZ = tag.getInt("deltaZ");
    }
}
