package net.swimmingtuna.lotm.capabilities.passive_inventory;

import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.util.INBTSerializable;

public class PassiveInventoryCapability implements IPassiveInventoryCapability, INBTSerializable<CompoundTag> {

    @Override
    public CompoundTag serializeNBT() {
        return new CompoundTag();
    }

    @Override
    public void deserializeNBT(CompoundTag nbt) {
    }

    public void copyFrom(PassiveInventoryCapability other) {
    }
}