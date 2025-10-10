package net.swimmingtuna.lotm.events.NewEventLoop.LayerClasses;

import net.minecraftforge.event.entity.living.LivingEvent;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EFunctions;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EventManager;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.IFunction;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Sailor.AcidicRain;

public class WaterLightPassiveLayer implements IFunction {
    @Override
    public void use(LivingEvent.LivingTickEvent event) {
        if (event.getEntity().getPersistentData().getInt("aqueousLightWaterPassive") >= 1) {
            event.getEntity().getPersistentData().putInt("aqueousLightWaterPassive", event.getEntity().getPersistentData().getInt("aqueousLightWaterPassive") - 1);
        } else if (event.getEntity().tickCount % 20 == 0) {
            EventManager.removeFromRegularLoop(event.getEntity(), EFunctions.WATERLIGHTPASSIVE.get());
        }
    }

    @Override
    public String getID() {
        return "WaterLightPassiveEventID";
    }
}
