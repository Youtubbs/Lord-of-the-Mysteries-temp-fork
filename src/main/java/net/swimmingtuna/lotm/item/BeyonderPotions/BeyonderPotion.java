package net.swimmingtuna.lotm.item.BeyonderPotions;

import net.minecraft.ChatFormatting;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.swimmingtuna.lotm.beyonder.api.BeyonderClass;
import net.swimmingtuna.lotm.beyonder.api.BeyonderPathway;
import net.swimmingtuna.lotm.caps.BeyonderHolder;
import net.swimmingtuna.lotm.caps.BeyonderHolderAttacher;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.init.ItemInit;
import net.swimmingtuna.lotm.util.BeyonderUtil;

import java.util.List;
import java.util.function.Supplier;

public class BeyonderPotion extends Item {
    private final Supplier<? extends BeyonderClass> beyonderClassSupplier;
    private final List<Integer> effectDurations = List.of(5000, 2500, 1800, 1200, 1000, 600, 400, 300, 180, 120);

    public BeyonderPotion(Properties properties){
        super(properties);
        this.beyonderClassSupplier = BeyonderClassInit.APPRENTICE;
    }

    public BeyonderPotion(Properties properties, Supplier<? extends BeyonderClass> beyonderClassSupplier, int sequence) {
        super(properties);
        this.beyonderClassSupplier = beyonderClassSupplier;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack itemStack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.pass(itemStack);

        BeyonderClass pathway = getPathway(itemStack); // now directly a BeyonderClass
        int sequence = getSequence(itemStack);

        if (BeyonderUtil.currentPathwayAndSequenceMatchesNoException(player, pathway, sequence + 1)
                || (sequence == 9 && BeyonderUtil.getPathway(player) == null)) {

            BeyonderHolder holder = BeyonderHolderAttacher.getHolderUnwrap(player);

            MobEffectInstance blindness = new MobEffectInstance(MobEffects.BLINDNESS, effectDurations.get(sequence), 1, false, true);
            blindness.setCurativeItems(List.of());
            MobEffectInstance slowness = new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, effectDurations.get(sequence), 4, false, true);
            slowness.setCurativeItems(List.of());
            MobEffectInstance nausea = new MobEffectInstance(MobEffects.CONFUSION, effectDurations.get(sequence), 1, false, true);
            nausea.setCurativeItems(List.of());
            MobEffectInstance poison = new MobEffectInstance(MobEffects.POISON, effectDurations.get(sequence), 20, false, true);
            poison.setCurativeItems(List.of());

            player.addEffect(blindness);
            player.addEffect(slowness);
            player.addEffect(nausea);
            player.addEffect(poison);

            // set directly from registry object
            holder.setPathwayAndSequence(pathway, sequence);

            level.playSound(null, player.getOnPos(), SoundEvents.PORTAL_AMBIENT, SoundSource.PLAYERS, 0.5f, level.random.nextFloat() * 0.1F + 0.9F);
            player.sendSystemMessage(
                    Component.translatable("item.lotm.beholder_potion.alert", holder.getCurrentClass().sequenceNames().get(holder.getSequence()))
                            .withStyle(ChatFormatting.AQUA)
                            .withStyle(ChatFormatting.BOLD));

            if (!player.getAbilities().instabuild) {
                itemStack.shrink(1);
            }

            CriteriaTriggers.CONSUME_ITEM.trigger((ServerPlayer) player, itemStack);
        }
        return super.use(level, player, hand);
    }

    public static void setSequence(ItemStack stack, int sequence){
        stack.getOrCreateTag().putInt("sequence", sequence);
    }

    public static int getSequence(ItemStack stack) {
        if(stack.getOrCreateTag().contains("sequence")) return stack.getOrCreateTag().getInt("sequence");
        stack.getOrCreateTag().putInt("sequence",9);
        return 9;
    }

    public static void setPathway(ItemStack stack, BeyonderClass pathway) {
        stack.getOrCreateTag().putString("pathway", BeyonderClassInit.getRegistry().getKey(pathway).toString());
    }

    public static void setPathway(ItemStack stack, String pathway) {
        stack.getOrCreateTag().putString("pathway", pathway);
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.lotm." + getPathway(stack).sequenceNames().get(9).toLowerCase() + "_" + getSequence(stack) + "_potion");
    }

    public static BeyonderClass getPathway(ItemStack stack) {
        if (stack.getOrCreateTag().contains("pathway")) {
            String id = stack.getOrCreateTag().getString("pathway");
            return BeyonderClassInit.getRegistry().getValue(new ResourceLocation(id));
        }

        BeyonderClass[] defaults = new BeyonderClass[]{
                BeyonderClassInit.APPRENTICE.get(),
                BeyonderClassInit.SPECTATOR.get(),
                BeyonderClassInit.MONSTER.get()
        };

        int idx = new java.util.Random().nextInt(3);
        setPathway(stack, defaults[idx]);
        return defaults[idx];
    }

    public BeyonderClass getBeyonderClass() {
        return beyonderClassSupplier.get();
    }

    public static ItemStack createPotion(BeyonderClass pathway, int sequence){
        ItemStack potion = new ItemStack(ItemInit.POTION.get());
        setPathway(potion, pathway);
        setSequence(potion, sequence);
        return potion;
    }

    public static ItemStack createPotion(String pathway, int sequence){
        ItemStack potion = new ItemStack(ItemInit.POTION.get());
        setPathway(potion, pathway);
        setSequence(potion, sequence);
        return potion;
    }
}
