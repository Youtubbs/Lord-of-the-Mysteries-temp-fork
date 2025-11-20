package net.swimmingtuna.lotm.events.NewEventLoop.LayerClasses;

import net.minecraftforge.event.entity.living.LivingEvent;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EFunctions;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EventManager;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.IFunction;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Apprentice.DoorConcealment;

public class TwilightGiantProtectionRitualLayer implements IFunction {
    @Override
    public void use(LivingEvent.LivingTickEvent event) {
        if (event.getEntity().getPersistentData().getInt("twilightGiantProtectionRitual") >= 1) {
            event.getEntity().getPersistentData().putInt("twilightGiantProtectionRitual", event.getEntity().getPersistentData().getInt("twilightGiantProtectionRitual") - 1);
        } else {
            EventManager.removeFromRegularLoop(event.getEntity(), EFunctions.TWILIGHTGIANT_PROTECTION_RITUAL.get());
        }
    }

    @Override
    public String getID() {
        return "TwilightGiantProtectionRitualEventID";
    }
}
