package net.swimmingtuna.lotm.blocks.stations.condensation_chamber.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.swimmingtuna.lotm.blocks.StructureBlockEntity;
import net.swimmingtuna.lotm.blocks.stations.condensation_chamber.gui.CondensationChamberMenu;
import net.swimmingtuna.lotm.blocks.stations.condensation_chamber.recipe.CondensationChamberRecipe;
import net.swimmingtuna.lotm.init.BlockEntityInit;
import net.swimmingtuna.lotm.init.ItemInit;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animatable.instance.SingletonAnimatableInstanceCache;
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.core.object.PlayState;

import java.util.Optional;

public class CondensationChamberBlockEntity extends StructureBlockEntity implements GeoBlockEntity, MenuProvider {
    private final AnimatableInstanceCache cache = new SingletonAnimatableInstanceCache(this);
    private final ItemStackHandler itemHandler = new ItemStackHandler(5);

    private static final int MATERIAL_SLOT = 0;
    private static final int LIQUID_SLOT = 1;
    private static final int FLASK_SLOT = 2;
    private static final int FUEL_SLOT = 3;
    private static final int OUTPUT_SLOT = 4;

    private LazyOptional<IItemHandler> lazyItemHandler = LazyOptional.empty();

    protected final ContainerData data;
    private int progress = 0;
    private int maxProgress = 80;
    private int litTime = 0;
    private int maxLitTime = 0;

    public CondensationChamberBlockEntity(BlockPos pPos, BlockState pBlockState) {
        super(BlockEntityInit.CONDENSATION_CHAMBER_BLOCK_ENTITY.get(), pPos, pBlockState);
        this.data = new ContainerData() {
            @Override
            public int get(int pIndex) {
                return switch (pIndex){
                    case 0 -> CondensationChamberBlockEntity.this.progress;
                    case 1 -> CondensationChamberBlockEntity.this.maxProgress;
                    case 2 -> CondensationChamberBlockEntity.this.litTime;
                    case 3 -> CondensationChamberBlockEntity.this.maxLitTime;
                    default -> 0;
                };
            }

            @Override
            public void set(int pIndex, int pValue) {
                switch (pIndex){
                    case 0 -> CondensationChamberBlockEntity.this.progress = pValue;
                    case 1 -> CondensationChamberBlockEntity.this.maxProgress = pValue;
                    case 2 -> CondensationChamberBlockEntity.this.litTime = pValue;
                    case 3 -> CondensationChamberBlockEntity.this.maxLitTime = pValue;
                };
            }

            @Override
            public int getCount() {
                return 4;
            }
        };
    }

    @Override
    public void tick(Level level, BlockPos pos, BlockState state) {
        super.tick(level, pos, state);

        boolean hasRecipe = hasRecipe();
        controlOutputState();
        if(level != null && level.isClientSide()) {
            setChanged();
        }

        if (isLit()) {
            decreaseLitTick();
        }

        if (!isLit() && hasFuelOnSlot() && hasRecipe) {
            consumeFuel();
        }

        if (isLit() && hasRecipe) {
            increaseCraftingProgress();
            setChanged(level, pos, state);

            if (hasProgressFinished()) {
                craftItem();
                resetProgress(false);
            }
        }
        else {
            resetProgress(true);
        }
    }

    private void consumeFuel(){
        ItemStack fuel = itemHandler.getStackInSlot(FUEL_SLOT);
        int fuelTick = ForgeHooks.getBurnTime(fuel, null);

        if (fuelTick > 0) {
            ItemStack container = fuel.getCraftingRemainingItem();
            fuel.shrink(1);
            if (!container.isEmpty()) {
                itemHandler.setStackInSlot(FUEL_SLOT, container);
            }
            litTime = fuelTick;
            maxLitTime = fuelTick;
            setLitState(true);
            setChanged(level, worldPosition, getBlockState());
        }
    }

    private void decreaseLitTick(){
        if(litTime>0){
            litTime--;
            if(litTime == 0){
                setLitState(false);
            }
        }
    }

    private void increaseCraftingProgress(){
        if(progress == 0) setWorkingState(true);
        progress++;
    }

    private void craftItem(){
        Optional<CondensationChamberRecipe> recipe = getCurrentRecipe();
        ItemStack result = recipe.get().getResultItem(null);

        this.itemHandler.extractItem(MATERIAL_SLOT, 1, false);
        this.itemHandler.extractItem(FLASK_SLOT, 1, false);
        this.itemHandler.setStackInSlot(LIQUID_SLOT, recipe.get().getLiquidOutput(null));

        this.itemHandler.setStackInSlot(OUTPUT_SLOT, new ItemStack(result.getItem(),
                this.itemHandler.getStackInSlot(OUTPUT_SLOT).getCount() + result.getCount()));
    }

    private void resetProgress(boolean instant){
        if(instant){
            progress = 0;
        } else if(progress > 0){
            progress--;
        }

        if(progress == 0) setWorkingState(false);
    }

    private void setLitState(boolean lit){
        Level level = this.level;
        if(level != null && !level.isClientSide()){
            BlockState state = level.getBlockState(worldPosition);
            Block block = state.getBlock();
            if(block instanceof CondensationChamberBlock){
                level.setBlock(worldPosition, state.setValue(CondensationChamberBlock.LIT, lit), 3);
            }
        }
    }

    private void setWorkingState(boolean working){
        Level level = this.level;
        if(level != null && !level.isClientSide()){
            BlockState state = level.getBlockState(worldPosition);
            Block block = state.getBlock();
            if(block instanceof CondensationChamberBlock){
                level.setBlock(worldPosition, state.setValue(CondensationChamberBlock.WORKING, working), 3);
            }
        }
    }

    private void controlOutputState(){
        Level level = this.level;
        if(level != null && !level.isClientSide()){
            BlockState state = level.getBlockState(worldPosition);
            Block block = state.getBlock();
            if(block instanceof CondensationChamberBlock){
                boolean hasOutput = !itemHandler.getStackInSlot(OUTPUT_SLOT).isEmpty();
                if(hasOutput != state.getValue(CondensationChamberBlock.HAS_OUTPUT))level.setBlock(worldPosition, state.setValue(CondensationChamberBlock.HAS_OUTPUT, hasOutput), 3);
            }
        }
    }

    public boolean hasFuelOnSlot(){
        return ForgeHooks.getBurnTime(itemHandler.getStackInSlot(FUEL_SLOT), null) > 0;
    }

    public boolean isLit(){
        return litTime > 0;
    }

    public boolean hasRecipe(){
        Optional<CondensationChamberRecipe> recipe = getCurrentRecipe();

        if(recipe.isEmpty()) return false;

        ItemStack result = recipe.get().getResultItem(getLevel().registryAccess());

        boolean hasRecipe = canInsertAmountIntoOutputSlot(result.getCount()) && canInsertItemIntoOutputSlot(result.getItem());

        if(hasRecipe) recipe.ifPresent(r -> maxProgress = r.getDuration());

        return hasRecipe;
    }

    private Optional<CondensationChamberRecipe> getCurrentRecipe() {
        SimpleContainer inventory = new SimpleContainer(this.itemHandler.getSlots());

        for(int i = 0; i < itemHandler.getSlots(); i++){
            inventory.setItem(i, this.itemHandler.getStackInSlot(i));
        }

        return this.level.getRecipeManager().getRecipeFor(CondensationChamberRecipe.Type.INSTANCE, inventory, level);
    }

    private boolean canInsertItemIntoOutputSlot(Item item) {
        return this.itemHandler.getStackInSlot(OUTPUT_SLOT).isEmpty() || this.itemHandler.getStackInSlot(OUTPUT_SLOT).is(item);
    }

    private boolean canInsertAmountIntoOutputSlot(int count) {
        return this.itemHandler.getStackInSlot(OUTPUT_SLOT).isEmpty() || this.itemHandler.getStackInSlot(OUTPUT_SLOT).getCount() + count <= this.itemHandler.getStackInSlot(OUTPUT_SLOT).getMaxStackSize();
    }

    public boolean hasProgressFinished(){
        return progress == maxProgress;
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if(cap == ForgeCapabilities.ITEM_HANDLER && level != null){
            BlockPos masterPos = getMasterPos(worldPosition);
            BlockEntity masterEntity = level.getBlockEntity(masterPos);
            if(masterEntity instanceof CondensationChamberBlockEntity entity) {
                return entity.lazyItemHandler.cast();
            }
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        lazyItemHandler = LazyOptional.of(() -> itemHandler);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        lazyItemHandler.invalidate();
    }

    public void drops(){
        SimpleContainer inventory = new SimpleContainer(itemHandler.getSlots()+1);
        for(int i = 0; i < itemHandler.getSlots(); i++){
            inventory.setItem(i, itemHandler.getStackInSlot(i));
        }
        if(this.getMasterPos(this.worldPosition).equals(this.worldPosition))inventory.setItem(itemHandler.getSlots(), new ItemStack(ItemInit.CONDENSATION_CHAMBER.get()));
        Containers.dropContents(this.level, this.worldPosition, inventory);
    }

    @Override
    public Component getDisplayName() {
        return Component.literal("Condensation Chamber");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int pContainerId, Inventory pPlayerInventory, Player pPlayer) {
        return new CondensationChamberMenu(pContainerId, pPlayerInventory, this, this.data);
    }

    @Override
    public void saveAdditional(CompoundTag tag) {
        tag.put("inventory", itemHandler.serializeNBT());
        tag.putInt("condensation_chamber_progress", progress);
        tag.putInt("condensation_chamber_lit_time", litTime);
        tag.putInt("condensation_chamber_max_lit_time", maxLitTime);
        super.saveAdditional(tag);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        itemHandler.deserializeNBT(tag.getCompound("inventory"));
        progress = tag.getInt("condensation_chamber_progress");
        litTime = tag.getInt("condensation_chamber_lit_time");
        maxLitTime = tag.getInt("condensation_chamber_max_lit_time");
    }

    private boolean isDataLit(){
        if(level != null && level.getBlockState(worldPosition).getBlock() instanceof CondensationChamberBlock) return level.getBlockState(worldPosition).getValue(CondensationChamberBlock.LIT);
        return false;
    }

    private boolean isDataWorking(){
        if(level != null && level.getBlockState(worldPosition).getBlock() instanceof CondensationChamberBlock) return level.getBlockState(worldPosition).getValue(CondensationChamberBlock.WORKING);
        return false;
    }

    private boolean isDataOutput(){
        if(level != null && level.getBlockState(worldPosition).getBlock() instanceof CondensationChamberBlock) return level.getBlockState(worldPosition).getValue(CondensationChamberBlock.HAS_OUTPUT);
        return false;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "water_controller", 0, this::waterPredicate));
        controllers.add(new AnimationController<>(this, "flask_controller", 0, this::flaskPredicate));
        controllers.add(new AnimationController<>(this, "flask_liquid_controller", 0, this::flaskLiquidPredicate));
        controllers.add(new AnimationController<>(this, "lit_controller", 0, this::litPredicate));
        controllers.add(new AnimationController<>(this, "working_controller", 0, this::workingPredicate));
    }

    private PlayState waterPredicate(AnimationState<CondensationChamberBlockEntity> animationState) {
        AnimationController<CondensationChamberBlockEntity> controller = animationState.getController();
        if(!itemHandler.getStackInSlot(LIQUID_SLOT).isEmpty()) controller.setAnimation(RawAnimation.begin().then("water", Animation.LoopType.LOOP));
        else return PlayState.STOP;
        return PlayState.CONTINUE;
    }

    private PlayState flaskPredicate(AnimationState<CondensationChamberBlockEntity> animationState) {
        AnimationController<CondensationChamberBlockEntity> controller = animationState.getController();
        if(!itemHandler.getStackInSlot(FLASK_SLOT).isEmpty()) controller.setAnimation(RawAnimation.begin().then("flask", Animation.LoopType.LOOP));
        else return PlayState.STOP;
        return PlayState.CONTINUE;
    }

    private PlayState flaskLiquidPredicate(AnimationState<CondensationChamberBlockEntity> animationState) {
        AnimationController<CondensationChamberBlockEntity> controller = animationState.getController();
        if(isDataOutput()) controller.setAnimation(RawAnimation.begin().then("flask_liquid", Animation.LoopType.LOOP));
        else return PlayState.STOP;
        return PlayState.CONTINUE;
    }

    private PlayState litPredicate(AnimationState<CondensationChamberBlockEntity> animationState) {
        AnimationController<CondensationChamberBlockEntity> controller = animationState.getController();
        if(isDataLit()) controller.setAnimation(RawAnimation.begin().then("lit", Animation.LoopType.LOOP));
        else return PlayState.STOP;
        return PlayState.CONTINUE;
    }

    private PlayState workingPredicate(AnimationState<CondensationChamberBlockEntity> animationState) {
        AnimationController<CondensationChamberBlockEntity> controller = animationState.getController();
        if(isDataWorking()) controller.setAnimation(RawAnimation.begin().then("working", Animation.LoopType.LOOP));
        else return PlayState.STOP;
        return PlayState.CONTINUE;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
