package net.swimmingtuna.lotm.events.NewEventLoop.LayerClasses;

import net.minecraftforge.event.entity.living.LivingEvent;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.IFunction;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Apprentice.DoorConcealment;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Sailor.AcidicRain;

public class DoorConcealmentTickLayer implements IFunction {
    @Override
    public void use(LivingEvent.LivingTickEvent event) {
        DoorConcealment.concealmentTick(event);
    }

    @Override
    public String getID() {
        return "DoorConcealmentTickEventID";
    }
}
