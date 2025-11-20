package net.swimmingtuna.lotm.beyonder;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.swimmingtuna.lotm.attributes.PathwayAttributes.SleeplessAttributes;
import net.swimmingtuna.lotm.beyonder.api.BeyonderClass;
import net.swimmingtuna.lotm.capabilities.sleep_data.SleepUtils;
import net.swimmingtuna.lotm.events.NewEventLoop.PathwaysPassiveEvents.SleeplessPassiveEvents;
import net.swimmingtuna.lotm.init.ItemInit;
import net.swimmingtuna.lotm.util.BeyonderUtil;

import java.util.List;

public class SleeplessClass implements BeyonderClass {
    @Override
    public List<String> sequenceNames() {
        return List.of(
                "Darkness",
                "Knight of Misfortune",
                "Servant of Concealment",
                "Horror Bishop",
                "Nightwatcher",
                "Spirit Warlock",
                "Soul Assurer",
                "Nightmare",
                "Midnight Poet",
                "Sleepless"
        );
    }

    @Override
    public List<Integer> antiDivination() {
        return List.of(20, 15, 13, 9, 5, 2, 1, 1, 1, 1);
    }

    @Override
    public List<Integer> divination() {
        return List.of(20, 15, 13, 9, 5, 2, 1, 1, 1, 1);
    }

    @Override
    public List<Integer> spiritualityLevels() {
        return List.of(25000, 10000, 6000, 3000, 1800, 800, 500, 350, 175, 125);
    }

    @Override
    public List<Integer> mentalStrength() {
        return List.of(450, 320, 210, 175, 150, 110, 80, 70, 50, 33);
    }

    @Override
    public List<Integer> spiritualityRegen() {
        return List.of(45, 30, 20, 15, 12, 9, 6, 5, 3, 2);
    }

    @Override
    public void applyAllModifiers(LivingEntity entity, int seq) {
        SleeplessAttributes.applyAll(entity, seq);
    }
    @Override
    public Multimap<Integer, Item> getItems() {
        HashMultimap<Integer, Item> items = HashMultimap.create();
        items.put(9, ItemInit.ALLY_MAKER.get());
        return items;
    }

    @Override
    public ChatFormatting getColorFormatting() {
        return ChatFormatting.DARK_BLUE;
    }

    @Override
    public void removeAllEvents(LivingEntity entity) {
        SleeplessPassiveEvents.removeAllEvents(entity);
    }

    @Override
    public void addAllEvents(LivingEntity entity, int sequence) {
        SleeplessPassiveEvents.addAllEvents(entity, sequence);
    }

    public static void lullabyPoem(LivingEntity entity){
        Level level = entity.level();
        if(level.isClientSide) return;
        int sequence = BeyonderUtil.getSequence(entity);
        SleepUtils.addSleepPercentage(entity, 0.2f);
    }

    public static void poemTick(){

    }
}
