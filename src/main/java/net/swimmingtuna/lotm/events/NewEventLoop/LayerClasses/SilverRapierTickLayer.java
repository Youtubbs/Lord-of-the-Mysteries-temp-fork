package net.swimmingtuna.lotm.events.NewEventLoop.LayerClasses;

import net.minecraftforge.event.entity.living.LivingEvent;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.IFunction;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Sailor.AcidicRain;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Warrior.FinishedItems.SilverRapier;

public class SilverRapierTickLayer implements IFunction {
    @Override
    public void use(LivingEvent.LivingTickEvent event) {
        SilverRapier.rapierTick(event);
    }

    @Override
    public String getID() {
        return "SilverRapierEventID";
    }
}
