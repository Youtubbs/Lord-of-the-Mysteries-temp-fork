package net.swimmingtuna.lotm.item.OtherItems;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.swimmingtuna.lotm.beyonder.*;
import net.swimmingtuna.lotm.beyonder.api.BeyonderClass;
import net.swimmingtuna.lotm.capabilities.potion_recipes_data.PotionRecipesUtil;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.init.ItemInit;

import java.util.function.Supplier;


public class UnlockRecipeItem extends Item {

    private final String pathway;
    private final int sequence;

    public UnlockRecipeItem(Properties properties, String pathway, int sequence) {
        super(properties);
        this.pathway = pathway;
        this.sequence = sequence;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level pLevel, Player pPlayer, InteractionHand pUsedHand) {
        PotionRecipesUtil.giveRecipe(pPlayer, BeyonderClassInit.getBeyonderClassByName(pathway).orElse(BeyonderClassInit.SEER.get()), sequence);
        pPlayer.displayClientMessage(Component.literal("Successfully learnt the " + BeyonderClassInit.getBeyonderClassByName(pathway).orElse(BeyonderClassInit.SEER.get()).sequenceNames().get(sequence) + " Potion recipe").withStyle(ChatFormatting.GREEN), true);
        return super.use(pLevel, pPlayer, pUsedHand);
    }

    public static Item getByPathwayAndSequence(BeyonderClass pathway, int sequence) {
        if (pathway instanceof SpectatorClass) {
            switch (sequence) {
                case 9: return ItemInit.SPECTATOR_9_RECIPE.get();
                case 8: return ItemInit.SPECTATOR_8_RECIPE.get();
                case 7: return ItemInit.SPECTATOR_7_RECIPE.get();
                case 6: return ItemInit.SPECTATOR_6_RECIPE.get();
                case 5: return ItemInit.SPECTATOR_5_RECIPE.get();
                case 4: return ItemInit.SPECTATOR_4_RECIPE.get();
                case 3: return ItemInit.SPECTATOR_3_RECIPE.get();
                case 2: return ItemInit.SPECTATOR_2_RECIPE.get();
                case 1: return ItemInit.SPECTATOR_1_RECIPE.get();
                case 0: return ItemInit.SPECTATOR_0_RECIPE.get();
            }
        } else if (pathway instanceof WarriorClass) {
            switch (sequence) {
                case 9: return ItemInit.WARRIOR_9_RECIPE.get();
                case 8: return ItemInit.WARRIOR_8_RECIPE.get();
                case 7: return ItemInit.WARRIOR_7_RECIPE.get();
                case 6: return ItemInit.WARRIOR_6_RECIPE.get();
                case 5: return ItemInit.WARRIOR_5_RECIPE.get();
                case 4: return ItemInit.WARRIOR_4_RECIPE.get();
                case 3: return ItemInit.WARRIOR_3_RECIPE.get();
                case 2: return ItemInit.WARRIOR_2_RECIPE.get();
                case 1: return ItemInit.WARRIOR_1_RECIPE.get();
                case 0: return ItemInit.WARRIOR_0_RECIPE.get();
            }
        } else if (pathway instanceof ApprenticeClass) {
            switch (sequence) {
                case 9: return ItemInit.APPRENTICE_9_RECIPE.get();
                case 8: return ItemInit.APPRENTICE_8_RECIPE.get();
                case 7: return ItemInit.APPRENTICE_7_RECIPE.get();
                case 6: return ItemInit.APPRENTICE_6_RECIPE.get();
                case 5: return ItemInit.APPRENTICE_5_RECIPE.get();
                case 4: return ItemInit.APPRENTICE_4_RECIPE.get();
                case 3: return ItemInit.APPRENTICE_3_RECIPE.get();
                case 2: return ItemInit.APPRENTICE_2_RECIPE.get();
                case 1: return ItemInit.APPRENTICE_1_RECIPE.get();
                case 0: return ItemInit.APPRENTICE_0_RECIPE.get();
            }
        } else if (pathway instanceof SailorClass) {
            switch (sequence) {
                case 9: return ItemInit.SAILOR_9_RECIPE.get();
                case 8: return ItemInit.SAILOR_8_RECIPE.get();
                case 7: return ItemInit.SAILOR_7_RECIPE.get();
                case 6: return ItemInit.SAILOR_6_RECIPE.get();
                case 5: return ItemInit.SAILOR_5_RECIPE.get();
                case 4: return ItemInit.SAILOR_4_RECIPE.get();
                case 3: return ItemInit.SAILOR_3_RECIPE.get();
                case 2: return ItemInit.SAILOR_2_RECIPE.get();
                case 1: return ItemInit.SAILOR_1_RECIPE.get();
                case 0: return ItemInit.SAILOR_0_RECIPE.get();
            }
        } else if (pathway instanceof MonsterClass) {
            switch (sequence) {
                case 9: return ItemInit.MONSTER_9_RECIPE.get();
                case 8: return ItemInit.MONSTER_8_RECIPE.get();
                case 7: return ItemInit.MONSTER_7_RECIPE.get();
                case 6: return ItemInit.MONSTER_6_RECIPE.get();
                case 5: return ItemInit.MONSTER_5_RECIPE.get();
                case 4: return ItemInit.MONSTER_4_RECIPE.get();
                case 3: return ItemInit.MONSTER_3_RECIPE.get();
                case 2: return ItemInit.MONSTER_2_RECIPE.get();
                case 1: return ItemInit.MONSTER_1_RECIPE.get();
                case 0: return ItemInit.MONSTER_0_RECIPE.get();
            }
        }
        return null;
    }

    @Override
    public Rarity getRarity(ItemStack pStack) {
        return Rarity.EPIC;
    }
}
