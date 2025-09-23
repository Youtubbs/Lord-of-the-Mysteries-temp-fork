package net.swimmingtuna.lotm.events.NewEventLoop.LayerClasses;

import net.minecraftforge.event.entity.living.LivingEvent;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.IFunction;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Spectator.PsychologicalInvisibility;

public class PsychologicalInvisibilityLayer implements IFunction {
    @Override
    public void use(LivingEvent.LivingTickEvent event) {
        PsychologicalInvisibility.psychologicalInvisibilityTick(event);
    }

    @Override
    public String getID() {
        return "PsychologicalInvisibilityEventID";
    }
}
