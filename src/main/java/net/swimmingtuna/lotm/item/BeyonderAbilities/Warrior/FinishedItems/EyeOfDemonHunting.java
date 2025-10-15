package net.swimmingtuna.lotm.item.BeyonderAbilities.Warrior.FinishedItems;


import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.swimmingtuna.lotm.caps.BeyonderHolder;
import net.swimmingtuna.lotm.caps.BeyonderHolderAttacher;
import net.swimmingtuna.lotm.entity.Mobs.PlayerMobEntity;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EFunctions;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EventManager;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.init.ParticleInit;
import net.swimmingtuna.lotm.item.BeyonderAbilities.SimpleAbilityItem;
import net.swimmingtuna.lotm.networking.LOTMNetworkHandler;
import net.swimmingtuna.lotm.networking.packet.SendDustParticleS2C;
import net.swimmingtuna.lotm.networking.packet.SendParticleS2C;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import org.jetbrains.annotations.NotNull;
import virtuoel.pehkui.api.ScaleTypes;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class EyeOfDemonHunting extends SimpleAbilityItem {


    public EyeOfDemonHunting(Properties properties) {
        super(properties, BeyonderClassInit.WARRIOR, 4, 0, 20);
    }

    @Override
    public InteractionResult useAbility(Level level, LivingEntity player, InteractionHand hand) {
        if (!checkAll(player)) {
            return InteractionResult.FAIL;
        }
        addCooldown(player);
        useSpirituality(player);
        enableOrDisableEyeOfDemonHunting(player);
        return InteractionResult.SUCCESS;
    }

    public static void enableOrDisableEyeOfDemonHunting(LivingEntity livingEntity) {
        if (!livingEntity.level().isClientSide()) {
            CompoundTag tag = livingEntity.getPersistentData();
            boolean x = tag.getBoolean("demonHuntingEye");
            tag.putBoolean("demonHuntingEye", !x);
            if (livingEntity instanceof Player player) {
                player.displayClientMessage(Component.literal("Eye of Demon Hunting Turned " + (x ? "Off" : "On")).withStyle(ChatFormatting.RED).withStyle(ChatFormatting.BOLD), true);
            }
            EventManager.addToRegularLoop(livingEntity, EFunctions.EYE_TICK.get());
        }
    }


    public static void eyeTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        CompoundTag tag = entity.getPersistentData();
        if (!entity.level().isClientSide()) {
            if (tag.getBoolean("demonHuntingEye")) {
                demonHuntingTracking(event);
                if (entity instanceof ServerPlayer serverPlayer) {
                    for (LivingEntity living : serverPlayer.level().getEntitiesOfClass(LivingEntity.class, serverPlayer.getBoundingBox().inflate(80))) {
                        if (!serverPlayer.level().isClientSide() && living.tickCount % 20 == 0) {
                            if (living == serverPlayer) {
                                continue;
                            }
                            float healthPercentage = (living.getHealth() / living.getMaxHealth()) * 100;
                            float entityScale = ScaleTypes.BASE.getScaleData(living).getScale();
                            float entityWidth = living.getBbWidth();
                            double radius = Math.max(0.5, (entityScale * entityWidth) / 1.5);
                            float r, g, b;
                            if (healthPercentage > 66) {
                                r = 0.0F;
                                g = 1.0F;
                                b = 0.0F;
                            } else if (healthPercentage > 33) {
                                r = 1.0F;
                                g = 0.55F;
                                b = 0.0F;
                            } else {
                                r = 1.0F;
                                g = 0.0F;
                                b = 0.0F;
                            }
                            double x = living.getX();
                            double y = living.getY() + (living.getBbHeight() * entityScale) / 2;
                            double z = living.getZ();
                            int particleCount = Math.max(50, (int) (50 * entityScale));
                            for (int i = 0; i < particleCount; i++) {
                                double phi = Math.random() * 2 * Math.PI;
                                double theta = Math.acos(1 - 2 * Math.random());
                                double offsetX = radius * Math.sin(theta) * Math.cos(phi);
                                double offsetY = radius * Math.cos(theta);
                                double offsetZ = radius * Math.sin(theta) * Math.sin(phi);
                                LOTMNetworkHandler.sendToPlayer(new SendDustParticleS2C(r, g, b, 1.0F, x + offsetX, y + offsetY, z + offsetZ, 0.0, 0.0, 0.0), serverPlayer);
                            }
                        }
                    }
                }
            } else {
                EventManager.removeFromRegularLoop(entity, EFunctions.EYE_TICK.get());
            }
        }
    }

    public static void demonHunterAlchemy(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        ItemStack heldItem = event.getItemStack();
        Level level = event.getLevel();
        if (!level.isClientSide()) {
            BeyonderHolder holder = BeyonderHolderAttacher.getHolderUnwrap(player);
            if ((holder.currentClassMatches(BeyonderClassInit.WARRIOR) || BeyonderUtil.sequenceAbleCopy(holder)) && holder.getSequence() <= 4) {
                if (player.isShiftKeyDown()) {
                    if (isValidPotionIngredient(heldItem.getItem())) {
                        Potion potion = getPotionForIngredient(heldItem.getItem());
                        ItemStack brewedPotion = PotionUtils.setPotion(new ItemStack(Items.POTION), potion);
                        heldItem.shrink(1);
                        if (!player.getInventory().add(brewedPotion)) {
                            player.drop(brewedPotion, false);
                        }
                    }
                }
            }
        }
    }

    public static final Map<Item, Potion> EFFECT_INGREDIENTS = new HashMap<>() {{
        put(Items.SUGAR, Potions.SWIFTNESS);
        put(Items.RABBIT_FOOT, Potions.LEAPING);
        put(Items.GLISTERING_MELON_SLICE, Potions.HEALING);
        put(Items.SPIDER_EYE, Potions.POISON);
        put(Items.PUFFERFISH, Potions.WATER_BREATHING);
        put(Items.MAGMA_CREAM, Potions.FIRE_RESISTANCE);
        put(Items.GOLDEN_CARROT, Potions.NIGHT_VISION);
        put(Items.BLAZE_POWDER, Potions.STRENGTH);
        put(Items.GHAST_TEAR, Potions.REGENERATION);
        put(Items.TURTLE_HELMET, Potions.TURTLE_MASTER);
        put(Items.PHANTOM_MEMBRANE, Potions.SLOW_FALLING);
    }};

    public static Potion getPotionForIngredient(Item ingredient) {
        return EFFECT_INGREDIENTS.get(ingredient);
    }

    public static boolean isValidPotionIngredient(Item ingredient) {
        return EFFECT_INGREDIENTS.containsKey(ingredient);
    }

    public static void demonHuntingTracking(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        CompoundTag tag = entity.getPersistentData();
        if (!entity.level().isClientSide() && entity instanceof ServerPlayer player && entity.tickCount % 5 == 0) {
            if (tag.getBoolean("demonHuntingEye")) {
                for (LivingEntity living : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(100))) {
                    if (living != entity) {
                        double x = living.getX();
                        double y = living.getY();
                        double z = living.getZ();
                        if (living instanceof Player || living instanceof PlayerMobEntity) {
                            LOTMNetworkHandler.sendToPlayer(new SendParticleS2C(ParticleInit.PLAYER_TRAIL_PARTICLE.get(), x, y, z, 0, 0, 0), player);
                        } else if (living instanceof Monster) {
                            LOTMNetworkHandler.sendToPlayer(new SendParticleS2C(ParticleInit.MOB_TRAIL_PARTICLE.get(), x, y, z, 0, 0, 0), player);
                        }
                    }
                }
            }
        }
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.literal("Upon use, disable or enable your eye of demon hunting. If enabled, you will see trails of players/mobs, gain strengths dependent on the weakness of your opponent's pathway, and be able to see the health of entities around you."));
        tooltipComponents.add(Component.literal("Spirituality Used: ").append(Component.literal("0").withStyle(ChatFormatting.YELLOW)));
        tooltipComponents.add(Component.literal("Cooldown: ").append(Component.literal("1 Seconds").withStyle(ChatFormatting.YELLOW)));
        tooltipComponents.add(getPathwayText(this.requiredClass.get()));
        tooltipComponents.add(getClassText(this.requiredSequence, this.requiredClass.get()));
        super.baseHoverText(stack, level, tooltipComponents, tooltipFlag);
    }

    @Override
    public @NotNull Rarity getRarity(ItemStack pStack) {
        return Rarity.create("WARRIOR_ABILITY", ChatFormatting.YELLOW);
    }

    @Override
    public int getPriority(LivingEntity livingEntity, LivingEntity target) {
        return 0;
    }
}

