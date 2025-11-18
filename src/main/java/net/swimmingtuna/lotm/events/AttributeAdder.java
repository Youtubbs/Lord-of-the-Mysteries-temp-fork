package net.swimmingtuna.lotm.events;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.entity.Mobs.*;
import net.swimmingtuna.lotm.init.EntityInit;

import java.util.function.Supplier;

@Mod.EventBusSubscriber(modid = LOTM.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class AttributeAdder {


    @SubscribeEvent
    public static void addAttributes(EntityAttributeCreationEvent event) {
        event.put(EntityInit.GEM_DEVOURING_WORM.get(), GemDevouringWormEntity.setAttributes());
        event.put(EntityInit.SHADOWLESS_DEMONIC_WOLF.get(), ShadowlessDemonicWolfEntity.setAttributes());
        event.put(EntityInit.ASMANN.get(), AsmannEntity.setAttributes());
        event.put(EntityInit.INTERDIMENSIONAL_HUNTER.get(), InterdimensionalHunterEntity.setAttributes());
        event.put(EntityInit.DRAGON.get(), DragonEntity.setAttributes());
        event.put(EntityInit.DEEP_SEA_MARLIN.get(), DeepSeaMarlinEntity.setAttributes());
        event.put(EntityInit.SPIRIT_EATER.get(), SpiritEaterEntity.setAttributes());
    }


    @SubscribeEvent
    public static void entitySpawnRestriction(SpawnPlacementRegisterEvent event) {
        event.register(EntityInit.GEM_DEVOURING_WORM.get(), SpawnPlacements.Type.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                GemDevouringWormEntity::checkUndergroundSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(EntityInit.SHADOWLESS_DEMONIC_WOLF.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                ShadowlessDemonicWolfEntity::checkEndIslandSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(EntityInit.ASMANN.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                AsmannEntity::checkAsmannSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(EntityInit.DRAGON.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                DragonEntity::checkDragonSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(EntityInit.SPIRIT_EATER.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                SpiritEaterEntity::checkSpiritEaterSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(EntityInit.INTERDIMENSIONAL_HUNTER.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                InterdimensionalHunterEntity::checkHunterSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(EntityInit.DEEP_SEA_MARLIN.get(), SpawnPlacements.Type.IN_WATER, Heightmap.Types.OCEAN_FLOOR_WG,
                DeepSeaMarlinEntity::checkDeepSeaMarlinSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
    }


    @SafeVarargs
    private static void addToPlayer(EntityAttributeModificationEvent event, Supplier<Attribute>... attributes) {
        for (Supplier<Attribute> attribute : attributes) {
            event.add(EntityType.PLAYER, attribute.get());
        }
    }
}
