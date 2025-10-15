package net.swimmingtuna.lotm.item.BeyonderAbilities.Monster;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.util.Lazy;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.swimmingtuna.lotm.caps.BeyonderHolder;
import net.swimmingtuna.lotm.caps.BeyonderHolderAttacher;
import net.swimmingtuna.lotm.entity.Mobs.PlayerMobEntity;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EFunctions;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EventManager;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.init.ItemInit;
import net.swimmingtuna.lotm.item.BeyonderAbilities.SimpleAbilityItem;
import net.swimmingtuna.lotm.networking.packet.UpdateItemInHandC2S;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import net.swimmingtuna.lotm.util.LeftClickHandler.LeftClickHandlerSkillP;
import net.swimmingtuna.lotm.util.LeftClickHandler.LeftClickType;
import net.swimmingtuna.lotm.util.ReachChangeUUIDs;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class CycleOfFate extends LeftClickHandlerSkillP {
    private final Lazy<Multimap<Attribute, AttributeModifier>> lazyAttributeMap = Lazy.of(this::createAttributeMap);

    public CycleOfFate(Properties properties) {
        super(properties, BeyonderClassInit.MONSTER, 1, 1000, 3600, 35, 35);
    }

    @Override
    public InteractionResult useAbilityOnEntity(ItemStack stack, LivingEntity player, LivingEntity interactionTarget, InteractionHand hand) {
        if (!player.level().isClientSide()) {
            if (!checkAll(player)) {
                return InteractionResult.FAIL;
            }
            useSpirituality(player);
            addCooldown(player);
            cycleOfFate(interactionTarget, player);
        }
        return InteractionResult.SUCCESS;
    }

    @SuppressWarnings("deprecation")
    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot == EquipmentSlot.MAINHAND) {
            return this.lazyAttributeMap.get();
        }
        return super.getDefaultAttributeModifiers(slot);
    }

    private Multimap<Attribute, AttributeModifier> createAttributeMap() {
        ImmutableMultimap.Builder<Attribute, AttributeModifier> attributeBuilder = ImmutableMultimap.builder();
        attributeBuilder.putAll(super.getDefaultAttributeModifiers(EquipmentSlot.MAINHAND));
        attributeBuilder.put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(ReachChangeUUIDs.BEYONDER_ENTITY_REACH, "Reach modifier", 20, AttributeModifier.Operation.ADDITION)); //adds a 12 block reach for interacting with entities
        attributeBuilder.put(ForgeMod.BLOCK_REACH.get(), new AttributeModifier(ReachChangeUUIDs.BEYONDER_BLOCK_REACH, "Reach modifier", 20, AttributeModifier.Operation.ADDITION)); //adds a 12 block reach for interacting with blocks, p much useless for this item
        return attributeBuilder.build();
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.literal("Upon use on an entity traps a target in a cycle of fate. If you die near the target, everything around them will be reset to how it was when you used the ability on them. Including cooldowns, position, potion effects, and, excluding you, spirituality. Each reset will cost you 1000 more spirituality than the last, and you can stop the cycle by clicking on the target again, or running out of spirituality"));
        tooltipComponents.add(Component.literal("Left click for Fate Authority: Reincarnation."));
        tooltipComponents.add(Component.literal("Spirituality Used: ").append(Component.literal("1000").withStyle(ChatFormatting.YELLOW)));
        tooltipComponents.add(Component.literal("Cooldown: ").append(Component.literal("3 Minutes").withStyle(ChatFormatting.YELLOW)));
        tooltipComponents.add(SimpleAbilityItem.getPathwayText(this.requiredClass.get()));
        tooltipComponents.add(SimpleAbilityItem.getClassText(this.requiredSequence, this.requiredClass.get()));
        super.baseHoverText(stack, level, tooltipComponents, tooltipFlag);
    }


    private static void cycleOfFate(LivingEntity interactionTarget, LivingEntity player) {
        if (!player.level().isClientSide() && !interactionTarget.level().isClientSide()) {
            int spirituality = 0;
            int sequence = -1;
            EventManager.addToRegularLoop(player, EFunctions.CYCLE_OF_FATE.get());
            EventManager.addToRegularLoop(interactionTarget, EFunctions.CYCLE_OF_FATE.get());
            player.getPersistentData().putInt("monsterCycleOfFateUser", 70);
            savePotionEffectsToTag(player, player.getPersistentData());
            player.getPersistentData().putInt("monsterCycleOfFateUserX", (int) player.getX());
            player.getPersistentData().putInt("monsterCycleOfFateUserY", (int) player.getY());
            player.getPersistentData().putInt("monsterCycleOfFateUserZ", (int) player.getZ());
            player.getPersistentData().putInt("monsterCycleOfFateUserHealth", (int) player.getHealth());
            player.getPersistentData().putInt("monsterCycleOfFateUserSequence", BeyonderUtil.getSequence(player));
            player.getPersistentData().putInt("monsterCycleOfFateUserAge", player.getPersistentData().getInt("age"));
            player.getPersistentData().putInt("monsterCycleOfFateUserAgeDecay", player.getPersistentData().getInt("ageDecay"));
            player.getPersistentData().putInt("monsterCycleOfFateUserCorruption", player.getPersistentData().getInt("corruption"));
            if (interactionTarget instanceof Player pPlayer) {
                spirituality = (int) BeyonderHolderAttacher.getHolderUnwrap(pPlayer).getSpirituality();
                sequence = BeyonderHolderAttacher.getHolderUnwrap(pPlayer).getSequence();
            }
            if (interactionTarget instanceof PlayerMobEntity playerMobEntity) {
                sequence = playerMobEntity.getCurrentSequence();
                spirituality = playerMobEntity.getSpirituality();
            }
            if (interactionTarget.getPersistentData().getInt("monsterCycleOfFate") == 0) {
                interactionTarget.getPersistentData().putInt("monsterCycleOfFate", 60);
                savePotionEffectsToTag(interactionTarget, interactionTarget.getPersistentData());
                interactionTarget.getPersistentData().putInt("monsterCycleOfFateX", (int) interactionTarget.getX());
                interactionTarget.getPersistentData().putInt("monsterCycleOfFateY", (int) interactionTarget.getY());
                interactionTarget.getPersistentData().putInt("monsterCycleOfFateZ", (int) interactionTarget.getZ());
                interactionTarget.getPersistentData().putUUID("monsterCycleOfFateHolder", player.getUUID());
                interactionTarget.getPersistentData().putInt("monsterCycleOfFateHealth", (int) interactionTarget.getHealth());
                interactionTarget.getPersistentData().putInt("monsterCycleOfFateSpirituality", spirituality);
                interactionTarget.getPersistentData().putInt("monsterCycleOfFateSequence", sequence);
                interactionTarget.getPersistentData().putInt("monsterCycleOfFateAge", interactionTarget.getPersistentData().getInt("age"));
                interactionTarget.getPersistentData().putInt("monsterCycleOfFateAgeDecay", interactionTarget.getPersistentData().getInt("ageDecay"));
                interactionTarget.getPersistentData().putInt("monsterCycleOfFateCorruption", interactionTarget.getPersistentData().getInt("corruption"));
                for (LivingEntity entity : interactionTarget.level().getEntitiesOfClass(LivingEntity.class, interactionTarget.getBoundingBox().inflate(500))) {
                    CompoundTag tag = entity.getPersistentData();
                    if (entity != interactionTarget && entity != player) {
                        EventManager.addToRegularLoop(entity, EFunctions.CYCLE_OF_FATE.get());
                        int pSpirituality;
                        int pSequence;
                        savePotionEffectsToTag(entity, tag);
                        tag.putUUID("monsterCycleOfFateHolder", player.getUUID());
                        tag.putInt("monsterCycleOfFateEntity", 70);
                        tag.putInt("monsterCycleOfFateEntityX", (int) entity.getX());
                        tag.putInt("monsterCycleOfFateEntityY", (int) entity.getY());
                        tag.putInt("monsterCycleOfFateEntityZ", (int) entity.getZ());
                        tag.putInt("monsterCycleOfFateEntityHealth", (int) entity.getHealth());
                        tag.putInt("monsterCycleOfFateEntityAge", tag.getInt("age"));
                        tag.putInt("monsterCycleOfFateEntityAgeDecay", tag.getInt("ageDecay"));
                        tag.putInt("monsterCycleOfFateEntityCorruption", tag.getInt("corruption"));
                        if (entity instanceof Player pPlayer) {
                            pSpirituality = (int) BeyonderHolderAttacher.getHolderUnwrap(pPlayer).getSpirituality();
                            pSequence = BeyonderHolderAttacher.getHolderUnwrap(pPlayer).getSequence();
                            tag.putInt("monsterCycleOfFateEntitySpirituality", (int) pSpirituality);
                            tag.putInt("monsterCycleOfFateEntitySequence", (int) pSequence);
                        }
                        if (entity instanceof PlayerMobEntity playerMobEntity) {
                            pSequence = playerMobEntity.getCurrentSequence();
                            pSpirituality = playerMobEntity.getSpirituality();
                            tag.putInt("monsterCycleOfFateEntitySpirituality", (int) pSpirituality);
                            tag.putInt("monsterCycleOfFateEntitySequence", (int) pSequence);
                        }
                    }
                }
            } else {
                interactionTarget.getPersistentData().putInt("monsterCycleOfFate", 1);
                player.getPersistentData().putInt("monsterCycleOfFateUser", 1);
            }
        }
    }

    public static void cycleOfFateDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (!entity.level().isClientSide()) {
            CompoundTag tag = entity.getPersistentData();
            int cycleCounter = tag.getInt("monsterCycleOfFateEntity");
            int cycleX = tag.getInt("monsterCycleOfFateEntityX");
            int cycleY = tag.getInt("monsterCycleOfFateEntityY");
            int cycleZ = tag.getInt("monsterCycleOfFateEntityZ");
            int cycleSpirituality = tag.getInt("monsterCycleOfFateEntitySpirituality");
            int cycleSequence = tag.getInt("monsterCycleOfFateEntitySequence");
            int cycleHealth = tag.getInt("monsterCycleOfFateEntityHealth");
            int cycleAge = tag.getInt("monsterCycleOfFateEntityAge");
            int cycleAgeDecay = tag.getInt("monsterCycleOfFateEntityAgeDecay");
            int cycleCorruption = tag.getInt("monsterCycleOfFateEntityCorruption");

            if (tag.contains("monsterCycleOfFateHolder")) {
                Player player = entity.level().getPlayerByUUID(tag.getUUID("monsterCycleOfFateHolder"));
                if (cycleCounter >= 1 && tag.getInt("monsterCycleOfFate") == 0 && tag.getInt("monsterCycleOfFateUser") == 0) {
                    if (player != null) {
                        // Cancel death FIRST
                        event.setCanceled(true);

                        // Mark as temporarily dead for visual effects
                        tag.putBoolean("monsterCycleOfFateIsDead", true);
                        entity.level().getServer().execute(() -> {
                            entity.teleportTo(cycleX, cycleY + 400, cycleZ);
                            entity.setHealth(Math.max(1.0f, cycleHealth)); // Ensure health is at least 1
                            entity.getPersistentData().putInt("age", cycleAge);
                            entity.getPersistentData().putInt("ageDecay", cycleAgeDecay);
                            entity.getPersistentData().putInt("corruption", cycleCorruption);

                            if (entity instanceof Player player1) {
                                BeyonderHolder holder = BeyonderHolderAttacher.getHolderUnwrap(player1);
                                holder.setSequence(cycleSequence);
                                holder.setSpirituality(cycleSpirituality);
                            }
                            if (entity instanceof PlayerMobEntity playerMobEntity) {
                                playerMobEntity.setSequence(cycleSequence);
                                playerMobEntity.setSpirituality(cycleSpirituality);
                            }
                        });
                    } else {
                        // Clean up if player no longer exists
                        tag.putInt("monsterCycleOfFateEntity", 0);
                        tag.putInt("monsterCycleOfFateEntityX", 0);
                        tag.putInt("monsterCycleOfFateEntityY", 0);
                        tag.putInt("monsterCycleOfFateEntityZ", 0);
                        tag.putInt("monsterCycleOfFateEntitySpirituality", 0);
                        tag.putInt("monsterCycleOfFateEntitySequence", 0);
                        tag.putInt("monsterCycleOfFateEntityHealth", 0);
                        tag.putInt("monsterCycleOfFateEntityAge", 0);
                        tag.putInt("monsterCycleOfFateEntityAgeDecay", 0);
                        tag.putInt("monsterCycleOfFateEntityCorruption", 0);
                        tag.remove("monsterCycleOfFateHolder");
                    }
                }
            }

            // Handle user death (the one who cast the ability)
            if (tag.getInt("monsterCycleOfFateUser") >= 1 && entity instanceof Player pPlayer) {
                BeyonderHolder holder = BeyonderHolderAttacher.getHolderUnwrap(pPlayer);
                if (holder.getSpirituality() >= 1000) {
                    // Cancel death FIRST
                    event.setCanceled(true);

                    int userX = tag.getInt("monsterCycleOfFateUserX");
                    int userY = tag.getInt("monsterCycleOfFateUserY");
                    int userZ = tag.getInt("monsterCycleOfFateUserZ");
                    int userHealth = tag.getInt("monsterCycleOfFateUserHealth");
                    int userSequence = tag.getInt("monsterCycleOfFateUserSequence");
                    int userAge = tag.getInt("monsterCycleOfFateUserAge");
                    int userAgeDecay = tag.getInt("monsterCycleOfFateUserAgeDecay");
                    int userCorruption = tag.getInt("monsterCycleOfFateUserCorruption");

                    // Schedule restoration for next tick
                    entity.level().getServer().execute(() -> {
                        // Restore user first
                        pPlayer.teleportTo(userX, userY, userZ);
                        pPlayer.setHealth(Math.max(1.0f, userHealth)); // Ensure health is at least 1
                        restorePotionEffectsFromTag(pPlayer, tag);
                        holder.setSequence(userSequence);
                        pPlayer.getPersistentData().putInt("age", userAge);
                        pPlayer.getPersistentData().putInt("ageDecay", userAgeDecay);
                        pPlayer.getPersistentData().putInt("corruption", userCorruption);

                        // Reset timers
                        tag.putInt("monsterCycleOfFateUser", 70);

                        // Handle all affected entities
                        for (LivingEntity living : entity.level().getEntitiesOfClass(LivingEntity.class, pPlayer.getBoundingBox().inflate(800))) {
                            CompoundTag livingTag = living.getPersistentData();
                            int livingCounter = livingTag.getInt("monsterCycleOfFate");

                            if (livingCounter >= 1) {
                                int livingX = livingTag.getInt("monsterCycleOfFateX");
                                int livingY = livingTag.getInt("monsterCycleOfFateY");
                                int livingZ = livingTag.getInt("monsterCycleOfFateZ");
                                int livingHealth = livingTag.getInt("monsterCycleOfFateHealth");
                                int livingSequence = livingTag.getInt("monsterCycleOfFateSequence");
                                int livingSpirituaity = livingTag.getInt("monsterCycleOfFateSpirituality");
                                int spiritualityMultiplier = Math.max(1, livingTag.getInt("monsterCycleOfFateMultiplier"));

                                // Use spirituality with multiplier
                                holder.useSpirituality(1000 * spiritualityMultiplier);
                                EventManager.addToRegularLoop(living, EFunctions.CYCLE_OF_FATE.get());
                                livingTag.putInt("monsterCycleOfFateMultiplier", spiritualityMultiplier + 1);

                                // Restore target entity
                                if (living instanceof Player player1) {
                                    BeyonderHolder targetHolder = BeyonderHolderAttacher.getHolderUnwrap(player1);
                                    targetHolder.setSequence(livingSequence);
                                    targetHolder.setSpirituality(livingSpirituaity);
                                }
                                if (living instanceof PlayerMobEntity playerMobEntity) {
                                    playerMobEntity.setSequence(livingSequence);
                                    playerMobEntity.setSpirituality(livingSpirituaity);
                                }

                                restorePotionEffectsFromTag(living, livingTag);
                                living.teleportTo(livingX, livingY, livingZ);
                                living.setHealth(Math.max(1.0f, livingHealth)); // Ensure health is at least 1
                                living.getPersistentData().putInt("age", livingTag.getInt("monsterCycleOfFateAge"));
                                living.getPersistentData().putInt("ageDecay", livingTag.getInt("monsterCycleOfFateAgeDecay"));
                                living.getPersistentData().putInt("corruption", livingTag.getInt("monsterCycleOfFateCorruption"));
                                livingTag.putInt("monsterCycleOfFate", 60);

                                // Handle other entities in the area
                                for (LivingEntity pEntity : living.level().getEntitiesOfClass(LivingEntity.class, living.getBoundingBox().inflate(800))) {
                                    if (pEntity != pPlayer && pEntity != living) {
                                        EventManager.addToRegularLoop(pEntity, EFunctions.CYCLE_OF_FATE.get());
                                        CompoundTag pTag = pEntity.getPersistentData();
                                        int entityCounter = pTag.getInt("monsterCycleOfFateEntity");
                                        if (entityCounter >= 1) {
                                            pTag.putBoolean("monsterCycleOfFateIsDead", false);
                                            restorePotionEffectsFromTag(pEntity, pTag);

                                            int entityX = pTag.getInt("monsterCycleOfFateEntityX");
                                            int entityY = pTag.getInt("monsterCycleOfFateEntityY");
                                            int entityZ = pTag.getInt("monsterCycleOfFateEntityZ");
                                            int entityHealth = pTag.getInt("monsterCycleOfFateEntityHealth");
                                            int entitySequence = pTag.getInt("monsterCycleOfFateEntitySequence");
                                            int entitySpirituality = pTag.getInt("monsterCycleOfFateEntitySpirituality");
                                            int entityAge = pTag.getInt("monsterCycleOfFateEntityAge");
                                            int entityAgeDecay = pTag.getInt("monsterCycleOfFateEntityAgeDecay");
                                            int entityCorruption = pTag.getInt("monsterCycleOfFateEntityCorruption");

                                            pEntity.teleportTo(entityX, entityY, entityZ);
                                            pEntity.setHealth(Math.max(1.0f, entityHealth)); // Ensure health is at least 1
                                            pEntity.getPersistentData().putInt("age", entityAge);
                                            pEntity.getPersistentData().putInt("ageDecay", entityAgeDecay);
                                            pEntity.getPersistentData().putInt("corruption", entityCorruption);

                                            if (pEntity instanceof Player player1) {
                                                BeyonderHolder entityHolder = BeyonderHolderAttacher.getHolderUnwrap(player1);
                                                entityHolder.setSequence(entitySequence);
                                                entityHolder.setSpirituality(entitySpirituality);
                                            }
                                            if (pEntity instanceof PlayerMobEntity playerMobEntity) {
                                                playerMobEntity.setSequence(entitySequence);
                                                playerMobEntity.setSpirituality(entitySpirituality);
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    });
                }
            }
        }
    }

    public static void cycleOfFateTickEvent(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (!entity.level().isClientSide()) {
            CompoundTag tag = entity.getPersistentData();
            int userTag = tag.getInt("monsterCycleOfFateUser");
            int targetTag = tag.getInt("monsterCycleOfFate");
            int entityTag = tag.getInt("monsterCycleOfFateEntity");
            int cycleX = tag.getInt("monsterCycleOfFateEntityX");
            int cycleY = tag.getInt("monsterCycleOfFateEntityY");
            int cycleZ = tag.getInt("monsterCycleOfFateEntityZ");
            boolean isDead = tag.getBoolean("monsterCycleOfFateIsDead");
            if (isDead) {
                entity.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 20, 1, false, false));
                entity.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 20, 1, false, false));
                entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20, 5, false, false));
                entity.teleportTo(cycleX, cycleY + 400, cycleZ);
            }
            if (entity.tickCount % 20 == 0) {
                if (userTag == 0 || targetTag == 0 || entityTag == 0) {
                    int effectCount = tag.getInt("monsterCyclePotionEffectsCount");
                    for (int i = 0; i < effectCount; i++) {
                        tag.remove("monsterCyclePotionEffect_" + i);
                    }
                    tag.remove("monsterCyclePotionEffectsCount");
                }

                if (userTag >= 1) {
                    tag.putInt("monsterCycleOfFateUser", userTag - 1);
                }
                if (targetTag >= 1) {
                    tag.putInt("monsterCycleOfFate", targetTag - 1);
                }
                if (entityTag >= 1) {
                    tag.putInt("monsterCycleOfFateEntity", entityTag - 1);
                }

                if (userTag == 1) {
                    tag.putInt("monsterCycleOfFateUserX", 0);
                    tag.putInt("monsterCycleOfFateMultiplier", 1);
                    tag.putInt("monsterCycleOfFateUserY", 0);
                    tag.putInt("monsterCycleOfFateUserZ", 0);
                    tag.putInt("monsterCycleOfFateUserHealth", 0);
                    tag.putInt("monsterCycleOfFateUserSequence", 0);
                    tag.putBoolean("monsterCycleOfFateIsDead", false);
                }
                if (targetTag == 1) {
                    tag.putInt("monsterCycleOfFateX", 0);
                    tag.putInt("monsterCycleOfFateY", 0);
                    tag.putInt("monsterCycleOfFateZ", 0);
                    tag.remove("monsterCycleOfFateHolder");
                    tag.putInt("monsterCycleOfFateHealth", 0);
                    tag.putInt("monsterCycleOfFateSpirituality", 0);
                    tag.putInt("monsterCycleOfFateSequence", 0);
                    tag.putBoolean("monsterCycleOfFateIsDead", false);
                }
                if (entityTag == 1) {
                    tag.putInt("monsterCycleOfFateEntityX", 0);
                    tag.putInt("monsterCycleOfFateEntityY", 0);
                    tag.putInt("monsterCycleOfFateEntityZ", 0);
                    tag.putInt("monsterCycleOfFateEntityHealth", 0);
                    tag.putInt("monsterCycleOfFateEntitySpirituality", 0);
                    tag.putInt("monsterCycleOfFateEntitySequence", 0);
                    tag.putBoolean("monsterCycleOfFateIsDead", false);
                }

                if (userTag == 0 && targetTag == 0 && entityTag == 0) {
                    EventManager.removeFromRegularLoop(entity, EFunctions.CYCLE_OF_FATE.get());
                }
            }
        }
    }

    private static void savePotionEffectsToTag(LivingEntity entity, CompoundTag tag) {
        Collection<MobEffectInstance> activeEffects = entity.getActiveEffects();
        tag.putInt("monsterCyclePotionEffectsCount", activeEffects.size());

        int i = 0;
        for (MobEffectInstance effect : activeEffects) {
            CompoundTag effectTag = new CompoundTag();
            effect.save(effectTag);
            tag.put("monsterCyclePotionEffect_" + i, effectTag);
            i++;
        }
    }

    private static void restorePotionEffectsFromTag(LivingEntity entity, CompoundTag tag) {
        for (MobEffectInstance activeEffect : new ArrayList<>(entity.getActiveEffects())) {
            entity.removeEffect(activeEffect.getEffect());
        }
        int effectCount = tag.getInt("monsterCyclePotionEffectsCount");
        for (int i = 0; i < effectCount; i++) {
            CompoundTag effectTag = tag.getCompound("monsterCyclePotionEffect_" + i);
            MobEffectInstance effect = MobEffectInstance.load(effectTag);
            if (effect != null) {
                entity.addEffect(effect);
            }
        }
    }

    public static void removeCycleEffect(LivingEntity living) {
        if (living.level().isClientSide()) {
            return;
        }
        CompoundTag playerTag = living.getPersistentData();
        clearCycleData(playerTag);
        for (LivingEntity entity : living.level().getEntitiesOfClass(LivingEntity.class, living.getBoundingBox().inflate(800))) {
            CompoundTag entityTag = entity.getPersistentData();
            if (entityTag.contains("monsterCycleOfFateHolder") && living.getUUID().equals(entityTag.getUUID("monsterCycleOfFateHolder"))) {
                clearCycleData(entityTag);
            }
        }
    }

    private static void clearCycleData(CompoundTag tag) {
        tag.putInt("monsterCycleOfFateUser", 0);
        tag.putInt("monsterCycleOfFate", 0);
        tag.putInt("monsterCycleOfFateEntity", 0);
        tag.putInt("monsterCycleOfFateUserX", 0);
        tag.putInt("monsterCycleOfFateUserY", 0);
        tag.putInt("monsterCycleOfFateUserZ", 0);
        tag.putInt("monsterCycleOfFateUserHealth", 0);
        tag.putInt("monsterCycleOfFateUserSequence", 0);
        tag.putInt("monsterCycleOfFateAge", 0);
        tag.putInt("monsterCycleOfFateAgeDecay", 0);
        tag.putInt("monsterCycleOfFateCorruption", 0);
        tag.putInt("monsterCycleOfFateX", 0);
        tag.putInt("monsterCycleOfFateY", 0);
        tag.putInt("monsterCycleOfFateZ", 0);
        tag.putInt("monsterCycleOfFateHealth", 0);
        tag.putInt("monsterCycleOfFateSpirituality", 0);
        tag.putInt("monsterCycleOfFateSequence", 0);
        tag.putInt("monsterCycleOfFateAge", 0);
        tag.putInt("monsterCycleOfFateAgeDecay", 0);
        tag.putInt("monsterCycleOfFateCorruption", 0);
        tag.putInt("monsterCycleOfFateEntityX", 0);
        tag.putInt("monsterCycleOfFateEntityY", 0);
        tag.putInt("monsterCycleOfFateEntityZ", 0);
        tag.putInt("monsterCycleOfFateEntityHealth", 0);
        tag.putInt("monsterCycleOfFateEntitySpirituality", 0);
        tag.putInt("monsterCycleOfFateEntitySequence", 0);
        tag.putInt("monsterCycleOfFateEntityAge", 0);
        tag.putInt("monsterCycleOfFateEntityDecay", 0);
        tag.putInt("monsterCycleOfFateEntityCorruption", 0);
        tag.putBoolean("monsterCycleOfFateIsDead", false);
        tag.remove("monsterCycleOfFateHolder");
        int effectCount = tag.getInt("monsterCyclePotionEffectsCount");
        for (int i = 0; i < effectCount; i++) {
            tag.remove("monsterCyclePotionEffect_" + i);
        }
        tag.remove("monsterCyclePotionEffectsCount");
    }

    @Override
    public Rarity getRarity(ItemStack pStack) {
        return Rarity.create("MONSTER_ABILITY", ChatFormatting.GRAY);
    }

    @Override
    public int getPriority(LivingEntity livingEntity, LivingEntity target) {
        if (target != null) {
            return (int) (100 - livingEntity.getHealth());
        }
        return 0;
    }

    @Override
    public <T> LeftClickType getleftClickEmpty(T item) {
        return new UpdateItemInHandC2S((Integer) item, new ItemStack(ItemInit.FATEREINCARNATION.get()));
    }
}