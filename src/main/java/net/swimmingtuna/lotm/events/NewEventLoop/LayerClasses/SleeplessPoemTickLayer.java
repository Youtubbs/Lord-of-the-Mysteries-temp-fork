
package net.swimmingtuna.lotm.events.NewEventLoop.LayerClasses;

import net.minecraftforge.event.entity.living.LivingEvent;
import net.swimmingtuna.lotm.capabilities.sleep_data.SleepUtils;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.IFunction;

public class SleeplessPoemTickLayer implements IFunction {
    @Override
    public void use(LivingEvent.LivingTickEvent event) {
        SleepUtils.sleepTick(event.getEntity());
    }

    @Override
    public String getID() {
        return "SleeplessPoemTickEventID";
    }
}