package net.swimmingtuna.lotm.init;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.item.BeyonderPotions.BeyonderPotion;

public class CreativeTabInit {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, LOTM.MOD_ID);


    public static final RegistryObject<CreativeModeTab> RECIPE_TAB = CREATIVE_MODE_TABS.register("potion_recipe_tab",
            () -> CreativeModeTab.builder().icon(() -> new ItemStack(ItemInit.SPECTATOR_9_RECIPE.get().getDefaultInstance().getItem()))
                    .title(Component.translatable("creativetab.potion_recipes_tab"))
                    .displayItems(((pParameters, pOutput) -> {
                        pOutput.accept(ItemInit.SPECTATOR_9_RECIPE.get());
                        pOutput.accept(ItemInit.SPECTATOR_8_RECIPE.get());
                        pOutput.accept(ItemInit.SPECTATOR_7_RECIPE.get());
                        pOutput.accept(ItemInit.SPECTATOR_6_RECIPE.get());
                        pOutput.accept(ItemInit.SPECTATOR_5_RECIPE.get());
                        pOutput.accept(ItemInit.SPECTATOR_4_RECIPE.get());
                        pOutput.accept(ItemInit.SPECTATOR_3_RECIPE.get());
                        pOutput.accept(ItemInit.SPECTATOR_2_RECIPE.get());
                        pOutput.accept(ItemInit.SPECTATOR_1_RECIPE.get());
                        pOutput.accept(ItemInit.SPECTATOR_0_RECIPE.get());

                        pOutput.accept(ItemInit.WARRIOR_9_RECIPE.get());
                        pOutput.accept(ItemInit.WARRIOR_8_RECIPE.get());
                        pOutput.accept(ItemInit.WARRIOR_7_RECIPE.get());
                        pOutput.accept(ItemInit.WARRIOR_6_RECIPE.get());
                        pOutput.accept(ItemInit.WARRIOR_5_RECIPE.get());
                        pOutput.accept(ItemInit.WARRIOR_4_RECIPE.get());
                        pOutput.accept(ItemInit.WARRIOR_3_RECIPE.get());
                        pOutput.accept(ItemInit.WARRIOR_2_RECIPE.get());
                        pOutput.accept(ItemInit.WARRIOR_1_RECIPE.get());
                        pOutput.accept(ItemInit.WARRIOR_0_RECIPE.get());

                        pOutput.accept(ItemInit.APPRENTICE_9_RECIPE.get());
                        pOutput.accept(ItemInit.APPRENTICE_8_RECIPE.get());
                        pOutput.accept(ItemInit.APPRENTICE_7_RECIPE.get());
                        pOutput.accept(ItemInit.APPRENTICE_6_RECIPE.get());
                        pOutput.accept(ItemInit.APPRENTICE_5_RECIPE.get());
                        pOutput.accept(ItemInit.APPRENTICE_4_RECIPE.get());
                        pOutput.accept(ItemInit.APPRENTICE_3_RECIPE.get());
                        pOutput.accept(ItemInit.APPRENTICE_2_RECIPE.get());
                        pOutput.accept(ItemInit.APPRENTICE_1_RECIPE.get());
                        pOutput.accept(ItemInit.APPRENTICE_0_RECIPE.get());

                        pOutput.accept(ItemInit.MONSTER_9_RECIPE.get());
                        pOutput.accept(ItemInit.MONSTER_8_RECIPE.get());
                        pOutput.accept(ItemInit.MONSTER_7_RECIPE.get());
                        pOutput.accept(ItemInit.MONSTER_6_RECIPE.get());
                        pOutput.accept(ItemInit.MONSTER_5_RECIPE.get());
                        pOutput.accept(ItemInit.MONSTER_4_RECIPE.get());
                        pOutput.accept(ItemInit.MONSTER_3_RECIPE.get());
                        pOutput.accept(ItemInit.MONSTER_2_RECIPE.get());
                        pOutput.accept(ItemInit.MONSTER_1_RECIPE.get());
                        pOutput.accept(ItemInit.MONSTER_0_RECIPE.get());

                        pOutput.accept(ItemInit.SAILOR_9_RECIPE.get());
                        pOutput.accept(ItemInit.SAILOR_8_RECIPE.get());
                        pOutput.accept(ItemInit.SAILOR_7_RECIPE.get());
                        pOutput.accept(ItemInit.SAILOR_6_RECIPE.get());
                        pOutput.accept(ItemInit.SAILOR_5_RECIPE.get());
                        pOutput.accept(ItemInit.SAILOR_4_RECIPE.get());
                        pOutput.accept(ItemInit.SAILOR_3_RECIPE.get());
                        pOutput.accept(ItemInit.SAILOR_2_RECIPE.get());
                        pOutput.accept(ItemInit.SAILOR_1_RECIPE.get());
                        pOutput.accept(ItemInit.SAILOR_0_RECIPE.get());
                    })).build()
    );

    public static final RegistryObject<CreativeModeTab> MOBS_TAB = CREATIVE_MODE_TABS.register("mobs_tab",
            () -> CreativeModeTab.builder().icon(() -> new ItemStack(ItemInit.GEM_DEVOURING_WORM_SPAWN_EGG.get()))
                    .title(Component.translatable("creativetab.mobs_tab"))
                    .icon(() -> new ItemStack(ItemInit.GEM_DEVOURING_WORM_SPAWN_EGG.get()))
                    .displayItems((parameters, event) -> {
                        event.accept(ItemInit.GEM_DEVOURING_WORM_SPAWN_EGG.get());
                        event.accept(ItemInit.SHADOWLESS_DEMONIC_WOLF_SPAWN_EGG.get());
                        event.accept(ItemInit.ASMANN_SPAWN_EGG.get());
                        event.accept(ItemInit.DRAGON_SPAWN_EGG.get());
                        event.accept(ItemInit.DEEP_SEA_MARLIN_SPAWN_EGG.get());
                    })
                    .build());

    public static final RegistryObject<CreativeModeTab> POTION_TAB = CREATIVE_MODE_TABS.register("potion_tab",
            () -> CreativeModeTab.builder().icon(() -> BeyonderPotion.createPotion(BeyonderClassInit.APPRENTICE.get(), 0))
                    .title(Component.translatable("creativetab.potion_tab"))
                    .displayItems(((pParameters, pOutput) -> {
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.SPECTATOR.get(), 9));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.SPECTATOR.get(), 8));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.SPECTATOR.get(), 7));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.SPECTATOR.get(), 6));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.SPECTATOR.get(), 5));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.SPECTATOR.get(), 4));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.SPECTATOR.get(), 3));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.SPECTATOR.get(), 2));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.SPECTATOR.get(), 1));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.SPECTATOR.get(), 0));

                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.WARRIOR.get(), 9));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.WARRIOR.get(), 8));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.WARRIOR.get(), 7));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.WARRIOR.get(), 6));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.WARRIOR.get(), 5));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.WARRIOR.get(), 4));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.WARRIOR.get(), 3));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.WARRIOR.get(), 2));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.WARRIOR.get(), 1));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.WARRIOR.get(), 0));

                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.APPRENTICE.get(), 9));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.APPRENTICE.get(), 8));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.APPRENTICE.get(), 7));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.APPRENTICE.get(), 6));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.APPRENTICE.get(), 5));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.APPRENTICE.get(), 4));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.APPRENTICE.get(), 3));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.APPRENTICE.get(), 2));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.APPRENTICE.get(), 1));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.APPRENTICE.get(), 0));

                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.SAILOR.get(), 9));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.SAILOR.get(), 8));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.SAILOR.get(), 7));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.SAILOR.get(), 6));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.SAILOR.get(), 5));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.SAILOR.get(), 4));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.SAILOR.get(), 3));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.SAILOR.get(), 2));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.SAILOR.get(), 1));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.SAILOR.get(), 0));

                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.MONSTER.get(), 9));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.MONSTER.get(), 8));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.MONSTER.get(), 7));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.MONSTER.get(), 6));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.MONSTER.get(), 5));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.MONSTER.get(), 4));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.MONSTER.get(), 3));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.MONSTER.get(), 2));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.MONSTER.get(), 1));
                        pOutput.accept(BeyonderPotion.createPotion(BeyonderClassInit.MONSTER.get(), 0));
                    })).build()
    );


    public static final RegistryObject<CreativeModeTab> ABILITIES_TAB = CREATIVE_MODE_TABS.register("abilities_tab",
            () -> CreativeModeTab.builder().icon(() -> new ItemStack(ItemInit.AWE.get()))
                    .title(Component.translatable("creativetab.abilities_tab"))
                    .icon(() -> new ItemStack(ItemInit.ABILITYICONTAB.get()))
                    .displayItems((parameters, event) -> {
                        event.accept(Items.BUNDLE);
                        event.accept(ItemInit.ASTROLABE.get());
                        event.accept(ItemInit.WORM_OF_STAR.get());
                        event.accept(ItemInit.MIND_READING.get());
                        event.accept(ItemInit.AWE.get());
                        event.accept(ItemInit.FRENZY.get());
                        event.accept(ItemInit.PLACATE.get());
                        event.accept(ItemInit.PSYCHOLOGICAL_INVISIBILITY.get());
                        event.accept(ItemInit.BATTLE_HYPNOTISM.get());
                        event.accept(ItemInit.GUIDANCE.get());
                        event.accept(ItemInit.ALTERATION.get());
                        event.accept(ItemInit.DREAM_WALKING.get());
                        event.accept(ItemInit.NIGHTMARE.get());
                        event.accept(ItemInit.APPLY_MANIPULATION.get());
                        event.accept(ItemInit.MANIPULATE_EMOTION.get());
                        event.accept(ItemInit.MANIPULATE_FONDNESS.get());
                        event.accept(ItemInit.MANIPULATE_MOVEMENT.get());
                        event.accept(ItemInit.MENTAL_PLAGUE.get());
                        event.accept(ItemInit.MIND_STORM.get());
                        event.accept(ItemInit.DRAGON_BREATH.get());
                        event.accept(ItemInit.CONSCIOUSNESS_STROLL.get());
                        event.accept(ItemInit.PLAGUE_STORM.get());
                        event.accept(ItemInit.DREAM_WEAVING.get());
                        event.accept(ItemInit.DISCERN.get());
                        event.accept(ItemInit.DREAM_INTO_REALITY.get());
                        event.accept(ItemInit.PROPHECY.get());
                        event.accept(ItemInit.ENVISION_BARRIER.get());
                        event.accept(ItemInit.ENVISION_DEATH.get());
                        event.accept(ItemInit.ENVISION_HEALTH.get());
                        event.accept(ItemInit.ENVISION_KINGDOM.get());
                        event.accept(ItemInit.ENVISION_LIFE.get());
                        event.accept(ItemInit.ENVISION_LOCATION.get());
                        event.accept(ItemInit.ENVISION_WEATHER.get());
                        event.accept(ItemInit.RAGING_BLOWS.get());
                        event.accept(ItemInit.ENABLE_OR_DISABLE_LIGHTNING.get());
                        event.accept(ItemInit.AQUEOUS_LIGHT_DROWN.get());
                        event.accept(ItemInit.AQUEOUS_LIGHT_PULL.get());
                        event.accept(ItemInit.AQUEOUS_LIGHT_PUSH.get());
                        event.accept(ItemInit.WIND_MANIPULATION_BLADE.get());
                        event.accept(ItemInit.WIND_MANIPULATION_FLIGHT.get());
                        event.accept(ItemInit.WIND_MANIPULATION_SENSE.get());
                        event.accept(ItemInit.SAILOR_LIGHTNING.get());
                        event.accept(ItemInit.SIREN_SONG_HARM.get());
                        event.accept(ItemInit.SIREN_SONG_STRENGTHEN.get());
                        event.accept(ItemInit.SIREN_SONG_STUN.get());
                        event.accept(ItemInit.SIREN_SONG_WEAKEN.get());
                        event.accept(ItemInit.ACIDIC_RAIN.get());
                        event.accept(ItemInit.WATER_SPHERE.get());
                        event.accept(ItemInit.TSUNAMI.get());
                        event.accept(ItemInit.TSUNAMI_SEAL.get());
                        event.accept(ItemInit.HURRICANE.get());
                        event.accept(ItemInit.TORNADO.get());
                        event.accept(ItemInit.EARTHQUAKE.get());
                        event.accept(ItemInit.SAILORPROJECTILECTONROL.get());
                        event.accept(ItemInit.ROAR.get());
                        event.accept(ItemInit.LIGHTNING_STORM.get());
                        event.accept(ItemInit.LIGHTNING_BRANCH.get());
                        event.accept(ItemInit.SONIC_BOOM.get());
                        event.accept(ItemInit.THUNDER_CLAP.get());
                        event.accept(ItemInit.RAIN_EYES.get());
                        event.accept(ItemInit.CALAMITY_INCARNATION_TORNADO.get());
                        event.accept(ItemInit.CALAMITY_INCARNATION_TSUNAMI.get());
                        event.accept(ItemInit.EXTREME_COLDNESS.get());
                        event.accept(ItemInit.VOLCANIC_ERUPTION.get());
                        event.accept(ItemInit.LIGHTNING_BALL.get());
                        event.accept(ItemInit.WRATH.get());
                        event.accept(ItemInit.DESTRUCTIVE_WATER_DROPS.get());
                        event.accept(ItemInit.LIGHT_TRANSFORMATION.get());
                        event.accept(ItemInit.LIGHTNING_PILLAR.get());
                        event.accept(ItemInit.LIGHTNING_BALL_ABSORB.get());
                        event.accept(ItemInit.STAR_OF_LIGHTNING.get());
                        event.accept(ItemInit.STORM_SEAL.get());
                        event.accept(ItemInit.WATER_COLUMN.get());
                        event.accept(ItemInit.MATTER_ACCELERATION_BLOCKS.get());
                        event.accept(ItemInit.MATTER_ACCELERATION_ENTITIES.get());
                        event.accept(ItemInit.MATTER_ACCELERATION_SELF.get());
                        event.accept(ItemInit.TYRANNY.get());

                        event.accept(ItemInit.LUCK_MANIPULATION.get());
                        event.accept(ItemInit.MONSTERDANGERSENSE.get());
                        event.accept(ItemInit.MONSTERPROJECTILECONTROL.get());
                        event.accept(ItemInit.PSYCHESTORM.get());
                        event.accept(ItemInit.SPIRITVISION.get());
                        event.accept(ItemInit.MONSTERCALAMITYATTRACTION.get());
                        event.accept(ItemInit.PROVIDENCEDOMAIN.get());
                        event.accept(ItemInit.DECAYDOMAIN.get());
                        event.accept(ItemInit.MONSTERDOMAINTELEPORATION.get());
                        event.accept(ItemInit.LUCKGIFTING.get());
                        event.accept(ItemInit.MISFORTUNEBESTOWAL.get());
                        event.accept(ItemInit.LUCKCHANNELING.get());
                        event.accept(ItemInit.MISFORTUNEMANIPULATION.get());
                        event.accept(ItemInit.CALAMITYINCARNATION.get());
                        event.accept(ItemInit.ENABLEDISABLERIPPLE.get());
                        event.accept(ItemInit.AURAOFCHAOS.get());
                        event.accept(ItemInit.CHAOSWALKERCOMBAT.get());
                        event.accept(ItemInit.FORTUNEAPPROPIATION.get());
                        event.accept(ItemInit.FALSEPROPHECY.get());
                        event.accept(ItemInit.MONSTERREBOOT.get());
                        event.accept(ItemInit.FATEREINCARNATION.get());
                        event.accept(ItemInit.CYCLEOFFATE.get());
                        event.accept(ItemInit.CHAOSAMPLIFICATION.get());
                        event.accept(ItemInit.FATEDCONNECTION.get());
                        event.accept(ItemInit.REBOOTSELF.get());
                        event.accept(ItemInit.PROBABILITYMISFORTUNEINCREASE.get());
                        event.accept(ItemInit.PROBABILITYFORTUNEINCREASE.get());
                        event.accept(ItemInit.PROBABILITYWIPE.get());
                        event.accept(ItemInit.PROBABILITYEFFECT.get());
                        event.accept(ItemInit.PROBABILITYMISFORTUNE.get());
                        event.accept(ItemInit.PROBABILITYFORTUNE.get());
                        event.accept(ItemInit.PROBABILITYINFINITEMISFORTUNE.get());
                        event.accept(ItemInit.PROBABILITYINFINITEFORTUNE.get());
                        event.accept(ItemInit.WHISPEROFCORRUPTION.get());
                        event.accept(ItemInit.MISFORTUNEIMPLOSION.get());

                        event.accept(ItemInit.GIGANTIFICATION.get());
                        event.accept(ItemInit.LIGHTOFDAWN.get());
                        event.accept(ItemInit.DAWNARMORY.get());
                        event.accept(ItemInit.DAWNWEAPONRY.get());
                        event.accept(ItemInit.ENABLEDISABLEPROTECTION.get());
                        event.accept(ItemInit.EYEOFDEMONHUNTING.get());
                        event.accept(ItemInit.WARRIORDANGERSENSE.get());
                        event.accept(ItemInit.MERCURYLIQUEFICATION.get());
                        event.accept(ItemInit.SILVERSWORDMANIFESTATION.get());
                        event.accept(ItemInit.SILVERRAPIER.get());
                        event.accept(ItemInit.LIGHTCONCEALMENT.get());
                        event.accept(ItemInit.SILVERARMORY.get());
                        event.accept(ItemInit.BEAMOFGLORY.get());
                        event.accept(ItemInit.AURAOFGLORY.get());
                        event.accept(ItemInit.GLOBEOFTWILIGHT.get());
                        event.accept(ItemInit.TWILIGHTSWORD.get());
                        event.accept(ItemInit.MERCURYCAGE.get());
                        event.accept(ItemInit.DIVINEHANDRIGHT.get());
                        event.accept(ItemInit.DIVINEHANDLEFT.get());
                        event.accept(ItemInit.AURAOFTWILIGHT.get());
                        event.accept(ItemInit.TWILIGHTFREEZE.get());
                        event.accept(ItemInit.TWILIGHTLIGHT.get());
                        event.accept(ItemInit.GLOBEOFTWILIGHT.get());
                        event.accept(ItemInit.BEAMOFTWILIGHT.get());
                        event.accept(ItemInit.CREATEDOOR.get());
                        event.accept(ItemInit.TRICKBURNING.get());
                        event.accept(ItemInit.TRICKFREEZING.get());
                        event.accept(ItemInit.TRICKTUMBLE.get());
                        event.accept(ItemInit.TRICKTELEKENISIS.get());
                        event.accept(ItemInit.TRICKELECTRICSHOCK.get());
                        event.accept(ItemInit.TRICKESCAPETRICK.get());
                        event.accept(ItemInit.TRICKFLASH.get());
                        event.accept(ItemInit.TRICKFOG.get());
                        event.accept(ItemInit.TRICKLOUDNOISE.get());
                        event.accept(ItemInit.TRICKBLACKCURTAIN.get());
                        event.accept(ItemInit.TRICKWIND.get());
                        event.accept(ItemInit.ASTROLOGER_SPIRIT_VISION.get());
                        event.accept(ItemInit.RECORDSCRIBE.get());
                        event.accept(ItemInit.TRAVELERSDOOR.get());
                        event.accept(ItemInit.TRAVELERSDOORHOME.get());
                        event.accept(ItemInit.INVISIBLEHAND.get());
                        event.accept(ItemInit.BLINK.get());
                        event.accept(ItemInit.BLINKAFTERIMAGE.get());
                        event.accept(ItemInit.SCRIBEABILITIES.get());
                        event.accept(ItemInit.BLINK_STATE.get());
                        event.accept(ItemInit.CREATE_CONCEALED_SPACE.get());
                        event.accept(ItemInit.EXILE.get());
                        event.accept(ItemInit.DOOR_MIRAGE.get());
                        event.accept(ItemInit.CREATE_CONCEALED_BUNDLE.get());
                        event.accept(ItemInit.SPATIAL_CAGE.get());
                        event.accept(ItemInit.SPATIAL_TEARING.get());
                        event.accept(ItemInit.SYMBOLIZATION.get());
                        event.accept(ItemInit.DIMENSIONAL_SIGHT.get());
                        event.accept(ItemInit.REPLICATE.get());
                        event.accept(ItemInit.SEALING.get());
                        event.accept(ItemInit.TELEPORTATION.get());
                        event.accept(ItemInit.SPATIAL_SEAL.get());
                        event.accept(ItemInit.STARFALL.get());
                        event.accept(ItemInit.SPACE_FRAGMENTATION.get());
                        event.accept(ItemInit.GRAVITY_MANIPULATION.get());
                        event.accept(ItemInit.SPATIAL_MAZE.get());
                        event.accept(ItemInit.DOOR_CONCEALMENT.get());
                        event.accept(ItemInit.DOOR_SEAL_STRENGTHENING.get());
                        event.accept(ItemInit.DOOR_LAYERING.get());
                        event.accept(ItemInit.DOOR_GAMMA_RAY_BURST.get());
                        event.accept(ItemInit.CONCEPTUALIZATION.get());
                        event.accept(ItemInit.SECRET_KEEPING.get());
                        event.accept(ItemInit.SPIRIT_EATER_STOMACH_POUCH.get());
                        event.accept(ItemInit.DEEP_SEA_MARLINS_BLOOD.get());
                        event.accept(ItemInit.HORNBEAM_ESSENTIALS_OIL.get());
                        event.accept(ItemInit.STRING_GRASS_POWDER.get());
                        event.accept(ItemInit.RED_CHESTNUT_FLOWER.get());
                        event.accept(ItemInit.GEM_DEVOURING_WORM.get());
                        event.accept(ItemInit.SHADOWLESS_DEMONIC_WOLF_HEART.get());
                        event.accept(ItemInit.ASMANN_BRAIN.get());
                        event.accept(ItemInit.ADULT_MIND_DRAGON_BRAIN.get());
                        event.accept(ItemInit.ELDERLY_MIND_DRAGON_BRAIN.get());
                        event.accept(ItemInit.DREAM_DRAGON_BRAIN.get());
                    })
                    .build());

    public static void register(IEventBus eventBus) {
        CREATIVE_MODE_TABS.register(eventBus);
    }
}
