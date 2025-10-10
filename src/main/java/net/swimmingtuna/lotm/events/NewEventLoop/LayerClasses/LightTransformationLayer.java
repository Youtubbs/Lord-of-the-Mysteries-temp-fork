package net.swimmingtuna.lotm.events.NewEventLoop.LayerClasses;

import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.IFunction;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Sailor.SailorLightTransformation;

public class LightTransformationLayer implements IFunction {

    @Override
    public void use(LivingEvent.LivingTickEvent event) {
        SailorLightTransformation.lightTick(event.getEntity());
    }

    @Override
    public String getID() {
        return "LightTransformationEventID";
    }
}
