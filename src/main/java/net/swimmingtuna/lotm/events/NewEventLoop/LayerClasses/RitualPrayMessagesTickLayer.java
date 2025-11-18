package net.swimmingtuna.lotm.events.NewEventLoop.LayerClasses;

import net.minecraftforge.event.entity.living.LivingEvent;
import net.swimmingtuna.lotm.blocks.stations.ritual_table.block.RitualUtil;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.IFunction;

public class RitualPrayMessagesTickLayer implements IFunction {
    @Override
    public void use(LivingEvent.LivingTickEvent event) {
        RitualUtil.prayTick(event.getEntity());
    }

    @Override
    public String getID() {
        return "RitualPrayMessagesEventID";
    }
}