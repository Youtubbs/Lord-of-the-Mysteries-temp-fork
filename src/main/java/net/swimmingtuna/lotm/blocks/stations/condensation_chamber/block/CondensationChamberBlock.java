package net.swimmingtuna.lotm.blocks.stations.condensation_chamber.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;
import net.swimmingtuna.lotm.blocks.StructureBlock;
import net.swimmingtuna.lotm.init.BlockEntityInit;
import org.jetbrains.annotations.Nullable;

public class CondensationChamberBlock extends StructureBlock {

    public static final BooleanProperty LIT = BooleanProperty.create("lit");
    public static final BooleanProperty WORKING = BooleanProperty.create("working");
    public static final BooleanProperty HAS_OUTPUT = BooleanProperty.create("has_output");

    private static final int[][] STRUCTURE_PATTERN = {
            {2, 2},
            {2, 2},
            {1, 2}
    };

    public CondensationChamberBlock(Properties pProperties) {
        super(pProperties, STRUCTURE_PATTERN, new int[][][]{}, structureAxis.XY);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(LIT, false)
                .setValue(WORKING, false)
                .setValue(HAS_OUTPUT, false));
    }

    @Override
    public void onPlace(BlockState pState, Level pLevel, BlockPos pPos, BlockState pOldState, boolean pIsMoving) {
        super.onPlace(pState, pLevel, pPos, pOldState, pIsMoving);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pPos, BlockState pState) {
        return new CondensationChamberBlockEntity(pPos, pState);
    }

    @Override
    public RenderShape getRenderShape(BlockState pState) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public void onRemove(BlockState pState, Level pLevel, BlockPos pPos, BlockState pNewState, boolean pIsMoving) {
        if(pState.getBlock() != pNewState.getBlock()){
            BlockEntity blockEntity = pLevel.getBlockEntity(pPos);
            if(blockEntity instanceof CondensationChamberBlockEntity condensationChamberBlockEntity){
                condensationChamberBlockEntity.drops();
            }
        }

        super.onRemove(pState, pLevel, pPos, pNewState, pIsMoving);
    }

    @Override
    public InteractionResult use(BlockState pState, Level pLevel, BlockPos pPos, Player pPlayer, InteractionHand pHand, BlockHitResult pHit) {
        if(!pLevel.isClientSide()){
            BlockPos masterPos = ((CondensationChamberBlockEntity) pLevel.getBlockEntity(pPos)).getMasterPos(pPos);
            BlockEntity entity = pLevel.getBlockEntity(masterPos);
            if(entity instanceof CondensationChamberBlockEntity){
                NetworkHooks.openScreen(((ServerPlayer) pPlayer), (CondensationChamberBlockEntity)entity, masterPos);
            }else{
                throw new IllegalStateException("No container provider");
            }
        }
        return InteractionResult.sidedSuccess(pLevel.isClientSide());
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if(level.isClientSide()) return null;

        return createTickerHelper(type, BlockEntityInit.CONDENSATION_CHAMBER_BLOCK_ENTITY.get(),
                (pLevel, pPos, pState, pBlockEntity) -> pBlockEntity.tick(pLevel, pPos, pState));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIT, WORKING, HAS_OUTPUT);
    }
}
