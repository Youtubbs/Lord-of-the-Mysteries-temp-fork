package net.swimmingtuna.lotm.capabilities.sleep_data;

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

public class SleepDataProvider implements ICapabilityProvider, INBTSerializable<CompoundTag> {
    public static Capability<ISleepDataCapability> SLEEP_DATA = CapabilityManager.get(new CapabilityToken<ISleepDataCapability>() {});

    private SleepDataCapability sleepData = null;
    private final LazyOptional<ISleepDataCapability> optional = LazyOptional.of(this::createSleepData);

    private SleepDataCapability createSleepData(){
        if(this.sleepData == null){
            this.sleepData = new SleepDataCapability();
        }
        return this.sleepData;
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if(cap == SLEEP_DATA){
            return optional.cast();
        }
        return LazyOptional.empty();
    }

    @Override
    public CompoundTag serializeNBT() {
        return createSleepData().serializeNBT();
    }

    @Override
    public void deserializeNBT(CompoundTag nbt) {
        createSleepData().deserializeNBT(nbt);
    }
}