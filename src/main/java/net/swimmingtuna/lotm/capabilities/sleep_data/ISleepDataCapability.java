package net.swimmingtuna.lotm.capabilities.sleep_data;

public interface ISleepDataCapability {
    float sleepPercentage();                        // 0 to 1, 0 being fully awake, and 1 being fully a sleep.
    int timePerSleepTick();                         // Holds the last time a sleep tick was triggered

    void setSleepPercentage(float percentage);      // Sets the sleep percentage
    void setTimePerSleepTick(int time);             // Sets the last time a sleep tick was triggered
}