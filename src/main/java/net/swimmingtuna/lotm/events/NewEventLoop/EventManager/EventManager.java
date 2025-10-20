package net.swimmingtuna.lotm.events.NewEventLoop.EventManager;

import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.util.LazyOptional;
import net.swimmingtuna.lotm.LOTM;

public class EventManager {

    public static void addToRegularLoop(LivingEntity entity, IFunction func) {
        entity.getCapability(EventsProvider.EVENTS_DATA).ifPresent(cap -> {
            if (!cap.getRegularEvents().contains(func)) {
                //LOTM.LOGGER.info("ADDED {}", func.getClass().getSimpleName());
                cap.addR(func);
            }
        });
    }

    public static void removeFromRegularLoop(LivingEntity entity, IFunction func){
        entity.getCapability(EventsProvider.EVENTS_DATA).ifPresent(cap -> {
            //LOTM.LOGGER.info("REMOVED {}", func.getClass().getSimpleName());
            cap.markDeleteR(func);
        });
    }

    public static void addToWorldLoop(LivingEntity entity, IFunction func) {
        entity.getCapability(EventsProvider.EVENTS_DATA).ifPresent(cap -> {
            if (!cap.getWorldEvents().contains(func)) {
                cap.addW(func);
            }
        });
    }

    public static void removeFromWorldLoop(LivingEntity entity, IFunction func) {
        entity.getCapability(EventsProvider.EVENTS_DATA).ifPresent(cap -> {
            cap.markDeleteW(func);
        });
    }

    public static void debugCapability(LivingEntity entity) {
        LazyOptional<IEventsCapabilityData> optional = entity.getCapability(EventsProvider.EVENTS_DATA);
        if (optional.isPresent()) {
            optional.ifPresent(cap -> {
                LOTM.LOGGER.info("Capability found, regular events: " + cap.getRegularEvents().size());
                for (IFunction func : cap.getRegularEvents()) {
                    LOTM.LOGGER.info("Event: " + func.getID());
                }
            });
        } else {
            LOTM.LOGGER.error("Capability NOT found for entity: " + entity.getName().getString());
            LOTM.LOGGER.error("Entity type: " + entity.getClass().getSimpleName());
            LOTM.LOGGER.error("Entity UUID: " + entity.getUUID());
            LOTM.LOGGER.error("Is client side: " + entity.level().isClientSide());
            try {
                Capability<IEventsCapabilityData> cap = CapabilityManager.get(new CapabilityToken<IEventsCapabilityData>() {});
                LOTM.LOGGER.error("Capability is registered: " + (cap != null));
            } catch (Exception e) {
                LOTM.LOGGER.error("Error checking capability registration: " + e.getMessage());
            }
        }
    }

}