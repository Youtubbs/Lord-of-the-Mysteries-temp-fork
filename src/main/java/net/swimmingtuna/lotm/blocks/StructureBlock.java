package net.swimmingtuna.lotm.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.swimmingtuna.lotm.init.BlockEntityInit;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;

enum Type implements StringRepresentable {
    MASTER("master"),
    SLAVE("slave");

    String name;

    Type(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}

public class StructureBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<Type> TYPE = EnumProperty.create("type", Type.class);


    protected final int[][] XYDimensions;
    protected final int[][][] XYZDimensions;
    protected final structureAxis axis;

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pPos, BlockState pState) {
        return null;
    }

    public enum structureAxis{
        XY,
        XYZ
    }

    public StructureBlock(Properties pProperties, int[][] xyDimensions, int[][][] xyzDimensions, structureAxis axis) {
        super(pProperties);
        this.registerDefaultState(this.getStateDefinition().any()
                .setValue(FACING, Direction.NORTH)
                .setValue(TYPE, Type.MASTER));
        XYDimensions = xyDimensions;
        XYZDimensions = xyzDimensions;
        this.axis = axis;
    }

    public static Type getMasterType(){
        return Type.MASTER;
    }

    public static Type getSlaveType(){
        return Type.SLAVE;
    }

    public int[][] getXYDimensions(){
        return this.XYDimensions;
    }

    public structureAxis getAxis(){
        return this.axis;
    }

    public static Type getType(BlockState state){
        if(!(state.getBlock() instanceof StructureBlock)) return Type.MASTER;
        return state.getValue(TYPE);
    }

    public static Direction getDir(BlockState state){
        if(!(state.getBlock() instanceof StructureBlock)) return Direction.NORTH;
        return state.getValue(FACING);
    }

    public static boolean isMaster(BlockState state){
        if(!(state.getBlock() instanceof StructureBlock)) return false;
        return getType(state).equals(Type.MASTER);
    }

    public static boolean isSlave(BlockState state){
        if(!(state.getBlock() instanceof StructureBlock)) return false;
        return getType(state).equals(Type.SLAVE);
    }

    private HashSet<int[]> getXYPositions(){
        HashSet<int[]> slaveRelativePositions = new HashSet<>();

        if (this.axis.equals(structureAxis.XY)) {
            int[][] dimensions = getXYDimensions();
            int masterX = -1, masterY = -1;

            outerLoop:
            for(int y = 0; y < dimensions.length; y++){
                for(int x = 0; x < dimensions[0].length; x++){
                    if (dimensions[y][x] == 1){
                        masterY = y;
                        masterX = x;
                        break outerLoop;
                    }
                }
            }

            if (masterX != -1 && masterY != -1) {
                int masterMinecraftY = dimensions.length - 1 - masterY;

                for(int y = 0; y < dimensions.length; y++){
                    for(int x = 0; x < dimensions[0].length; x++){
                        if (dimensions[y][x] == 2){
                            int slaveMinecraftY = dimensions.length - 1 - y;

                            int relativeX = x - masterX;
                            int relativeY = slaveMinecraftY - masterMinecraftY;

                            slaveRelativePositions.add(new int[]{relativeX, relativeY});
                        }
                    }
                }
            }
        }

        return slaveRelativePositions;
    }

    public static int[] getRotatedRelativePosition(int delta, Direction direction){
        int deltaX = 0;
        int deltaZ = 0;
        switch (direction){
            case NORTH -> deltaX = -delta;
            case SOUTH -> deltaX = delta;
            case WEST -> deltaZ = delta;
            case EAST -> deltaZ = -delta;
        }
        return new int[] {deltaX, deltaZ};
    }

    private boolean canBePlaced(BlockPos pos, Level level, Direction direction){
        if (this.getAxis().equals(structureAxis.XY)) {
            HashSet<int[]> slavePositions = getXYPositions();

            for (int[] relativePos : slavePositions) {
                int[] rotatedPos = getRotatedRelativePosition(relativePos[0], direction);
                int deltaX = rotatedPos[0];
                int deltaY = relativePos[1];
                int deltaZ = rotatedPos[1];

                BlockPos slavePos = pos.offset(deltaX, deltaY, deltaZ);
                if(!level.getBlockState(slavePos).canBeReplaced()) return false;
            }
        }
        return true;
    }

    private void buildStructure(BlockPos pos, Level level, Direction direction){
        if (this.getAxis().equals(structureAxis.XY)) {
            HashSet<int[]> slavePositions = getXYPositions();

            for (int[] relativePos : slavePositions) {
                int[] rotatedPos = getRotatedRelativePosition(relativePos[0], direction);
                int deltaX = rotatedPos[0];
                int deltaY = relativePos[1];
                int deltaZ = rotatedPos[1];

                BlockPos slavePos = pos.offset(deltaX, deltaY, deltaZ);
                BlockState slaveState = this.defaultBlockState().setValue(TYPE, Type.SLAVE);
                level.setBlock(slavePos, slaveState, Block.UPDATE_ALL);
                if(level.getBlockEntity(slavePos) instanceof StructureBlockEntity slaveEntity) slaveEntity.setMasterPos(deltaX, deltaY, deltaZ);
            }
        }
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level pLevel, BlockState pState, BlockEntityType<T> pBlockEntityType) {
        return super.getTicker(pLevel, pState, pBlockEntityType);
    }

    @Override
    public void onPlace(BlockState pState, Level level, BlockPos pos, BlockState pOldState, boolean pIsMoving) {
        super.onPlace(pState, level, pos, pOldState, pIsMoving);
        if(!level.isClientSide && isMaster(pState)){
            if(level.getBlockEntity(pos) instanceof StructureBlockEntity masterEntity) masterEntity.setSlavesRelativesPos(getXYPositions());
            buildStructure(pos, level, getDir(pState));
        }
    }

    @Override
    public RenderShape getRenderShape(BlockState pState) {
        return RenderShape.MODEL;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, TYPE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        if(!canBePlaced(context.getClickedPos(), context.getLevel(), context.getHorizontalDirection().getOpposite())) return null;
        return this.defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(TYPE, Type.MASTER);
    }
}