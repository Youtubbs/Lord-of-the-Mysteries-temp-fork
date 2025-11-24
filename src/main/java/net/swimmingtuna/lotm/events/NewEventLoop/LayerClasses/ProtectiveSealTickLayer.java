package net.swimmingtuna.lotm.events.NewEventLoop.LayerClasses;

import net.minecraftforge.event.entity.living.LivingEvent;
import net.swimmingtuna.lotm.entity.KeyOfStarsProtectiveSealEntity;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.IFunction;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Sailor.AcidicRain;

public class ProtectiveSealTickLayer implements IFunction {
    @Override
    public void use(LivingEvent.LivingTickEvent event) {
        KeyOfStarsProtectiveSealEntity.keyTickEvent(event);
    }

    @Override
    public String getID() {
        return "ProtectiveSealTickEventID";
    }
}
