package net.swimmingtuna.lotm.events;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.attributes.AttributeHelper;
import net.swimmingtuna.lotm.beyonder.ApprenticeClass;
import net.swimmingtuna.lotm.beyonder.MonsterClass;
import net.swimmingtuna.lotm.beyonder.SailorClass;
import net.swimmingtuna.lotm.beyonder.WarriorClass;
import net.swimmingtuna.lotm.beyonder.api.BeyonderClass;
import net.swimmingtuna.lotm.blocks.stations.ritual_table.block.RitualUtil;
import net.swimmingtuna.lotm.capabilities.concealed_data.ConcealedUtils;
import net.swimmingtuna.lotm.capabilities.concealed_space.ConcealedSpaceUtils;
import net.swimmingtuna.lotm.capabilities.doll_data.DollUtils;
import net.swimmingtuna.lotm.capabilities.sealed_data.SealedUtils;
import net.swimmingtuna.lotm.caps.BeyonderHolder;
import net.swimmingtuna.lotm.caps.BeyonderHolderAttacher;
import net.swimmingtuna.lotm.client.Configs;
import net.swimmingtuna.lotm.commands.AbilityRegisterCommand;
import net.swimmingtuna.lotm.entity.*;
import net.swimmingtuna.lotm.entity.Mobs.*;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EFunctions;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EventManager;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EventsProvider;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.IFunction;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.init.ItemInit;
import net.swimmingtuna.lotm.item.AllyMaker;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Apprentice.*;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Monster.CycleOfFate;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Monster.LuckManipulation;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Monster.ProbabilityManipulationWipe;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Sailor.AqueousLightDrown;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Sailor.LightningRedirection;
import net.swimmingtuna.lotm.item.BeyonderAbilities.SimpleAbilityItem;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Spectator.DreamWeaving;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Spectator.PsychologicalInvisibility;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Warrior.EyeOfDemonHunting;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Warrior.MercuryLiquefication;
import net.swimmingtuna.lotm.item.BeyonderPotions.BeyonderCharacteristic;
import net.swimmingtuna.lotm.item.OtherItems.SwordOfTwilight;
import net.swimmingtuna.lotm.networking.LOTMNetworkHandler;
import net.swimmingtuna.lotm.networking.packet.DimensionalSightSealC2S;
import net.swimmingtuna.lotm.networking.packet.SyncPathwaySequencePacketS2C;
import net.swimmingtuna.lotm.networking.packet.UnsealMenuC2S;
import net.swimmingtuna.lotm.util.AllyInformation.PlayerAllyData;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import net.swimmingtuna.lotm.util.ClientData.*;
import net.swimmingtuna.lotm.util.CorruptionAndLuckHandler;
import net.swimmingtuna.lotm.util.PlayerMobs.PlayerMobSequenceData;
import net.swimmingtuna.lotm.world.worlddata.BeyonderEntityData;
import net.swimmingtuna.lotm.world.worlddata.CalamityEnhancementData;
import net.swimmingtuna.lotm.world.worlddata.Faction.FactionData;
import net.swimmingtuna.lotm.world.worlddata.Sequence0Data;
import net.swimmingtuna.lotm.world.worlddata.SpiritWorldContaminationData;
import net.swimmingtuna.lotm.world.worldgen.MirrorWorldChunkGenerator;
import net.swimmingtuna.lotm.world.worldgen.dimension.DimensionInit;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static net.swimmingtuna.lotm.beyonder.WarriorClass.newWarriorDamageNegation;
import static net.swimmingtuna.lotm.beyonder.WarriorClass.twilightTick;
import static net.swimmingtuna.lotm.blocks.MonsterDomainBlockEntity.domainDrops;
import static net.swimmingtuna.lotm.entity.Mobs.PlayerMobEntity.getDrop;
import static net.swimmingtuna.lotm.item.BeyonderAbilities.Monster.DomainOfProvidence.domainDropsExperience;
import static net.swimmingtuna.lotm.item.BeyonderAbilities.Monster.EnableDisableRipple.rippleOfMisfortune;
import static net.swimmingtuna.lotm.world.worldgen.dimension.DimensionInit.SPIRIT_WORLD_LEVEL_KEY;

@Mod.EventBusSubscriber(modid = LOTM.MOD_ID)
public class ModEvents {
    private static final Map<Item, Integer> abilityCooldowns = new HashMap<>();

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        ServerLevel level = event.getServer().getLevel(Level.OVERWORLD);
        if (level != null) {
            level.getDataStorage().computeIfAbsent(
                    PlayerAllyData::load,
                    PlayerAllyData::create,
                    "player_allies"
            );
        }
    }


    @SubscribeEvent
    public static void onLevelLoad(LevelEvent.Load event) {
        if (event.getLevel().dimensionType().equals(SPIRIT_WORLD_LEVEL_KEY)) {
            if (event.getLevel() instanceof ServerLevel spiritWorld) {
                ServerLevel overworld = spiritWorld.getServer().getLevel(Level.OVERWORLD);
                if (overworld != null && spiritWorld.getChunkSource().getGenerator() instanceof MirrorWorldChunkGenerator) {
                    ChunkGenerator newGenerator = new MirrorWorldChunkGenerator(
                            spiritWorld.getChunkSource().getGenerator().getBiomeSource(),
                            overworld.dimension()
                    );
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerJoinWorld(PlayerEvent.PlayerLoggedInEvent event) {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientAbilityCombinationData.clientSideLoginHandling();
        }
        Player player = event.getEntity();
        if (!player.level().isClientSide()) {
            Sequence0Data.sequence0DataLogin(event);
            if (player instanceof ServerPlayer serverPlayer) {
                BeyonderHolder holder = BeyonderHolderAttacher.getHolderUnwrap(player);
                if (holder.getCurrentClass() != null) {
                    LOTMNetworkHandler.sendToPlayer(new SyncPathwaySequencePacketS2C(holder.getSequence(), holder.getCurrentClass()), serverPlayer);
                } else {
                    LOTMNetworkHandler.sendToPlayer(new SyncPathwaySequencePacketS2C(holder.getSequence(), BeyonderClassInit.SEER.get()), serverPlayer);
                }
            }
            CompoundTag persistentData = player.getPersistentData();

            if (persistentData.contains("DemiseCounter")) {
                int demiseCounter = persistentData.getInt("DemiseCounter");

                if (!persistentData.contains("EntityDemise") || persistentData.getInt("EntityDemise") == 0) {
                    player.getPersistentData().putInt("EntityDemise", demiseCounter);
                }
            } else {
                if (!persistentData.contains("EntityDemise") || persistentData.getInt("EntityDemise") == 0) {

                    player.getPersistentData().putInt("EntityDemise", 0);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide()) {
            Sequence0Data.sequence0DataLogout(event);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void leftClickEmpty(PlayerInteractEvent.LeftClickEmpty event) {
        BeyonderUtil.leftClick(event.getEntity());

    }

    @SubscribeEvent
    public static void craftEvent(PlayerEvent.ItemCraftedEvent event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide()) {
            if (!(BeyonderUtil.currentPathwayAndSequenceMatchesNoException(player, BeyonderClassInit.WARRIOR.get(), 4))) {
                ItemStack craftedItem = event.getCrafting();
                if (craftedItem.getItem() == ItemInit.LIGHTNINGRUNE.get() || craftedItem.getItem() == ItemInit.CONFUSIONRUNE.get() || craftedItem.getItem() == ItemInit.FLAMERUNE.get() || craftedItem.getItem() == ItemInit.WITHERRUNE.get() || craftedItem.getItem() == ItemInit.FREEZERUNE.get()) {
                    for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                        ItemStack slot = player.getInventory().getItem(i);
                        if (slot.getItem() == craftedItem.getItem()) {
                            player.getInventory().removeItem(i, 1);
                            break;
                        }
                    }
                    player.sendSystemMessage(Component.literal("You aren't the correct pathway and/or sequence to be able to craft this.").withStyle(ChatFormatting.RED));
                }
            }
        }
    }

    private static final ThreadLocal<Boolean> PROCESSING_EFFECT = ThreadLocal.withInitial(() -> false);

    @SubscribeEvent
    public static void mobEffectEvent(MobEffectEvent.Added event) {
        if (!PROCESSING_EFFECT.get()) return;
        LivingEntity entity = event.getEntity();
        if (entity.level() instanceof ServerLevel serverLevel) {
            if (BeyonderUtil.currentPathwayAndSequenceMatchesNoException(entity, BeyonderClassInit.APPRENTICE.get(), 3) && event.getEffectInstance().getEffect().getCategory() == MobEffectCategory.HARMFUL) {
                MobEffectInstance currentEffect = event.getEffectInstance();
                int originalDuration = currentEffect.getDuration();
                int newDuration = (int) (originalDuration * 0.7);

                PROCESSING_EFFECT.set(true);
                try {
                    MobEffectInstance reducedEffect = new MobEffectInstance(
                            currentEffect.getEffect(),
                            newDuration,
                            currentEffect.getAmplifier(),
                            currentEffect.isAmbient(),
                            currentEffect.isVisible(),
                            currentEffect.showIcon()
                    );
                    entity.removeEffect(currentEffect.getEffect());
                    entity.addEffect(reducedEffect);
                } finally {
                    PROCESSING_EFFECT.set(false);
                }
            }
            CalamityEnhancementData data = CalamityEnhancementData.getInstance(serverLevel);
            int chaosLevel = data.getCalamityEnhancement();
            if (chaosLevel != 1) {
                MobEffectInstance mobEffectInstance = event.getEffectInstance();
                if (mobEffectInstance.getAmplifier() <= 5) {
                    PROCESSING_EFFECT.set(true);
                    try {
                        BeyonderUtil.applyMobEffect(
                                entity,
                                mobEffectInstance.getEffect(),
                                mobEffectInstance.getDuration(),
                                mobEffectInstance.getAmplifier() * chaosLevel,
                                mobEffectInstance.isAmbient(),
                                mobEffectInstance.isVisible()
                        );
                    } finally {
                        PROCESSING_EFFECT.set(false);
                    }
                }
            }
            if (!entity.level().isClientSide() && BeyonderUtil.hasBeneficialEffectBlocker(entity)) {
                MobEffect addedEffect = event.getEffectInstance().getEffect();
                if (addedEffect.getCategory() == MobEffectCategory.BENEFICIAL) {
                    PROCESSING_EFFECT.set(true);
                    try {
                        entity.removeEffect(addedEffect);
                    } finally {
                        PROCESSING_EFFECT.set(false);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void mobEffectEvent(MobEffectEvent.Remove event) {
        if (!event.getEntity().level().isClientSide()) {

        }
    }


    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void leftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        Player player = event.getEntity();
        if (player.getMainHandItem().getItem() instanceof SimpleAbilityItem) {
            BeyonderUtil.leftClick(player);
            event.setCanceled(true);
            return;
        }
    }

    @SubscribeEvent
    public static void onPlayerTickClient(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        Style style = BeyonderUtil.getStyle(player);
        CompoundTag playerPersistentData = player.getPersistentData();
        BeyonderHolder holder = BeyonderHolderAttacher.getHolderUnwrap(player);
        int sequence = holder.getSequence();
        if (player.level().isClientSide()) {
            if (ClientFogData.getFogTimer() >= 1) {
                ClientFogData.decrementFog();
            }
            if (ClientShouldntMoveData.getDontMoveTimer() >= 1) {
                ClientShouldntMoveData.decrementDontMoveTimer();
            }
            ClientGrayscaleData.decrementDuration();
            if (player.tickCount % 100 == 0) {
                //DimensionalSightEntity.debugLoadedChunks();
            }
            if (ClientAbilityKeyResetData.getAbilityResetTimer() >= 1) {
                ClientAbilityKeyResetData.decrementAbilityResetTimer();
                if (ClientAbilityKeyResetData.getAbilityResetTimer() == 1) {
                    ClientAbilityCombinationData.resetKeysClicked();
                    player.displayClientMessage(Component.literal("_ _ _ _ _").withStyle(ChatFormatting.BOLD), true);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTickServer(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        CompoundTag tag = player.getPersistentData();
        BeyonderHolder holder = BeyonderHolderAttacher.getHolderUnwrap(player);
        if (!(player.level() instanceof ServerLevel serverLevel)) return;
        int sequence = holder.getSequence();
        if (player.level().isClientSide() || event.phase != TickEvent.Phase.START) {
            return;
        }
        if (!player.level().isClientSide() && holder.currentClassMatches(BeyonderClassInit.MONSTER) && sequence <= 9 && player.tickCount % 5 == 0) {
            MonsterClass.checkForProjectiles(player);
        }
        if (!player.level().isClientSide() && player.tickCount % 20 == 0) {
            //boolean x = ClientAntiConcealmentData.getAntiConceal();
            //player.sendSystemMessage(Component.literal("value is " + x));
        }

        if (player instanceof ServerPlayer serverPlayer) {
            if (player.tickCount % 20 == 0) {
                AbilityRegisterCommand.tickEvent(serverPlayer);
                if (holder.getSequence() != 0 && ClientSequenceData.getCurrentSequence() == 0) {
                    ClientSequenceData.setCurrentSequence(-1);
                }

            }
            int currentCooldown = BeyonderUtil.getCooldown(serverPlayer);
            if (currentCooldown >= 1) {
                currentCooldown--;
                BeyonderUtil.setCooldown(serverPlayer, currentCooldown);
            }
        }
        BeyonderUtil.copyAbilityTick(player);
        BeyonderUtil.abilityCooldownsServerTick(event);
        DollUtils.dollPlayerTick(player);


    }

    @SubscribeEvent
    public static void sealItemCanceler(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide()) {
            EyeOfDemonHunting.demonHunterAlchemy(event);
            CompoundTag tag = player.getPersistentData();
            int sealCounter = tag.getInt("sailorSeal");
            if (sealCounter >= 1) {
                event.setCanceled(true);
            }
        }
    }


    @SubscribeEvent
    public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        Player player = event.getEntity();
        ItemStack itemStack = player.getItemInHand(event.getHand());
        if (itemStack.getItem() instanceof SimpleAbilityItem) {
            if (event.getTarget() instanceof LivingEntity livingEntity) {
                InteractionResult result = ((SimpleAbilityItem) itemStack.getItem()).useAbilityOnEntity(itemStack, player, livingEntity, event.getHand());
                if (result == InteractionResult.SUCCESS) {
                    event.setCanceled(true);
                    event.setCancellationResult(InteractionResult.SUCCESS);
                }
            }
        }
        if (player.getMainHandItem().getItem() == Items.SHEARS && event.getTarget() instanceof Goat goat) {
            if (!goat.getPersistentData().getBoolean("hasBeenSheared")) {
                ItemStack beard = new ItemStack(ItemInit.GOAT_BEARD_STRAND.get(), 1 + player.getRandom().nextInt(2));
                goat.spawnAtLocation(beard);
                goat.level().playSound(null, goat, SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 1.0F, 1.0F);
                goat.getPersistentData().putBoolean("hasBeenSheared", true);
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
            }
        }
        if (!player.level().isClientSide()) {
            if (player.getItemInHand(event.getHand()).isEmpty()) {
                if (BeyonderUtil.currentPathwayAndSequenceMatchesNoException(player, BeyonderClassInit.APPRENTICE.get(), 0)) {
                    if (event.getTarget() instanceof LivingEntity livingEntity && SealedUtils.isSealed(livingEntity)) {
                        SealedUtils.removeAllSeals(livingEntity);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void entityInteractEvent(PlayerInteractEvent.EntityInteract event) {
        MercuryLiquefication.mercuryArmorRightClick(event);

        // Send from CLIENT to SERVER
        if (event.getLevel().isClientSide() && event.getEntity().getMainHandItem().isEmpty()) {
            if (ClientWormOfStarData.getWormCount() > 1) {
                LOTMNetworkHandler.sendToServer(new UnsealMenuC2S(event.getTarget().getId()));
            }
        }
    }

    @SubscribeEvent
    public static void rightClickEmpty(PlayerInteractEvent.RightClickEmpty event) {
        MercuryLiquefication.mercuryRightClick(event);

        if (event.getLevel().isClientSide() && event.getEntity().getMainHandItem().isEmpty()) {
            if (ClientWormOfStarData.getWormCount() > 1) {
                LOTMNetworkHandler.sendToServer(new UnsealMenuC2S(event.getEntity().getId()));
            }
        }
        if (event.getLevel().isClientSide() && ClientSequenceData.getCurrentSequence() <= 3) {
            Player player = event.getEntity();
            ItemStack heldItem = player.getMainHandItem();
            if (heldItem.isEmpty()) {
                heldItem = player.getOffhandItem();
            }
            if (heldItem.getItem() instanceof DimensionalSight) {
                LOTMNetworkHandler.sendToServer(new DimensionalSightSealC2S());
            }
        }
    }


    @SubscribeEvent
    public static void onEntityTravelDimension(EntityTravelToDimensionEvent event) {
        Entity entity = event.getEntity();
        ResourceKey<Level> originalDim = entity.level().dimension();
        ResourceKey<Level> targetDim = event.getDimension();
        if (entity instanceof LivingEntity living) {
            if (ConcealedSpaceUtils.insideConcealedSpace(living)) {
                if (originalDim.equals(DimensionInit.CONCEALED_SPACE_LEVEL_KEY)) {
                    ConcealedUtils.removeConcealment(living, ConcealedSpaceUtils.getSpaceUUID(living));
                }
            }
        }
    }


    @SubscribeEvent
    public static void handleLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity livingEntity = event.getEntity();
        CompoundTag tag = livingEntity.getPersistentData();
        Level level = livingEntity.level();
        if (level instanceof ServerLevel serverLevel) {
            if (BeyonderUtil.getSequence(livingEntity) <= 2 && BeyonderUtil.getSequence(livingEntity) != -1 && livingEntity instanceof Player player) {
                player.getFoodData().setFoodLevel(20);
                player.getFoodData().setSaturation(20);
            }
            if (tag.getInt("LOTMinCombat") >= 1) {
                tag.putInt("LOTMinCombat", tag.getInt("LOTMinCombat") - 1);
            }
            if (tag.getInt("gotHitByMentalAttack") >= 1) {
                float health = livingEntity.getHealth();
                if (Float.isNaN(health) || health < 0.0F) {
                    livingEntity.kill();
                }
                tag.putInt("gotHitByMentalAttack", tag.getInt("gotHitByMentalAttack") - 1);
            }
            if (tag.getInt("abilityCooldown") >= 1) {
                tag.putInt("abilityCooldown", tag.getInt("abilityCooldown") - 1);
            }

            if (livingEntity.isUnderWater()) {
                if (AttributeHelper.getWaterBreathing(livingEntity) == 1.0) {
                    livingEntity.setAirSupply(300);
                }
            }
            event.getEntity().getCapability(EventsProvider.EVENTS_DATA).ifPresent(cap -> {
                // Process world events
                List<IFunction> listW = cap.getWorldEvents();
                for (int i = 0; i < listW.size(); i++) {
                    try {
                        IFunction obj = listW.get(i);
                        //LOTM.LOGGER.info("Calling world event: {}", obj.toString());
                        obj.use(event);
                    } catch (Exception e) {
                        IFunction obj = listW.get(i);
                        LOTM.LOGGER.info("ISSUE WITH TICK EVENT BECAUSE OF " + obj.toString());
                    }
                }

                // Process regular events
                if (tag.getInt("inTwilight") == 0 && tag.getInt("cancelTick") == 0) {
                    List<IFunction> listR = cap.getRegularEvents();
                    for (int i = 0; i < listR.size(); i++) {
                        try {
                            IFunction obj = listR.get(i);
                            //LOTM.LOGGER.info("Calling regular event: {}", obj.toString());
                            obj.use(event);
                        } catch (Exception e) {
                            IFunction obj = listW.get(i);
                            LOTM.LOGGER.info("ISSUE WITH TICK EVENT BECAUSE OF " + obj.toString());
                        }
                    }
                }
                cap.deleteAllMarked();
            });
            CorruptionAndLuckHandler.corruptionAndLuckManagers(serverLevel, livingEntity);
            twilightTick(event);
            SwordOfTwilight.twilightSwordTick(event);
            if (tag.getInt("inTwilight") == 0 && tag.getInt("cancelTick") == 0) {
                //mob ticks
                //MatterAccelerationBlocks.matterAccelerationBlocksMobTick(event);
                BeyonderEntityData.regenerateSpirituality(event);


                //regular ticks
                BeyonderUtil.flyingTick(event);
                BeyonderUtil.effectTick(event);
                DimensionalSightSealEntity.dimensionalSightSealTick(livingEntity);
                BeyonderUtil.ageHandlerTick(event);


                //MonsterClass.luckDenial(livingEntity);
                //MonsterCalamityIncarnation.calamityTickEvent(event);
                //LightConcealment.lightConcealmentTick(event);
                //SpectatorClass.demiseTick(event);
                //AqueousLightDrown.aqueousLightDrownTick(event);
                //ExtremeColdness.extremeColdnessTick(event);
                //StormSeal.stormSealTick(event);
                //SpatialMaze.mazeTick(livingEntity);
                //AqueousLightDrown.lightTickEvent(livingEntity);
                //TsunamiSeal.sealTick(event);
                //FalseProphecy.falseProphecyTick(livingEntity);
                //AuraOfChaos.auraOfChaos(event);
                //PsycheStorm.psycheStormTick(event);
                //AuraOfGlory.auraOfGloryAndTwilightTick(event);
                //misfortuneLightningStorm(livingEntity);
                //Gigantification.gigantificationDestroyBlocks(event);
                //LightOfDawn.lightOfDawnTick(event);
                //doubleProphecyDamageHelper(event);
                //DoorLayering.doorLayeringTick(event);
                //Conceptualization.conceptualizationTick(event);
                //Starfall.starfallTick(event);
                //MonsterClass.calamityExplosion(livingEntity);
                //TwilightManifestation.twilightManifestationTick(event);
                //MercuryLiquefication.mercuryArmorTick(event);
                //MercuryLiquefication.mercuryLiqueficationTick(event);
                //InvisibleHand.invisibleHandTick(event);
                //Gigantification.gigantificationScale(event);
                //EnableOrDisableProtection.warriorProtectionTick(event);
                //GuardianBoxEntity.decrementGuardianTimer(livingEntity);
                //EyeOfDemonHunting.eyeTick(event);
                //WintryBlade.wintryBladeTick(event);
                //DeathKnell.deathKnellNegativeTick(livingEntity);
                //ProbabilityManipulationInfiniteMisfortune.inifniteMisfortune(event);
                //probabilityManipulationWorld(livingEntity);
                //CycleOfFate.cycleOfFateTickEvent(event);
                //DreamWalking.dreamWalkingTick(event);
                //MisfortuneManipulation.livingTickMisfortuneManipulation(event);
                //ConcealedUtils.timerTick(livingEntity);
                //DawnArmory.dawnArmorTickEvent(event);
                //FactionData.factionDecrementer(event);
                //envisionKingdom(livingEntity, level);
                //SealedUtils.timerTick(livingEntity);
                //SailorClass.rainEyesTickEvent(event);
                //GravityManipulation.gravityManipulationTickEvent(event);
                //PsychologicalInvisibility.psychologicalInvisibilityTick(event);
                //Symbolization.symbolizationTick(event);
                //ApprenticeClass.enableWaterWalking(event);
                //SpatialCageEntity.cageTick(livingEntity);
                //BlinkState.secretsSorcererBlinkState(event);
                //Exile.exileTickEvent(event);
                //DoorMirage.mirageTick(livingEntity);
                //ApprenticeClass.apprenticeTick(event);
                //MisfortuneImplosion.misfortuneImplosionLightning(event);
                //VolcanicEruption.volcanicEruptionTick(event);
                //LightningRedirection.lightningRedirectionTick(event);
                //TrickTelekenisis.trickMasterTelekenisisPassive(event);
                //Prophecy.prophecyTick(event);
                //SpectatorClass.prophecyTickEvent(event);
                //dreamIntoReality(livingEntity);
                //acidicRainTick(livingEntity);
                //lightningStorm(livingEntity);
                //tsunami(livingEntity);
                //ragingBlowsTick(livingEntity);
                //waterSphereCheck(livingEntity);
                //windManipulationFlight(livingEntity);
                //sirenSongs(livingEntity);
                //starOfLightning(livingEntity);
                //sirenSongsTick(livingEntity);
                //DivineHandRightEntity.divineHandCooldownDecrease(livingEntity);
                //earthquake(livingEntity);
                //hurricane(livingEntity);
                //extremeColdness(livingEntity);
                //calamityIncarnationTsunamiTick(livingEntity);
                //envisionBarrier(livingEntity);
                //manipulateMovement(livingEntity);
                //consciousnessStroll(livingEntity);
                //calamityIncarnationTornado(livingEntity);
                //windManipulationGuide(livingEntity);
                //RagingBlows.ragingCombo(event);
                //windManipulationSense(livingEntity);
                //sailorLightningTravel(livingEntity);
                //monsterDomainIntHandler(livingEntity);
                //nightmareTick(livingEntity);
                //MonsterClass.calamityUndeadArmy(livingEntity);
                //calamityLightningStorm(livingEntity);
                //warriorDangerSense(livingEntity);
                //MonsterClass.decrementMonsterAttackEvent(livingEntity);
                //onChaosWalkerCombat(livingEntity);
                //monsterDangerSense(event);
                //GlobeOfTwilight.globeOfTwilightTick(event);
                //SilverRapier.mercuryTick(event);
                //FateReincarnation.monsterReincarnationChecker(event);
                //TwilightAccelerate.twilightAccelerateTick(event);
                //TwilightFreeze.twilightFreezeTick(event);
                //TwilightLight.twilightLightTick(event);
            }
        }
    }

    @SubscribeEvent
    public static void blockRightClickEvent(PlayerInteractEvent.RightClickBlock event) {
        ApprenticeClass.doorRightClick(event);
        FactionData.factionBlockInteractProtection(event);
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        Player player = event.getEntity();
        CompoundTag tag = player.getPersistentData();
        BeyonderHolder holder = BeyonderHolderAttacher.getHolderUnwrap(player);
        if (player.level().isClientSide()) return;
        SailorClass.sailorLightningPassive(event);
        TrickElectricShock.trickMasterShockPassive(event);
    }

    @SubscribeEvent
    public static void projectileImpactEvent(ProjectileImpactEvent event) {
        Entity projectile = event.getProjectile();
        if (!projectile.level().isClientSide()) {
            SailorClass.sailorProjectileLightning(event);
        }
    }

    @SubscribeEvent
    public static void blockBreakEvent(BlockEvent.BreakEvent event) {
        SpiritWorldContaminationData.onBlockBreak(event);
        FactionData.factionBlockBreakProtection(event);
    }

    @SubscribeEvent
    public static void blockPlaceEvent(BlockEvent.EntityPlaceEvent event) {
        FactionData.factionBlockPlaceProtection(event);
    }


    @SubscribeEvent
    public static void attackEvent(LivingAttackEvent event) {
        LivingEntity attacked = event.getEntity();
        Entity attacker = event.getSource().getEntity();
        DamageSource source = event.getSource();
        if (!attacked.level().isClientSide()) {
            if (AttributeHelper.getJumpBoost(attacked) >= 1) {
                int fallCancel = (int) (AttributeHelper.getJumpBoost(attacked) * 10.0);
                if (source.is(DamageTypes.FALL) && event.getAmount() < fallCancel) {
                    event.setCanceled(true);
                }
            }
            WarriorClass.warriorAttackEvent(event);
            Symbolization.symbolizationAttack(event);
            ApprenticeClass.apprenticeAttackEvent(event);
            if (BeyonderUtil.isCreative(attacked)) {
                event.setCanceled(true);
            }
            if (AttributeHelper.getFireResistance(attacked) == 3 && (source.is(DamageTypes.ON_FIRE) || source.is(DamageTypes.IN_FIRE) || source.is(DamageTypes.HOT_FLOOR) || source.is(DamageTypes.LAVA))) {
                event.setCanceled(true);
                return;
            }
        }
        if (attacker != null) {
            if (!attacked.level().isClientSide() && !attacker.level().isClientSide()) {
                if (attacked.getPersistentData().getInt("cancelTick") >= 1 && attacker.getPersistentData().getInt("cancelTick") == 0) {
                    attacked.invulnerableTime = 100;
                }
                if (attacker.getPersistentData().getInt("dreamWeavingDeathTimer") >= 1 && attacker instanceof LivingEntity livingAttacker) {
                    attacker.hurt(attacker.damageSources().generic(), event.getAmount() * 3.0f);
                    attacked.setHealth(attacked.getHealth() - 1.5f);
                }
                if (attacked.getPersistentData().getInt("dreamWeavingDeathTimer") >= 1) {
                    event.setCanceled(true);
                }
                if (attacker instanceof LivingEntity) {
                    RitualUtil.ritualAttack(event);
                    SailorClass.sailorAttackEvent(event);
                }
                if (attacked.getPersistentData().contains("spatialCageSealUUID") && SealedUtils.hasSpecificSeal(attacked, attacked.getPersistentData().getUUID("spatialCageSealUUID"))) {
                    event.setCanceled(true);
                }
                attacked.getPersistentData().putInt("LOTMinCombat", 300);
                attacker.getPersistentData().putInt("LOTMinCombat", 300);
                DoorMirage.doorMirageAttackEvent(event);
                BlinkAfterimage.travelerBlinkPassive(event);
                CompoundTag tag = attacked.getPersistentData();
                TrickEscapeTrick.escapeTrickAttackEvent(event);
                String entityName = event.getSource().getMsgId().toLowerCase();
                ApprenticeClass.apprenticeAttackEvent(event);
                if (BeyonderUtil.currentPathwayAndSequenceMatchesNoException(attacked, BeyonderClassInit.SAILOR.get(), 1) && (event.getSource().getMsgId().toLowerCase().contains("lightning") || event.getSource().getMsgId().toLowerCase().contains("thunder"))) {
                    attacked.heal(2.0f);
                    event.setCanceled(true);
                }
                CompoundTag sourceTag = attacker.getPersistentData();

                //SAILOR FLIGHT
                if (tag.getInt("sailorFlightDamageCancel") != 0 && event.getSource().is(DamageTypes.FALL)) {
                    event.setCanceled(true);
                    tag.putInt("sailorFlightDamageCancel", 0);
                }
                int ignoreDamage = tag.getInt("luckIgnoreDamage");
                if (ignoreDamage >= 1) {
                    event.setCanceled(true);
                    LuckManipulation.putIgnoreDamage(attacked, attacked.getPersistentData().getInt("luckIgnoreDamage") - 1);
                }
                if (tag.getInt("inStormSeal") >= 1) {
                    event.setCanceled(true);
                }

                MonsterClass.monsterDodgeAttack(event);
                if (attacker instanceof LivingEntity livingEntity) {
                    if (livingEntity.getMainHandItem().getItem() instanceof AllyMaker) {
                        event.setCanceled(true);
                    }
                }
                if (BeyonderUtil.currentPathwayAndSequenceMatchesNoException(attacked, BeyonderClassInit.MONSTER.get(), 5)) {
                    if (attacker instanceof LivingEntity living) {
                        EventManager.addToRegularLoop(living, EFunctions.DECREMENT_MONSTER_ATTACK_EVENT.get());
                        attacker.getPersistentData().putInt("attackedMonster", 100);
                    }
                }
                if (attacker.getPersistentData().getInt("beneficialFalseProphecyAttack") >= 1) {
                    attacker.getPersistentData().putInt("beneficialDamageDoubled", 5);
                    attacker.getPersistentData().putBoolean("shouldDoubleProphecyDamage", true);
                    if (attacker instanceof LivingEntity livingEntity) {
                        EventManager.addToRegularLoop(livingEntity, EFunctions.FALSE_PROPHECY_DOUBLE_DAMAGE.get());
                    }
                    attacker.getPersistentData().putInt("beneficialFalseProphecyAttack", 0);
                }
                if (attacker.getPersistentData().getInt("beneficialDamageDoubled") >= 1 && attacker.getPersistentData().getBoolean("shouldDoubleProphecyDamage")) {
                    if (attacker instanceof LivingEntity livingEntity) {
                        EventManager.addToRegularLoop(livingEntity, EFunctions.FALSE_PROPHECY_DOUBLE_DAMAGE.get());
                    }
                    attacker.getPersistentData().putInt("beneficialDamageDoubled", attacker.getPersistentData().getInt("beneficialDamageDoubled") - 1);
                    event.setCanceled(true);
                    attacker.getPersistentData().putBoolean("shouldDoubleProphecyDamage", false);
                    attacked.hurt(BeyonderUtil.magicSource(attacker, attacked), event.getAmount() * 2);
                }
                if (attacker.getPersistentData().getInt("harmfulFalseProphecyAttack") >= 1) {
                    attacker.getPersistentData().putInt("luckDoubleDamage", attacker.getPersistentData().getInt("luckDoubleDamage") + 5);
                    attacker.getPersistentData().putInt("harmfulFalseProphecyAttack", 0);
                }

                int stoneImmunity = tag.getInt("luckStoneDamageImmunity");
                int meteorImmunity = tag.getInt("calamityMeteorImmunity");
                int mcLightningImmunity = tag.getInt("luckMCLightningImmunity");
                int lotmLightningDamage = tag.getInt("luckLightningLOTMDamage");
                int lotmLightningImmunity = tag.getInt("calamityLOTMLightningImmunity");
                int lightningStormImmunity = tag.getInt("calamityLightningStormImmunity");
                if (attacker instanceof StoneEntity) {
                    if (stoneImmunity >= 1) {
                        event.setCanceled(true);
                    }
                }
                if (attacker instanceof MeteorEntity || attacker instanceof MeteorNoLevelEntity) {
                    if (meteorImmunity >= 1) {
                        event.setCanceled(true);
                    }
                }
                if (event.getSource().is(DamageTypes.LIGHTNING_BOLT)) {
                    if (mcLightningImmunity >= 1) {
                        event.setCanceled(true);
                    }
                }
                if (attacker instanceof LightningEntity) {
                    if (lotmLightningImmunity >= 1 || lightningStormImmunity >= 1) {
                        event.setCanceled(true);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void livingJumpEvent(LivingEvent.LivingJumpEvent event) {
        LivingEntity entity = event.getEntity();
        if (!entity.level().isClientSide()) {
            CompoundTag tag = entity.getPersistentData();
            int falseProphecyBeneficial = tag.getInt("beneficialFalseProphecyJump");
            int falseProphecyHarmful = tag.getInt("harmfulFalseProphecyJump");
            if (falseProphecyBeneficial >= 1) {
                tag.putInt("falseProphecyJumpBeneficial", tag.getInt("falseProphecyJumpBeneficial") + 1);
            }
            if (falseProphecyHarmful >= 1) {
                tag.putInt("falseProphecyJumpHarmful", tag.getInt("falseProphecyJumpHarmful") + 1);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerJump(LivingEvent.LivingJumpEvent event) {
        LivingEntity living = event.getEntity();
        if (AttributeHelper.getJumpBoost(living) == 0) {
            return;
        }
        living.setDeltaMovement(living.getDeltaMovement().add(0, AttributeHelper.getJumpBoost(event.getEntity()), 0));
        living.hurtMarked = true;
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        float breakSpeed = (float) AttributeHelper.getDigSpeed(player);
        if (breakSpeed != 0.0F) {
            event.setNewSpeed(event.getOriginalSpeed() * breakSpeed);
        }
    }

    @SubscribeEvent
    public static void hurtEvent(LivingHurtEvent event) {
        Entity entity = event.getEntity();
        CompoundTag tag = entity.getPersistentData();
        DamageSource source = event.getSource();
        Entity entitySource = source.getEntity();
        if (!event.getEntity().level().isClientSide()) {
            BeyonderUtil.beyonderSuppressionEvent(event);
            FactionData.factionHurtCheck(event);
            PsychologicalInvisibility.psychologicalInvisibilityAttack(event);
            Teleportation.teleportationHurtEvent(event);
            BeyonderUtil.ageHandlerHurt(event);
            GuardianBoxEntity.guardianHurtEvent(event);
            newWarriorDamageNegation(event);
            MercuryLiquefication.mercuryArmorHurt(event);
            Entity entitySourceOwner = source.getEntity();

            if (entitySource != null) {
                if (entitySourceOwner instanceof Projectile projectile && projectile.getOwner() != null) {
                    entitySourceOwner = projectile.getOwner();
                }
                if (entity.getPersistentData().getInt("dreamWeavingDeathTimer") >= 1) {
                    event.setCanceled(true);
                }
                if (entitySourceOwner instanceof LivingEntity living && BeyonderUtil.currentPathwayAndSequenceMatchesNoException(living, BeyonderClassInit.SAILOR.get(), 6)) {
                    float bonusAmount = 25 - (BeyonderUtil.getSequence(living) * 3);
                    if (source.getDirectEntity() == living && living.getMainHandItem().isEmpty() && living.getOffhandItem().isEmpty()) {
                        event.setAmount(event.getAmount() + bonusAmount);
                    }
                }
                if (entitySourceOwner instanceof LivingEntity living && BeyonderUtil.currentPathwayAndSequenceMatchesNoException(living, BeyonderClassInit.SAILOR.get(), 8)) {
                    float health = living.getHealth();
                    float maxHealth = living.getMaxHealth();
                    int percentHealth = (int) ((health / maxHealth) * 100);
                    int missingHealthPercent = 100 - percentHealth;
                    float damage = event.getAmount();
                    float damageMultiplier = 1.0f + (missingHealthPercent * 0.004f);
                    event.setAmount(damage * damageMultiplier);
                }
                CompoundTag sourceTag = entitySource.getPersistentData();
                if (entity instanceof LivingEntity living) {
                    if (living.getPersistentData().getInt("twilightGiantProtectionRitual") >= 1) {
                        event.setAmount(event.getAmount() * 0.75f);
                    }
                    if (entitySourceOwner.getPersistentData().getInt("solomonsMask") >= 1 && BeyonderUtil.isEntityAlly(living, entitySourceOwner)) {
                        event.setAmount(event.getAmount() * 2.0f);
                    }
                    if (tag.contains("spatialCageSealUUID") && SealedUtils.hasSpecificSeal(living, tag.getUUID("spatialCageSealUUID"))) {
                        event.setCanceled(true);
                    }
                    int resLevel = (int) AttributeHelper.getFireResistance(living);
                    if (resLevel > 0) {
                        switch (resLevel) {
                            case 3:
                                if (source.is(DamageTypes.LAVA)) {
                                    event.setAmount(0);
                                }
                            case 2:
                                if (source.is(DamageTypes.HOT_FLOOR))
                                    event.setAmount(0);
                            case 1:
                                if (source.is(DamageTypes.ON_FIRE) || source.is(DamageTypes.IN_FIRE))
                                    event.setAmount(0);
                                break;
                        }
                    }
                    TrickEscapeTrick.escapeTrickHurtEvent(event);
                    if (BeyonderUtil.currentPathwayAndSequenceMatchesNoException(living, BeyonderClassInit.SAILOR.get(), 1) && (entitySource.getName().getString().toLowerCase().contains("lightning") || entitySource.getName().getString().toLowerCase().contains("thunder") || entitySource.toString().toLowerCase().contains("lightning") || entitySource.toString().toLowerCase().contains("thunder"))) {
                        event.setCanceled(true);
                        event.setAmount(0);
                    }

                    if (entitySourceOwner instanceof LivingEntity livingEntity) {
                        if (BeyonderUtil.areAllies(livingEntity, living)) {
                            event.setAmount(event.getAmount() * 0.6f);
                        }
                    }
                    MonsterClass.monsterDodgeAttack(event);
                    int stoneImmunity = tag.getInt("luckStoneDamageImmunity");
                    int stoneDamage = tag.getInt("luckStoneDamage");
                    int meteorDamage = tag.getInt("luckMeteorDamage");
                    int meteorImmunity = tag.getInt("calamityMeteorImmunity");
                    int MCLightingDamage = tag.getInt("luckLightningMCDamage");
                    int mcLightningImmunity = tag.getInt("luckMCLightningImmunity");
                    int calamityExplosionOccurrenceDamage = tag.getInt("calamityExplosionOccurrence");
                    int lotmLightningDamage = tag.getInt("luckLightningLOTMDamage");
                    int lightningBoltResistance = tag.getInt("calamityLightningBoltMonsterResistance");
                    int lotmLightningDamageCalamity = tag.getInt("calamityLightningStormResistance");
                    int tornadoResistance = tag.getInt("luckTornadoResistance");
                    int lotmLightningImmunity = tag.getInt("calamityLOTMLightningImmunity");
                    int lightningStormImmunity = tag.getInt("calamityLightningStormImmunity");
                    Level level = entity.level();
                    int enhancement = 1;
                    if (level instanceof ServerLevel serverLevel) {
                        enhancement = CalamityEnhancementData.getInstance(serverLevel).getCalamityEnhancement();
                    }
                    if (enhancement >= 2) {
                        event.setAmount((float) (event.getAmount() + (enhancement * 0.25)));
                    }
                    if (entitySource instanceof StoneEntity) {
                        if (stoneImmunity >= 1) {
                            event.setCanceled(true);
                        } else if (stoneDamage >= 1) {
                            event.setAmount(event.getAmount() / 2);
                        }
                    }
                    if (entitySource instanceof MeteorEntity || entitySource instanceof MeteorNoLevelEntity) {
                        if (meteorImmunity >= 1) {
                            event.setCanceled(true);
                        } else if (meteorDamage >= 1) {
                            event.setAmount(event.getAmount() / 2);
                        }
                    }
                    if (source.is(DamageTypes.LIGHTNING_BOLT)) {
                        if (mcLightningImmunity >= 1) {
                            event.setCanceled(true);
                        } else if (MCLightingDamage >= 1) {
                            event.setAmount(event.getAmount() / 2);
                        }
                    }
                    if (source.is(DamageTypes.EXPLOSION)) {
                        if (calamityExplosionOccurrenceDamage >= 1) {
                            event.setAmount(event.getAmount() / 2);
                        }
                    }
                    if (entitySource instanceof LightningEntity) {
                        if (lotmLightningImmunity >= 1 || lightningStormImmunity >= 1) {
                            event.setCanceled(true);
                        } else if (lotmLightningDamage >= 1 || lightningBoltResistance >= 1 || lotmLightningDamageCalamity >= 1) {
                            event.setAmount(event.getAmount() / 2);
                        }
                    }
                }
                //SAILOR FLIGHT
                if (entity instanceof Player player) {
                    int flightCancel = tag.getInt("sailorFlightDamageCancel");
                    if (!player.level().isClientSide()) {

                        //SAILOR FLIGHT
                        if (flightCancel != 0 && event.getSource() == player.damageSources().fall()) {
                            event.setCanceled(true);
                            tag.putInt("sailorFlightDamageCancel", 0);
                        }
                    }
                    rippleOfMisfortune(player);

                    //MONSTER LUCK
                    int doubleDamage = tag.getInt("luckDoubleDamage");
                    int ignoreDamage = tag.getInt("luckIgnoreDamage");
                    int halveDamage = tag.getInt("luckHalveDamage");
                    if (halveDamage >= 1) {
                        event.setAmount(event.getAmount() / 2);
                        tag.putInt("luckHalveDamage", halveDamage - 1);
                    }
                    if (ignoreDamage >= 1) {
                        event.setCanceled(true);
                        if (entity instanceof LivingEntity living) {
                            LuckManipulation.putIgnoreDamage(living, entity.getPersistentData().getInt("luckIgnoreDamage") - 1);
                        }
                    } else if (doubleDamage >= 1) {
                        event.setAmount(event.getAmount() * 2);
                        entity.getPersistentData().putInt("luckDoubleDamage", entity.getPersistentData().getInt("luckDoubleDamage") - 1);

                    }
                }


                //STORM SEAL
                if (entity.getPersistentData().getInt("inStormSeal") >= 1) {
                    event.setCanceled(true);
                }
            }
            if (entity instanceof PlayerMobEntity playerMob && playerMob.getMaxlife() == 4) {
                event.setCanceled(true);
                event.setAmount(0);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (event.isWasDeath() && event.getOriginal().getPersistentData().contains(AbilityRegisterCommand.REGISTERED_ABILITIES_KEY)) {
            CompoundTag originalAbilities = event.getOriginal().getPersistentData().getCompound(AbilityRegisterCommand.REGISTERED_ABILITIES_KEY);
            event.getEntity().getPersistentData().put(AbilityRegisterCommand.REGISTERED_ABILITIES_KEY, originalAbilities.copy());
        }
    }


    @SubscribeEvent
    public static void deathEvent(LivingDeathEvent event) {
        LivingEntity livingEntity = event.getEntity();
        CompoundTag tag = livingEntity.getPersistentData();
        Entity entityAttacker = event.getSource().getEntity();
        Level level = livingEntity.level();
        if (entityAttacker instanceof Projectile projectile && projectile.getOwner() != null) {
            if (projectile.getOwner() instanceof Player) {
                entityAttacker = projectile.getOwner();
            }
        }
        if (!level.isClientSide()) {
            if (entityAttacker != null) {
                entityAttacker.getPersistentData().putInt("solomonsMaskDeathTimer", 0);
            }
            if (ConcealedSpaceUtils.insideConcealedSpace(livingEntity)) {
                if (level.dimension().equals(DimensionInit.CONCEALED_SPACE_LEVEL_KEY)) {
                    ConcealedUtils.removeConcealment(livingEntity, ConcealedSpaceUtils.getSpaceUUID(livingEntity));
                }
            }
            if (livingEntity instanceof Player pPlayer) {
                ProbabilityManipulationWipe.wipeProbablility(tag);
            }
            boolean isValidPlayerAttack = false;
            boolean areAllies = false;
            if (entityAttacker instanceof Player || (entityAttacker instanceof PlayerMobEntity playerMobEntity && playerMobEntity.getCreator() != null) ||(entityAttacker instanceof Projectile projectile && projectile.getOwner() != null && projectile.getOwner() instanceof Player)) {
                isValidPlayerAttack = true;
                if (entityAttacker instanceof LivingEntity livingAttacker) {
                    areAllies = BeyonderUtil.areAllies(livingAttacker, livingEntity);
                } else if (entityAttacker instanceof Projectile projectile && projectile.getOwner() instanceof LivingEntity livingOwner) {
                    areAllies = BeyonderUtil.areAllies(livingOwner, livingEntity);
                }
            }
            if (BeyonderUtil.isBeyonder(livingEntity) && !event.isCanceled() && entityAttacker != livingEntity && livingEntity instanceof Player && isValidPlayerAttack && !areAllies) {
                int sequence = BeyonderUtil.getSequence(livingEntity);
                BeyonderClass pathway = BeyonderUtil.getPathway(livingEntity);
                boolean resetSequence = Configs.COMMON.shouldResetSequence.get();
                boolean safetyNet = Configs.COMMON.pathwaySafetyNet.get();
                boolean dropCharacteristic = Configs.COMMON.shouldDropCharacteristic.get();
                boolean fateReincarnation = livingEntity.getPersistentData().getInt("monsterReincarnationCounter") >= 1;
                List<? extends Integer> safeSequences = Configs.COMMON.safeSequences.get();
                boolean isProtectedSequence = safeSequences.contains(sequence);
                if (dropCharacteristic && (!safetyNet || !isProtectedSequence)) {
                    ItemStack stack = new ItemStack(ItemInit.BEYONDER_CHARACTERISTIC.get());
                    if (fateReincarnation) {
                        BeyonderCharacteristic.setData(stack, BeyonderClassInit.MONSTER.get(), 1, false, 1);
                    } else {
                        BeyonderCharacteristic.setData(stack, pathway, sequence, false, 1);
                    }
                    ItemEntity itemEntity = new ItemEntity(level, livingEntity.getX(), livingEntity.getY(), livingEntity.getZ(), stack);
                    livingEntity.level().addFreshEntity(itemEntity);

                    if (!resetSequence) {
                        if (sequence == 9) {
                            BeyonderUtil.resetPathway(livingEntity);
                        } else {
                            BeyonderUtil.setSequence(livingEntity, sequence + 1);
                        }
                    } else {
                        BeyonderUtil.removePathway(livingEntity);
                    }
                }
            }
            CycleOfFate.cycleOfFateDeath(event);


            AqueousLightDrown.lightDeathEvent(event);
            CorruptionAndLuckHandler.onPlayerDeath(event);

            if (tag.getInt("inStormSeal") >= 1) {
                event.setCanceled(true);
                livingEntity.setHealth(5.0f);
            }
            tag.putDouble("corruption", 0);
            tag.putInt("age", 0);
            if (livingEntity instanceof Player player) {
                byte[] keysClicked = new byte[5];
                player.getPersistentData().putByteArray("keysClicked", keysClicked);

            }
            if (livingEntity instanceof Player && livingEntity.getCommandSenderWorld().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
                DamageSource source = event.getSource();
                Entity trueSource = source.getEntity();
                if (trueSource instanceof Player player) {
                    ItemStack stack = player.getUseItem();
                    int looting = stack.getEnchantmentLevel(Enchantments.MOB_LOOTING);
                    ItemStack drop = getDrop(livingEntity, source, looting);
                    if (!drop.isEmpty()) {
                        player.drop(drop, true);
                    }
                }
            }
            SealedUtils.removeAllSeals(livingEntity);
        }
    }

    @Mod.EventBusSubscriber(modid = LOTM.MOD_ID)
    public static class SpawnHandler {

        @SubscribeEvent
        public static void onCheckSpawn(MobSpawnEvent.FinalizeSpawn event) {
            if (event.getEntity() instanceof PlayerMobEntity) {
                ResourceKey<Level> worldKey = event.getLevel().getLevel().dimension();
            }
        }
    }


    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        if (!event.getEntity().level().isClientSide()) {
            domainDrops(event);
        }
    }

    @SubscribeEvent
    public static void onLivingDropExperience(LivingExperienceDropEvent event) {
        if (!event.getEntity().level().isClientSide()) {
            domainDropsExperience(event);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        Player player = event.getEntity();
        CompoundTag persistentData = player.getPersistentData();
        BeyonderHolder holder = BeyonderHolderAttacher.getHolderUnwrap(player);
        int sequence = holder.getSequence();
        if (!player.level().isClientSide()) {
            if (holder.getCurrentClass() != null) {
                LOTMNetworkHandler.sendToPlayer(new SyncPathwaySequencePacketS2C(holder.getSequence(), holder.getCurrentClass()), (ServerPlayer) player);
            } else {
                LOTMNetworkHandler.sendToPlayer(new SyncPathwaySequencePacketS2C(holder.getSequence(), BeyonderClassInit.SEER.get()), (ServerPlayer) player);
            }
            if (persistentData.contains("DemiseCounter")) {
                int demiseCounter = persistentData.getInt("DemiseCounter");
                if (!persistentData.contains("EntityDemise") || persistentData.getInt("EntityDemise") == 0) {
                    player.getPersistentData().putInt("EntityDemise", demiseCounter);
                }
            } else {
                if (!persistentData.contains("EntityDemise") || persistentData.getInt("EntityDemise") == 0) {
                    player.getPersistentData().putInt("EntityDemise", 0);
                }
            }
            if (holder.getCurrentClass() != null && holder.getSequence() != -1) {
                holder.getCurrentClass().addAllEvents(player, holder.getSequence());
                holder.getCurrentClass().applyAllModifiers(player, holder.getSequence());
                player.setHealth(player.getMaxHealth());
            }
            if (!persistentData.contains("keysClicked")) {
                byte[] keysClicked = new byte[5];
                persistentData.putByteArray("keysClicked", keysClicked);
            }
            if (BeyonderUtil.currentPathwayAndSequenceMatches(player, BeyonderClassInit.APPRENTICE.get(), 4)) {
                BeyonderUtil.setWormOfStar(player, BeyonderUtil.maxWormAmount(player));
            }
        }
    }

    private static final Map<Level, Long> worldStartTimes = new HashMap<>();
    private static final long SPAWN_DELAY_MS = 30000; //30s

    @SubscribeEvent
    public static void onWorldLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof Level level && !level.isClientSide()) {
            worldStartTimes.put(level, System.currentTimeMillis());
        }
    }

    @SubscribeEvent
    public static void onWorldUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof Level level) {
            worldStartTimes.remove(level);
        }
    }

    @SubscribeEvent
    public static void onLivingJoinWorld(EntityJoinLevelEvent event) {
        Entity entity = event.getEntity();
        if (!entity.level().isClientSide()) {
            if (entity instanceof GemDevouringWormEntity) {
                Level level = entity.level();
                BlockPos currentPos = entity.blockPosition();
                Long worldStartTime = worldStartTimes.get(level);
                if (worldStartTime == null || System.currentTimeMillis() - worldStartTime < SPAWN_DELAY_MS && !entity.getPersistentData().getBoolean("SpawnedByCommand")) {
                    event.setCanceled(true);
                    return;
                }
                if (!event.isCanceled()) {
                    if (!entity.getPersistentData().getBoolean("SpawnedByCommand")) {
                        int surfaceHeight = level.getHeight(Heightmap.Types.WORLD_SURFACE, currentPos.getX(), currentPos.getZ());
                        int maxUndergroundY = surfaceHeight - 40;
                        if (currentPos.getY() <= maxUndergroundY && BeyonderUtil.isValidUndergroundPosition(level, currentPos)) {
                            return;
                        }
                        BlockPos newPos = BeyonderUtil.findUndergroundAirBlock(level, currentPos.getX(), currentPos.getZ(), maxUndergroundY);
                        if (newPos != null) {
                            entity.teleportTo(newPos.getX() + 0.5, newPos.getY(), newPos.getZ() + 0.5);
                        } else {
                            event.setCanceled(true);
                        }
                    }
                }
            }
            if (entity instanceof InterdimensionalHunterEntity && !event.isCanceled()) {
                LOTM.LOGGER.info(entity.getName().getString() + " SPAWNED AT " + entity.getX() + " " + entity.getY() + " " + entity.getZ());
            }
            DreamWeaving.vexRemover(event);
            PlayerMobSequenceData.onEntityJoinLevel(event);
            if (!(entity instanceof Player && !(entity instanceof PlayerMobEntity)) && entity instanceof LivingEntity living) {
                if (entity.level() instanceof ServerLevel serverLevel) {
                    BeyonderEntityData mappingData = BeyonderEntityData.getInstance(serverLevel);
                    String pathwayString = mappingData.getStringForEntity(entity.getType());
                    if (pathwayString != null) {
                        BeyonderClass pathway = BeyonderUtil.getPathway(living);
                        if (pathway != null) {
                            BeyonderUtil.setSpirituality(living, BeyonderUtil.getMaxSpirituality(living));
                            pathway.applyAllModifiers(living, BeyonderUtil.getSequence(living));
                        }
                    }
                }
                LightningRedirection.onLightningJoinWorld(event);
            }
            if (entity instanceof LivingEntity livingEntity) {
                if (livingEntity instanceof PlayerMobEntity playerMobEntity) {
                    if (!Configs.COMMON.shouldNpcSpawn.get() && !playerMobEntity.shouldIgnoreGamerule()) {
                        event.setCanceled(true);
                    }
                    if (!event.isCanceled() && playerMobEntity != null) {
                        playerMobEntity.setSpirituality(playerMobEntity.getMaxSpirituality());
                    }
                }
            } else if (entity instanceof Projectile projectile) {
                Entity owner = projectile.getOwner();
                //if (owner != null) {
                //    projectile.getPersistentData().putBoolean("inSpiritWorld", owner.getPersistentData().getBoolean("inSpiritWorld"));
                // }
            }
            if (entity instanceof LOTMob mob) {
                mob.setSpirituality(mob.getMaxSpirituality());
            }
        }
    }


    @SubscribeEvent
    public static void onMobChangeTarget(LivingChangeTargetEvent event) {
        // Only handle if the entity is a Mob and doesn't already have a target
        if (!(event.getEntity() instanceof Mob mob)) {
            return;
        }

        if (mob.getTarget() != null) {
            return;
        }

        LivingEntity newTarget = event.getNewTarget();
        if (newTarget != null && BeyonderUtil.isInvisible(newTarget) && !newTarget.getPersistentData().getBoolean("psychologicalInvisibility")) {
            float targetMentalStrength = BeyonderUtil.getMentalStrength(newTarget);
            float mobMentalStrength = BeyonderUtil.getMentalStrength(mob);
            float detectionChance = calculateDetectionChance(targetMentalStrength, mobMentalStrength);
            if (Math.random() > detectionChance) {
                LivingEntity alternativeTarget = findAlternativeTarget(mob, newTarget);
                if (alternativeTarget != null) {
                    event.setNewTarget(alternativeTarget);
                } else {
                    event.setNewTarget(null);
                }
            }
        }
    }

    private static float calculateDetectionChance(float targetMentalStrength, float mobMentalStrength) {
        float minChance = 0.10f;
        float ratio = mobMentalStrength / targetMentalStrength;
        return Math.max(minChance, ratio);
    }

    private static LivingEntity findAlternativeTarget(Mob mob, LivingEntity excludeTarget) {
        int sequence = BeyonderUtil.getSequence(excludeTarget);
        double searchRadius = Math.max(10, (60 - sequence * 10));
        AABB searchBox = mob.getBoundingBox().inflate(searchRadius);
        List<LivingEntity> nearbyEntities = mob.level().getEntitiesOfClass(
                LivingEntity.class,
                searchBox,
                entity -> entity != mob &&
                        entity != excludeTarget &&
                        entity.isAlive() &&
                        (!BeyonderUtil.isInvisible(entity) && !entity.getPersistentData().getBoolean("psychologicalInvisibility"))
        );
        if (!nearbyEntities.isEmpty()) {
            return nearbyEntities.stream()
                    .min((e1, e2) -> Double.compare(mob.distanceToSqr(e1), mob.distanceToSqr(e2))).orElse(null);
        }
        return null;
    }
}