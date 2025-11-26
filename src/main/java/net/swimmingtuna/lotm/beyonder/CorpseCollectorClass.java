package net.swimmingtuna.lotm.beyonder;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.swimmingtuna.lotm.beyonder.api.BeyonderClass;
import net.swimmingtuna.lotm.events.NewEventLoop.PathwaysPassiveEvents.CorpseCollectorPassiveEvents;
import net.swimmingtuna.lotm.init.ItemInit;

import java.util.List;

public class CorpseCollectorClass implements BeyonderClass {
    @Override
    public List<String> sequenceNames() {
        return List.of(
                "Death",
                "Pale Emperor",
                "Death Consul",
                "Ferryman",
                "Undying",
                "Gatekeeper",
                "Spirit Guide",
                "Spirit Medium",
                "Gravedigger",
                "Corpse Collector"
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
        return List.of(38000, 15000, 8000, 4250, 2500, 1000, 600, 440, 250, 170);
    }

    @Override
    public List<Integer> mentalStrength() {
        return List.of(540, 380, 290, 230, 190, 120, 90, 70, 60, 35);
    }

    @Override
    public List<Integer> spiritualityRegen() {
        return List.of(50, 33, 25, 15, 12, 9, 7, 6, 4, 3);
    }


    @Override
    public void applyAllModifiers(LivingEntity entity, int seq) {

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
        CorpseCollectorPassiveEvents.removeAllEvents(entity);
    }

    @Override
    public void addAllEvents(LivingEntity entity, int sequence) {
        CorpseCollectorPassiveEvents.addAllEvents(entity, sequence);
    }

    public static int getMaxListenDistance(int sequence) {
        if (sequence == 8) {
            return 50;
        } else if (sequence == 7) {
            return 52;
        } else if (sequence == 6) {
            return 55;
        } else if (sequence == 5) {
            return 58;
        } else if (sequence == 4) {
            return 65;
        } else if (sequence == 3) {
            return 70;
        } else if (sequence == 2) {
            return 78;
        } else if (sequence == 1) {
            return 85;
        } else if (sequence == 0) {
            return 100;
        } return 30;
    }
}
