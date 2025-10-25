package net.swimmingtuna.lotm.blocks.stations.condensation_chamber.gui;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.SlotItemHandler;
import net.swimmingtuna.lotm.blocks.stations.condensation_chamber.block.CondensationChamberBlockEntity;
import net.swimmingtuna.lotm.init.BlockInit;
import net.swimmingtuna.lotm.init.MenuInit;


public class CondensationChamberMenu extends AbstractContainerMenu {
    public final CondensationChamberBlockEntity blockEntity;
    private final Level level;
    private final ContainerData data;

    public CondensationChamberMenu(int containerId, Inventory inv, FriendlyByteBuf extraData){
        this(containerId, inv, inv.player.level().getBlockEntity(extraData.readBlockPos()), new SimpleContainerData(4));
    }

    public CondensationChamberMenu(int containerId, Inventory inv, BlockEntity entity, ContainerData data){
        super(MenuInit.CONDENSATION_CHAMBER_MENU.get(), containerId);
        checkContainerSize(inv, 5);
        blockEntity = ((CondensationChamberBlockEntity) entity);
        this.level = inv.player.level();
        this.data = data;

        addPlayerInventory(inv);
        addPlayerHotbar(inv);

        this.blockEntity.getCapability(ForgeCapabilities.ITEM_HANDLER).ifPresent(iItemHandler -> {
            this.addSlot(new SlotItemHandler(iItemHandler, 0, 48, 15));
            this.addSlot(new SlotItemHandler(iItemHandler, 1, 21, 33));
            this.addSlot(new SlotItemHandler(iItemHandler, 2, 108, 46));
            this.addSlot(new SlotItemHandler(iItemHandler, 3, 48, 51));
            this.addSlot(new SlotItemHandler(iItemHandler, 4, 108, 24){
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        });

        addDataSlots(data);
    }

    public boolean isCrafting(){
        return data.get(0) > 0;
    }

    public int getScaledProgress(){
        int progress = data.get(0);
        int maxProgress = data.get(1);
        int arrowSize = 24;

        return maxProgress != 0 && progress != 0 ? progress * arrowSize / maxProgress : 0;
    }

    public int getScaledLitTime() {
        int litTime = data.get(2);
        int maxLitTime = data.get(3);
        int flameSize = 14;
        int amount = maxLitTime != 0 && litTime != 0 ? litTime * flameSize / maxLitTime : 0;
        System.out.println(amount);

        return amount;
    }

    // CREDIT GOES TO: diesieben07 | https://github.com/diesieben07/SevenCommons
// must assign a slot number to each of the slots used by the GUI.
// For this container, we can see both the tile inventory's slots as well as the player inventory slots and the hotbar.
// Each time we add a Slot to the container, it automatically increases the slotIndex, which means
//  0 - 8 = hotbar slots (which will map to the InventoryPlayer slot numbers 0 - 8)
//  9 - 35 = player inventory slots (which map to the InventoryPlayer slot numbers 9 - 35)
//  36 - 44 = TileInventory slots, which map to our TileEntity slot numbers 0 - 8)
    private static final int HOTBAR_SLOT_COUNT = 9;
    private static final int PLAYER_INVENTORY_ROW_COUNT = 3;
    private static final int PLAYER_INVENTORY_COLUMN_COUNT = 9;
    private static final int PLAYER_INVENTORY_SLOT_COUNT = PLAYER_INVENTORY_COLUMN_COUNT * PLAYER_INVENTORY_ROW_COUNT;
    private static final int VANILLA_SLOT_COUNT = HOTBAR_SLOT_COUNT + PLAYER_INVENTORY_SLOT_COUNT;
    private static final int VANILLA_FIRST_SLOT_INDEX = 0;
    private static final int TE_INVENTORY_FIRST_SLOT_INDEX = VANILLA_FIRST_SLOT_INDEX + VANILLA_SLOT_COUNT;

    // THIS YOU HAVE TO DEFINE!
    private static final int TE_INVENTORY_SLOT_COUNT = 5;  // must be the number of slots you have!
    private static final int FUEL_SLOT_INDEX = TE_INVENTORY_FIRST_SLOT_INDEX + 3; // Change this to your fuel slot index

    @Override
    public ItemStack quickMoveStack(Player playerIn, int pIndex) {
        Slot sourceSlot = slots.get(pIndex);
        if (sourceSlot == null || !sourceSlot.hasItem()) return ItemStack.EMPTY;
        ItemStack sourceStack = sourceSlot.getItem();
        ItemStack copyOfSourceStack = sourceStack.copy();

        // Check if the slot clicked is one of the vanilla container slots
        if (pIndex < VANILLA_FIRST_SLOT_INDEX + VANILLA_SLOT_COUNT) {
            // This is a vanilla container slot so merge the stack into the tile inventory
            boolean moved = false;

            // Check if the item is a fuel
            if (net.minecraftforge.common.ForgeHooks.getBurnTime(sourceStack, null) > 0) {
                // Try to move to the fuel slot first
                if (moveItemStackTo(sourceStack, FUEL_SLOT_INDEX, FUEL_SLOT_INDEX + 1, false)) {
                    moved = true;
                }
            }

            // If not moved yet (either not fuel, fuel slot full, or has different item), try regular slots
            if (!moved) {
                if (!moveItemStackTo(sourceStack, TE_INVENTORY_FIRST_SLOT_INDEX, TE_INVENTORY_FIRST_SLOT_INDEX
                        + TE_INVENTORY_SLOT_COUNT, false)) {
                    return ItemStack.EMPTY;
                }
            }
        } else if (pIndex < TE_INVENTORY_FIRST_SLOT_INDEX + TE_INVENTORY_SLOT_COUNT) {
            // This is a TE slot so merge the stack into the players inventory
            if (!moveItemStackTo(sourceStack, VANILLA_FIRST_SLOT_INDEX, VANILLA_FIRST_SLOT_INDEX + VANILLA_SLOT_COUNT, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            System.out.println("Invalid slotIndex:" + pIndex);
            return ItemStack.EMPTY;
        }

        // If stack size == 0 (the entire stack was moved) set slot contents to null
        if (sourceStack.getCount() == 0) {
            sourceSlot.set(ItemStack.EMPTY);
        } else {
            sourceSlot.setChanged();
        }
        sourceSlot.onTake(playerIn, sourceStack);
        return copyOfSourceStack;
    }

    @Override
    public boolean stillValid(Player pPlayer) {
        return stillValid(ContainerLevelAccess.create(level, blockEntity.getBlockPos()), pPlayer, BlockInit.CONDENSATION_CHAMBER.get());
    }

    private void addPlayerInventory(Inventory inventory){
        for(int i = 0; i < 3; i++){
            for(int l = 0; l < 9; l++){
                this.addSlot((new Slot(inventory, l + i * 9 + 9, 8 + l * 18, 84 + i * 18)));
            }
        }
    }

    private void addPlayerHotbar(Inventory inventory){
        for(int i = 0; i < 9; i++){
            this.addSlot(new Slot(inventory, i, 8 + i * 18, 142));
        }
    }
}
