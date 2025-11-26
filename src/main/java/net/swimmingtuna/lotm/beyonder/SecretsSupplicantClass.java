package net.swimmingtuna.lotm.beyonder;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.swimmingtuna.lotm.beyonder.api.BeyonderClass;
import net.swimmingtuna.lotm.events.NewEventLoop.PathwaysPassiveEvents.SecretsSupplicantPassiveEvents;
import net.swimmingtuna.lotm.init.ItemInit;

import java.util.List;

public class SecretsSupplicantClass implements BeyonderClass {
    @Override
    public List<String> sequenceNames() {
        return List.of(
                "Hanged Man",
                "Dark Angel",
                "Profane Presbyter",
                "Trinity Templar",
                "Black Night",
                "Shepherd",
                "Rose Bishop",
                "Shadow Ascetic",
                "Listener",
                "Secrets Supplicant"
        );
    }

    @Override
    public List<Integer> antiDivination() {
        return List.of(20, 15, 13, 9, 5, 2, 1, 1, 1, 1);
    }

    @Override
    public List<Integer> divination() {
        return List.of(40, 33, 27, 20, 16, 8, 5, 4, 2, 2);
    }

    @Override
    public List<Integer> spiritualityLevels() {
        return List.of(45000, 18000, 11000, 5400, 3500, 1700, 950, 680, 370, 260);
    }

    @Override
    public List<Integer> mentalStrength() {
        return List.of(450, 320, 210, 175, 150, 110, 80, 70, 50, 33);
    }

    @Override
    public List<Integer> spiritualityRegen() {
        return List.of(52, 34, 26, 17, 12, 8, 7, 6, 4, 3);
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
        return ChatFormatting.DARK_RED;
    }

    @Override
    public void removeAllEvents(LivingEntity entity) {
        SecretsSupplicantPassiveEvents.removeAllEvents(entity);
    }

    @Override
    public void addAllEvents(LivingEntity entity, int sequence) {
        SecretsSupplicantPassiveEvents.addAllEvents(entity, sequence);
    }
}
