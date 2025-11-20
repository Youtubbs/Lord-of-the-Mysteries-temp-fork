package net.swimmingtuna.lotm.capabilities.sleep_data;

import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.util.INBTSerializable;

public class SleepDataCapability implements ISleepDataCapability, INBTSerializable<CompoundTag> {
    private float sleepPercentage = 0;
    private int timePerSleepTick = 0;

    @Override
    public float sleepPercentage() {
        return sleepPercentage;
    }

    @Override
    public int timePerSleepTick(){
        return timePerSleepTick;
    }

    @Override
    public void setSleepPercentage(float percentage) {
        this.sleepPercentage = percentage;
    }

    @Override
    public void setTimePerSleepTick(int time){
        this.timePerSleepTick = time;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();

        tag.putFloat("sleepPercentage", this.sleepPercentage);
        tag.putFloat("timePerSleepTick", this.sleepPercentage);

        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag nbt) {
        this.sleepPercentage = nbt.getFloat("sleepPercentage");
        this.timePerSleepTick = nbt.getInt("timePerSleepTick");
    }

    public void copyFrom(SleepDataCapability other){
        this.sleepPercentage = other.sleepPercentage;
        this.timePerSleepTick = other.timePerSleepTick;
    }
}