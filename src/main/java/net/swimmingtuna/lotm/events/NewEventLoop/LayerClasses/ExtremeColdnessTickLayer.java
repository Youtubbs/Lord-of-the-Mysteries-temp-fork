package net.swimmingtuna.lotm.events.NewEventLoop.LayerClasses;

import net.minecraftforge.event.entity.living.LivingEvent;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.IFunction;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Sailor.ExtremeColdness;

public class ExtremeColdnessTickLayer implements IFunction {
    @Override
    public void use(LivingEvent.LivingTickEvent event) {
        ExtremeColdness.extremeColdness(event.getEntity());
    }

    @Override
    public String getID() {
        return "ExtremeColdnessTickEventID";
    }
}
