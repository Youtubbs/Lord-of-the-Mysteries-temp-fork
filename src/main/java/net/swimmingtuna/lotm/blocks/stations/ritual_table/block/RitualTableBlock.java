package net.swimmingtuna.lotm.blocks.stations.ritual_table.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;
import net.swimmingtuna.lotm.blocks.StructureBlock;
import net.swimmingtuna.lotm.blocks.stations.condensation_chamber.block.CondensationChamberBlockEntity;
import net.swimmingtuna.lotm.init.BlockEntityInit;
import org.jetbrains.annotations.Nullable;

public class RitualTableBlock extends StructureBlock {

    public static final IntegerProperty CANDLE = IntegerProperty.create("candle", 0, 3);
    public static final BooleanProperty PAPER = BooleanProperty.create("paper");

    private static final int[][] STRUCTURE_PATTERN = {
            {1, 2}
    };

    public RitualTableBlock(Properties pProperties) {
        super(pProperties, STRUCTURE_PATTERN, new int[][][]{}, structureAxis.XY);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(CANDLE, 0)
                .setValue(PAPER, false));
    }

    @Override
    public void onPlace(BlockState pState, Level pLevel, BlockPos pPos, BlockState pOldState, boolean pIsMoving) {
        super.onPlace(pState, pLevel, pPos, pOldState, pIsMoving);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pPos, BlockState pState) {
        return new RitualTableBlockEntity(pPos, pState);
    }

    @Override
    public RenderShape getRenderShape(BlockState pState) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public InteractionResult use(BlockState pState, Level pLevel, BlockPos pPos, Player pPlayer, InteractionHand pHand, BlockHitResult pHit) {
        if(!pLevel.isClientSide()){
            BlockPos masterPos = ((RitualTableBlockEntity) pLevel.getBlockEntity(pPos)).getMasterPos(pPos);
            BlockEntity entity = pLevel.getBlockEntity(masterPos);
            ItemStack itemStack = pPlayer.getMainHandItem();
            Item item = itemStack.getItem();
            if(entity instanceof RitualTableBlockEntity ritualTableBlockEntity){
                if(!pPlayer.isShiftKeyDown()) {
                    if (item == Items.FLINT_AND_STEEL) {
                        RitualTableBlockEntity.doRitual(pPlayer, ritualTableBlockEntity.getDataCandles(), ritualTableBlockEntity.getSacrifices(), ritualTableBlockEntity);
                    } else if (item == Items.CANDLE) {
                        if (ritualTableBlockEntity.setCandle()) itemStack.shrink(1);
                    } else if(item == Items.PAPER){
                        ritualTableBlockEntity.setPaper(itemStack);
                    } else {
                        ritualTableBlockEntity.setSacrificeItem(itemStack);
                    }
                } else {
                    ritualTableBlockEntity.removeLastItem();
                }
            } else {
                throw new IllegalStateException("No block entity found");
            }
        }
        return InteractionResult.sidedSuccess(pLevel.isClientSide());
    }

    @Override
    public void onRemove(BlockState pState, Level pLevel, BlockPos pPos, BlockState pNewState, boolean pIsMoving) {
        if(pState.getBlock() != pNewState.getBlock()){
            BlockEntity blockEntity = pLevel.getBlockEntity(pPos);
            if(blockEntity instanceof RitualTableBlockEntity ritualTableBlockEntity){
                ritualTableBlockEntity.drops();
            }
        }

        super.onRemove(pState, pLevel, pPos, pNewState, pIsMoving);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if(level.isClientSide()) return null;

        return createTickerHelper(type, BlockEntityInit.RITUAL_TABLE_BLOCK_ENTITY.get(),
                (pLevel, pPos, pState, pBlockEntity) -> pBlockEntity.tick(pLevel, pPos, pState));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(CANDLE, PAPER);
    }

}