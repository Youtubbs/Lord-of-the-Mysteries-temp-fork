package net.swimmingtuna.lotm.events.NewEventLoop.LayerClasses;

import net.minecraftforge.event.entity.living.LivingEvent;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.IFunction;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Sailor.AcidicRain;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Sailor.WindManipulationBlade;

public class WindBladeLayer implements IFunction {
    @Override
    public void use(LivingEvent.LivingTickEvent event) {
        WindManipulationBlade.windBladeTick(event);
    }

    @Override
    public String getID() {
        return "WindBladeEventID";
    }
}
