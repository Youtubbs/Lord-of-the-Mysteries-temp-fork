package net.swimmingtuna.lotm.blocks.stations.potion_cauldron.block;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.blocks.stations.potion_cauldron.gui.PotionCauldronMenu;
import net.swimmingtuna.lotm.blocks.stations.potion_cauldron.recipe.PotionCauldronRecipe;
import net.swimmingtuna.lotm.capabilities.potion_recipes_data.PotionRecipesUtil;
import net.swimmingtuna.lotm.client.Configs;
import net.swimmingtuna.lotm.init.BlockEntityInit;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

public class PotionCauldronBlockEntity extends BlockEntity implements MenuProvider {
    private final ItemStackHandler itemHandler = new ItemStackHandler(7);
    private static final int INPUT_SLOT_0 = 0;
    private static final int INPUT_SLOT_1 = 1;
    private static final int INPUT_SLOT_2 = 2;
    private static final int INPUT_SLOT_3 = 3;
    private static final int INPUT_SLOT_4 = 4;
    private static final int FLASK_SLOT = 5;
    private static final int OUTPUT_SLOT = 6;
    private LazyOptional<IItemHandler> lazyItemHandler = LazyOptional.empty();
    protected final ContainerData data;
    private UUID currentPlayerUUID = null;
    private String currentPlayerName = "";

    public PotionCauldronBlockEntity(BlockPos pPos, BlockState pBlockState) {
        super(BlockEntityInit.POTION_CAULDRON_BLOCK_ENTITY.get(), pPos, pBlockState);
        this.data = new ContainerData() {
            @Override
            public int get(int pIndex) {
                return 0;
            }

            @Override
            public void set(int pIndex, int pValue) {

            }

            @Override
            public int getCount() {
                return 0;
            }
        };
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER) {
            return lazyItemHandler.cast();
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

    public void clearPlayerData() {
        currentPlayerUUID = null;
        currentPlayerName = "";
    }

    public String getCurrentPlayerName() {
        return currentPlayerName;
    }

    public boolean tryOpen(Player player) {
        if (currentPlayerUUID == null) {
            currentPlayerUUID = player.getUUID();
            currentPlayerName = player.getName().getString();
            return true;
        }
        return currentPlayerUUID.equals(player.getUUID());
    }

    public void drops() {
        SimpleContainer inventory = new SimpleContainer(itemHandler.getSlots());
        for (int i = 0; i < itemHandler.getSlots(); i++) {
            inventory.setItem(i, itemHandler.getStackInSlot(i));
        }
        Containers.dropContents(level, worldPosition, inventory);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.lotm.potion_cauldron");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int i, Inventory inventory, Player player) {
        if (tryOpen(player)) {
            return new PotionCauldronMenu(i, inventory, this, this.data);
        }
        return null;
    }

    @Override
    public void saveAdditional(CompoundTag tag) {
        tag.put("inventory", itemHandler.serializeNBT());
        if (currentPlayerUUID != null) {
            tag.putUUID("current_player", currentPlayerUUID);
            tag.putString("current_player_name", currentPlayerName);
        }
        super.saveAdditional(tag);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        itemHandler.deserializeNBT(tag.getCompound("inventory"));
        if (tag.contains("current_player")) {
            currentPlayerUUID = tag.getUUID("current_player");
            currentPlayerName = tag.getString("current_player_name");
        }
    }

    public void tick(Level level1, BlockPos pos, BlockState state1) {
        if (hasRecipe()) {
            craftItem();
        }

        boolean hasItems = false;
        for (int i = INPUT_SLOT_0; i <= OUTPUT_SLOT; i++) {
            if (!itemHandler.getStackInSlot(i).isEmpty()) {
                hasItems = true;
                break;
            }
        }
        if (this.getBlockState().getBlock() instanceof PotionCauldron potionCauldron) {
            potionCauldron.updateLitState(level1, pos, hasItems);
            setChanged();
        }
        if (hasItems) {
            spawnAshParticles(level, pos);
        }
    }

    public void debugPrintRecipes() {
        if (level == null || level.isClientSide()) return;

        var recipeManager = level.getRecipeManager();
        var allRecipes = recipeManager.getAllRecipesFor(PotionCauldronRecipe.Type.INSTANCE);

        System.out.println("=== POTION CAULDRON RECIPES DEBUG ===");
        System.out.println("Total recipes found: " + allRecipes.size());

        for (PotionCauldronRecipe recipe : allRecipes) {
            System.out.println("\n--- Recipe ---");
            System.out.println("ID: " + recipe.getId());
            System.out.println("Flask: " + recipe.getFlask());
            System.out.println("Main ingredients: " + recipe.getMainIngredients().size());
            System.out.println("Supplementary ingredients: " + recipe.getSupplementaryIngredients().size());
            System.out.println("Result: " + recipe.getResultItem(null));
        }
        System.out.println("=== END RECIPES DEBUG ===\n");
    }

    private void spawnAshParticles(Level level, BlockPos pos) {
        if (level instanceof ServerLevel serverLevel) {
            double x = pos.getX() + 0.5;
            double y = pos.getY() + 0.8;
            double z = pos.getZ() + 0.5;
            double offsetX = (Math.random() - 0.5) * 0.7;
            double offsetZ = (Math.random() - 0.5) * 0.7;
            serverLevel.sendParticles(ParticleTypes.ASH, x + offsetX, y, z + offsetZ, 0, 0, -0.5, 0, 0.1);
        }
    }

    private void clearInventory() {
        for (int i = 0; i < itemHandler.getSlots(); i++) {
            itemHandler.setStackInSlot(i, ItemStack.EMPTY);
        }
    }

    /**
     * Gets the current player by UUID from the server
     */
    @Nullable
    private Player getCurrentPlayer() {
        if (currentPlayerUUID == null || level == null || !(level instanceof ServerLevel serverLevel)) {
            return null;
        }
        return serverLevel.getServer().getPlayerList().getPlayer(currentPlayerUUID);
    }

    private void craftItem() {
        Optional<PotionCauldronRecipe> recipe = getCurrentRecipe();
        if (!recipe.isPresent()) {
            return;
        }

        ItemStack result = recipe.get().getResultItem(null);
        Player currentPlayer = getCurrentPlayer();

        boolean hasRecipe = true;
        if (Configs.COMMON.needToKnowRecipes.get() && (currentPlayer == null || !PotionRecipesUtil.haveRecipe(currentPlayer, result))) {
            hasRecipe = false;
        }

        if (!hasRecipe) {
            if (currentPlayer != null) {
                currentPlayer.displayClientMessage(Component.literal("You dont know this recipe").withStyle(ChatFormatting.RED), true);
                currentPlayer.closeContainer();
            }
            drops();
            clearInventory();
            return;
        }

        itemHandler.extractItem(INPUT_SLOT_0, 1, false);
        itemHandler.extractItem(INPUT_SLOT_1, 1, false);
        itemHandler.extractItem(INPUT_SLOT_2, 1, false);
        itemHandler.extractItem(INPUT_SLOT_3, 1, false);
        itemHandler.extractItem(INPUT_SLOT_4, 1, false);
        itemHandler.extractItem(FLASK_SLOT, 1, false);

        itemHandler.setStackInSlot(OUTPUT_SLOT, result);
    }

    private boolean hasRecipe() {
        return getCurrentRecipe().isPresent() && itemHandler.getStackInSlot(OUTPUT_SLOT).isEmpty();
    }

    private Optional<PotionCauldronRecipe> getCurrentRecipe() {
        SimpleContainer inventory = new SimpleContainer(itemHandler.getSlots());
        for (int i = 0; i < itemHandler.getSlots(); i++) {
            inventory.setItem(i, itemHandler.getStackInSlot(i));
        }

        return level.getRecipeManager().getRecipeFor(PotionCauldronRecipe.Type.INSTANCE, inventory, level);
    }
}