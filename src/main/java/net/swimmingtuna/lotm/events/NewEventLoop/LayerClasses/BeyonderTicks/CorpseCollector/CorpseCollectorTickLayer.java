package net.swimmingtuna.lotm.events.NewEventLoop.LayerClasses.BeyonderTicks.CorpseCollector;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.IFunction;
import net.swimmingtuna.lotm.util.BeyonderUtil;

public class CorpseCollectorTickLayer implements IFunction {
    public static int speed = 0;
    public static int strength = 0;
    public static int haste = 0;
    public static int resistance = 0;
    public static int regeneration = 0;

    public static int slowness = 0;
    public static int weakness = 0;
    public static int miningFatigue = 0;

    @Override
    public void use(LivingEvent.LivingTickEvent event) {
        LivingEntity player = event.getEntity();
        int sequence = BeyonderUtil.getSequence(player);
        Level level = player.level();
        CompoundTag tag = player.getPersistentData();
        if (!level.isClientSide()) {
            if (player.getTicksFrozen() >= 0) {
                player.setTicksFrozen(0);
            }
        }
    }

    @Override
    public String getID() {
        return "CorpseCollectorEventID";
    }
}