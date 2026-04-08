package net.swimmingtuna.lotm.capabilities.passive_inventory;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class PassiveInventoryProvider implements ICapabilityProvider, INBTSerializable<CompoundTag> {
    public static Capability<IPassiveInventoryCapability> PASSIVE_INVENTORY = CapabilityManager.get(new CapabilityToken<IPassiveInventoryCapability>() {
    });

    private PassiveInventoryCapability passiveInventory = null;
    private final LazyOptional<IPassiveInventoryCapability> optional = LazyOptional.of(this::createPassiveInventory);

    private PassiveInventoryCapability createPassiveInventory() {
        if (this.passiveInventory == null) {
            this.passiveInventory = new PassiveInventoryCapability();
        }
        return this.passiveInventory;
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction direction) {
        if (cap == PASSIVE_INVENTORY) {
            return optional.cast();
        }
        return LazyOptional.empty();
    }

    @Override
    public CompoundTag serializeNBT() {
        return createPassiveInventory().serializeNBT();
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        createPassiveInventory().deserializeNBT(tag);
    }
}