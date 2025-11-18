package net.swimmingtuna.lotm.blocks.stations.ritual_table.block;

import net.minecraft.resources.ResourceLocation;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.blocks.stations.condensation_chamber.block.CondensationChamberBlock;
import net.swimmingtuna.lotm.blocks.stations.condensation_chamber.block.CondensationChamberBlockEntity;
import software.bernie.geckolib.model.GeoModel;

public class RitualTableBlockModel extends GeoModel<RitualTableBlockEntity> {

    @SuppressWarnings("removal")
    @Override
    public ResourceLocation getModelResource(RitualTableBlockEntity animatable) {
        return new ResourceLocation(LOTM.MOD_ID, "geo/ritual_table.geo.json");
    }

    @SuppressWarnings("removal")
    @Override
    public ResourceLocation getTextureResource(RitualTableBlockEntity animatable) {
        if(!CondensationChamberBlock.isMaster(animatable.getBlockState())) return new ResourceLocation(LOTM.MOD_ID, "textures/blank.png");
        return new ResourceLocation(LOTM.MOD_ID, "textures/block/ritual_table.png");
    }

    @Override
    public ResourceLocation getAnimationResource(RitualTableBlockEntity animatable) {
        return new ResourceLocation(LOTM.MOD_ID, "animations/ritual_table.animation.json");
    }
}